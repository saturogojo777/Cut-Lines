package com.cutline.core.gif

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.Random

/**
 * Encoder tests decode the produced bytes with an independent spec-standard
 * GIF/LZW decoder (below), so structure and pixel round-trips are verified
 * the same way any GIF viewer would read them. The encoder's LZW rule was
 * additionally verified against libgif before porting (see audit).
 */
class GifStreamWriterTest {

    private fun argbFrame(width: Int, height: Int, pick: (Int, Int) -> Int): IntArray =
        IntArray(width * height) { i -> (0xFF shl 24) or pick(i % width, i / width) }

    private fun encode(
        frames: List<Pair<IntArray, Int>>,
        width: Int,
        height: Int,
        loopCount: Int?
    ): Pair<ByteArray, Int> {
        val baos = ByteArrayOutputStream()
        val writer = GifStreamWriter(baos, width, height, loopCount)
        frames.forEach { (pixels, delay) -> writer.writeFrame(pixels, delay) }
        writer.finish()
        return baos.toByteArray() to writer.framesWritten
    }

    @Test
    fun `header trailer and infinite loop extension are written`() {
        val frame = argbFrame(4, 2) { _, _ -> 0x336699 }
        val (bytes, _) = encode(listOf(frame to 10), 4, 2, 0)
        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        assertEquals(0x3B, bytes[bytes.size - 1].toInt() and 0xFF)
        val decoded = decodeGif(bytes)
        assertEquals(0, decoded.loopCount)
        assertEquals(1, decoded.frames.size)
        assertEquals(listOf(10), decoded.delays)
    }

    @Test
    fun `play once omits the loop extension`() {
        val frame = argbFrame(4, 2) { _, _ -> 0x102030 }
        val (bytes, _) = encode(listOf(frame to 5), 4, 2, null)
        assertNull(decodeGif(bytes).loopCount)
    }

    @Test
    fun `single color frame uses the minimum palette and round trips`() {
        val frame = argbFrame(3, 2) { _, _ -> 0x0963C7 }
        val (bytes, _) = encode(listOf(frame to 7), 3, 2, null)
        val decoded = decodeGif(bytes)
        assertEquals(listOf(2), decoded.paletteSizes)
        assertArrayEquals(IntArray(6) { 0x0963C7 }, decoded.frames[0])
    }

    @Test
    fun `four color frame round trips exactly`() {
        val colors = intArrayOf(0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00)
        val frame = argbFrame(8, 8) { x, y -> colors[(x + y) % 4] }
        val (bytes, _) = encode(listOf(frame to 20), 8, 8, 0)
        val decoded = decodeGif(bytes)
        assertArrayEquals(IntArray(64) { colors[(it % 8 + it / 8) % 4] }, decoded.frames[0])
    }

    @Test
    fun `random frame forces lzw code size growth and round trips`() {
        val rnd = Random(42)
        val palette = IntArray(200) { rnd.nextInt(1 shl 24) }
        val frame = IntArray(48 * 48) { (0xFF shl 24) or palette[rnd.nextInt(200)] }
        val (bytes, written) = encode(listOf(frame to 12), 48, 48, null)
        assertEquals(1, written)
        val decoded = decodeGif(bytes)
        val expectedRgb = IntArray(frame.size) { frame[it] and 0xFFFFFF }
        assertArrayEquals(expectedRgb, decoded.frames[0])
    }

    @Test
    fun `two frames keep their own delays`() {
        val a = argbFrame(4, 4) { _, _ -> 0xAA0000 }
        val b = argbFrame(4, 4) { _, _ -> 0x00AA00 }
        val (bytes, written) = encode(listOf(a to 7, b to 20), 4, 4, 0)
        assertEquals(2, written)
        val decoded = decodeGif(bytes)
        assertEquals(2, decoded.frames.size)
        assertEquals(listOf(7, 20), decoded.delays)
        assertArrayEquals(IntArray(16) { 0xAA0000 }, decoded.frames[0])
        assertArrayEquals(IntArray(16) { 0x00AA00 }, decoded.frames[1])
    }

    @Test
    fun `more than 256 colors quantize to a 256 palette`() {
        val frame = argbFrame(32, 32) { x, y -> (x * 8 shl 16) or (y * 8 shl 8) or ((x + y) * 4 and 0xFF) }
        val distinct = frame.map { it and 0xFFFFFF }.toSet()
        assertTrue("fixture must exceed 256 colors", distinct.size > 256)
        val (bytes, _) = encode(listOf(frame to 10), 32, 32, null)
        val decoded = decodeGif(bytes)
        assertEquals(listOf(256), decoded.paletteSizes)
        assertEquals(32 * 32, decoded.frames[0].size)
        assertTrue(decoded.frames[0].distinct().size <= 256)
    }

    // ---------------------------------------------------------- test decoder

    private data class DecodedGif(
        val frames: List<IntArray>,
        val delays: List<Int>,
        val loopCount: Int?,
        val paletteSizes: List<Int>
    )

    private fun decodeGif(bytes: ByteArray): DecodedGif {
        var pos = 0
        fun u8(): Int = bytes[pos++].toInt() and 0xFF
        fun u16(): Int {
            val lo = u8()
            val hi = u8()
            return lo or (hi shl 8)
        }
        fun skipSubBlocks() {
            while (true) {
                val size = u8()
                if (size == 0) return
                repeat(size) { u8() }
            }
        }

        assertEquals("GIF89a", String(bytes, 0, 6, Charsets.US_ASCII))
        pos = 6
        u16(); u16()
        val packed = u8()
        u8(); u8()
        if (packed and 0x80 != 0) {
            repeat(3 * (1 shl ((packed and 0x07) + 1))) { u8() }
        }
        var loopCount: Int? = null
        var delay = 0
        val frames = mutableListOf<IntArray>()
        val delays = mutableListOf<Int>()
        val paletteSizes = mutableListOf<Int>()
        while (true) {
            when (u8()) {
                0x21 -> when (u8()) {
                    0xF9 -> {
                        u8()          // block size
                        u8()          // packed
                        delay = u16()
                        u8()          // transparent index
                        u8()          // terminator
                    }
                    0xFF -> {
                        val size = u8()
                        val app = ByteArray(size) { u8().toByte() }
                        if (u8() == 3) {
                            val id = u8()
                            val lo = u8()
                            val hi = u8()
                            u8()
                            if (String(app, Charsets.US_ASCII) == "NETSCAPE2.0" && id == 1) {
                                loopCount = lo or (hi shl 8)
                            }
                        } else {
                            skipSubBlocks()
                        }
                    }
                    else -> skipSubBlocks()
                }
                0x2C -> {
                    u16() // left
                    u16() // top
                    val fw = u16()
                    val fh = u16()
                    val pk = u8()
                    var palette = IntArray(0)
                    if (pk and 0x80 != 0) {
                        val n = 1 shl ((pk and 0x07) + 1)
                        paletteSizes += n
                        palette = IntArray(n) {
                            val r = u8()
                            val g = u8()
                            val b = u8()
                            (r shl 16) or (g shl 8) or b
                        }
                    }
                    val minCodeSize = u8()
                    val data = mutableListOf<Byte>()
                    while (true) {
                        val size = u8()
                        if (size == 0) break
                        repeat(size) { data += u8().toByte() }
                    }
                    val indices = lzwDecode(data.toByteArray(), minCodeSize, fw * fh)
                    frames += IntArray(indices.size) { palette[indices[it]] }
                    delays += delay
                }
                0x3B -> return DecodedGif(frames, delays, loopCount, paletteSizes)
                else -> error("unexpected marker at $pos")
            }
        }
    }

    private fun lzwDecode(data: ByteArray, minCodeSize: Int, expectedCount: Int): IntArray {
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var bitPos = 0
        fun readCode(size: Int): Int {
            var value = 0
            var shift = 0
            var remaining = size
            while (remaining > 0) {
                val byteIdx = bitPos ushr 3
                if (byteIdx >= data.size) return -1
                val bitIdx = bitPos and 7
                val avail = minOf(remaining, 8 - bitIdx)
                val mask = ((1 shl avail) - 1) shl bitIdx
                value = value or ((((data[byteIdx].toInt() and 0xFF) and mask) ushr bitIdx) shl shift)
                shift += avail
                remaining -= avail
                bitPos += avail
            }
            return value
        }
        fun freshTable(): MutableList<IntArray> =
            MutableList(clearCode + 2) { i -> if (i < clearCode) intArrayOf(i) else intArrayOf() }

        val result = mutableListOf<Int>()
        var table = freshTable()
        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        var prev: IntArray? = null
        while (result.size < expectedCount) {
            val code = readCode(codeSize)
            if (code < 0) break
            if (code == clearCode) {
                table = freshTable()
                codeSize = minCodeSize + 1
                nextCode = eoiCode + 1
                prev = null
                continue
            }
            if (code == eoiCode) break
            val entry: IntArray = when {
                code < nextCode && code < table.size && table[code].isNotEmpty() -> table[code]
                code == nextCode && prev != null -> prev!! + prev!![0]
                else -> error("bad LZW code $code (nextCode=$nextCode)")
            }
            result.addAll(entry.toList())
            val p = prev
            if (p != null && nextCode < 4096) {
                while (table.size <= nextCode) table.add(intArrayOf())
                table[nextCode] = p + entry[0]
                nextCode++
                if (nextCode == (1 shl codeSize) && codeSize < 12) codeSize++
            }
            prev = entry
        }
        return result.toIntArray()
    }
}
