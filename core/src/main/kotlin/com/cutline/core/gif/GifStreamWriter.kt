package com.cutline.core.gif

import java.io.OutputStream

/**
 * Streaming GIF89a encoder (Phase 10) — our own implementation written from
 * the GIF89a specification (see `research/gif-oss-audit.md` for the
 * licensing survey behind this choice).
 *
 * One frame at a time: [writeFrame] takes the frame's ARGB pixels, median-
 * cut quantizes them to a ≤256-color local palette, and LZW-compresses the
 * palette indices straight into the output stream. Nothing accumulates, so
 * a worker can process a long clip in constant frame memory.
 *
 * Container layout per frame: Graphic Control Extension (delay in
 * centiseconds), Image Descriptor + local color table, LZW data in
 * ≤255-byte sub-blocks. Loop-forever writes the NETSCAPE2.0 extension with
 * count 0; play-once (loopCount null) omits it, which is the GIF default.
 *
 * The LZW variable-width packing rule mirrored here was verified against
 * libgif (via a Python prototype) before this port — including the
 * code-size growth points and the 4096-entry clear/reset.
 */
class GifStreamWriter(
    private val out: OutputStream,
    width: Int,
    height: Int,
    loopCount: Int?
) {
    private val width: Int = width
    private val height: Int = height

    var framesWritten: Int = 0
        private set

    init {
        require(width > 0 && height > 0) { "GIF dimensions must be positive" }
        // Header "GIF89a"
        out.write(0x47); out.write(0x49); out.write(0x46)
        out.write(0x38); out.write(0x39); out.write(0x61)
        // Logical Screen Descriptor (no global color table)
        writeU16(width)
        writeU16(height)
        out.write(0x70) // color resolution 7, no GCT, no sort flag
        out.write(0x00) // background color index (unused without GCT)
        out.write(0x00) // pixel aspect ratio
        if (loopCount != null) {
            // NETSCAPE2.0 application extension: 21 FF 0B "NETSCAPE2.0" 03 01 lo hi 00
            out.write(0x21); out.write(0xFF); out.write(0x0B)
            out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
            out.write(0x03); out.write(0x01)
            writeU16(loopCount)
            out.write(0x00)
        }
    }

    /** Encodes one frame. [argb] must hold exactly width*height pixels. */
    fun writeFrame(argb: IntArray, delayCs: Int) {
        require(argb.size == width * height) { "frame pixel count ${argb.size} != ${width * height}" }
        val palette = palettePow2(quantize(argb))
        val palBits = Integer.SIZE - Integer.numberOfLeadingZeros(palette.size) - 1
        val minCodeSize = maxOf(2, palBits)

        // Graphic Control Extension: 21 F9 04 packed delay(2) transIdx 00
        out.write(0x21); out.write(0xF9); out.write(0x04); out.write(0x00)
        writeU16(delayCs.coerceIn(0, 0xFFFF))
        out.write(0x00); out.write(0x00)

        // Image Descriptor: 2C left top width height packed(LCT flag + size)
        out.write(0x2C)
        writeU16(0); writeU16(0); writeU16(width); writeU16(height)
        out.write(0x80 or (palBits - 1))
        for (rgb in palette) {
            out.write((rgb ushr 16) and 0xFF)
            out.write((rgb ushr 8) and 0xFF)
            out.write(rgb and 0xFF)
        }

        // LZW-compressed palette indices in sub-blocks
        val cache = HashMap<Int, Int>()
        val indices = IntArray(argb.size) { i ->
            nearestIndex(palette, argb[i] and 0xFFFFFF, cache)
        }
        out.write(minCodeSize)
        val blocks = SubBlockWriter(out)
        lzwCompress(indices, minCodeSize, blocks)
        blocks.finish()

        framesWritten++
    }

    /** Writes the trailer byte and flushes. The stream stays caller-owned. */
    fun finish() {
        out.write(0x3B)
        out.flush()
    }

    private fun writeU16(value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }

    // ------------------------------------------------------------ quantization

    private fun quantize(argb: IntArray): IntArray {
        val counts = HashMap<Int, Int>()
        for (pixel in argb) {
            val rgb = pixel and 0xFFFFFF
            counts[rgb] = (counts[rgb] ?: 0) + 1
        }
        // Sorted by rgb so every later tie-break is deterministic.
        val entries = counts.entries.map { it.key to it.value }.sortedBy { it.first }
        if (entries.size <= MAX_COLORS) {
            // Exact palette: popularity first, then rgb for determinism.
            return entries
                .sortedWith(compareByDescending<Pair<Int, Int>> { it.second }.thenBy { it.first })
                .map { it.first }
                .toIntArray()
        }
        return medianCutPalette(entries)
    }

    private fun medianCutPalette(entries: List<Pair<Int, Int>>): IntArray {
        val boxes = mutableListOf(entries.toMutableList())
        while (boxes.size < MAX_COLORS) {
            var bestIndex = -1
            var bestRange = -1
            var bestPop = -1
            var bestChannel = 0
            for ((i, box) in boxes.withIndex()) {
                if (box.size < 2) continue
                var channel = 0
                var range = -1
                for (c in 0..2) {
                    var min = 255
                    var max = 0
                    for ((rgb, _) in box) {
                        val v = channelOf(rgb, c)
                        if (v < min) min = v
                        if (v > max) max = v
                    }
                    val r = max - min
                    if (r > range) {
                        range = r
                        channel = c
                    }
                }
                val pop = box.sumOf { it.second }
                if (range > bestRange || (range == bestRange && pop > bestPop)) {
                    bestIndex = i
                    bestRange = range
                    bestPop = pop
                    bestChannel = channel
                }
            }
            if (bestIndex < 0) break
            val box = boxes.removeAt(bestIndex)
            val sorted = box.sortedWith(
                compareBy<Pair<Int, Int>> { channelOf(it.first, bestChannel) }.thenBy { it.first }
            )
            val total = sorted.sumOf { it.second }
            var acc = 0
            var split = sorted.size - 1
            for ((j, entry) in sorted.withIndex()) {
                acc += entry.second
                if (acc >= total / 2.0) {
                    split = maxOf(1, j)
                    break
                }
            }
            if (split >= sorted.size) split = sorted.size - 1
            boxes.add(sorted.subList(0, split).toMutableList())
            boxes.add(sorted.subList(split, sorted.size).toMutableList())
        }
        return IntArray(boxes.size) { index ->
            val box = boxes[index]
            val tot = box.sumOf { it.second }
            var r = 0L
            var g = 0L
            var b = 0L
            for ((rgb, n) in box) {
                r += channelOf(rgb, 0) * n
                g += channelOf(rgb, 1) * n
                b += channelOf(rgb, 2) * n
            }
            ((r / tot).toInt() shl 16) or ((g / tot).toInt() shl 8) or (b / tot).toInt()
        }
    }

    private fun channelOf(rgb: Int, channel: Int): Int = when (channel) {
        0 -> (rgb ushr 16) and 0xFF
        1 -> (rgb ushr 8) and 0xFF
        else -> rgb and 0xFF
    }

    /** Pads a palette to the next power of two (min 2) with black. */
    private fun palettePow2(colors: IntArray): IntArray {
        var size = 2
        while (size < colors.size) size = size shl 1
        if (size == colors.size) return colors
        val out = IntArray(size)
        colors.copyInto(out)
        return out
    }

    private fun nearestIndex(palette: IntArray, rgb: Int, cache: MutableMap<Int, Int>): Int {
        cache[rgb]?.let { return it }
        val r = (rgb ushr 16) and 0xFF
        val g = (rgb ushr 8) and 0xFF
        val b = rgb and 0xFF
        var bestIndex = 0
        var bestDist = Int.MAX_VALUE
        for (i in palette.indices) {
            val p = palette[i]
            val dr = r - ((p ushr 16) and 0xFF)
            val dg = g - ((p ushr 8) and 0xFF)
            val db = b - (p and 0xFF)
            val d = dr * dr + dg * dg + db * db
            if (d < bestDist) {
                bestDist = d
                bestIndex = i
            }
        }
        cache[rgb] = bestIndex
        return bestIndex
    }

    // ------------------------------------------------------------ LZW

    /**
     * GIF LZW compression (LSB-first packing). The dictionary maps
     * (prefixCode, pixel) pairs to codes; the code size grows right after
     * the code `(1 shl codeSize)` is assigned, and the stream resets with a
     * clear code when the dictionary would exceed 4096 entries. This exact
     * rule was verified against libgif before porting (see class docs).
     */
    private fun lzwCompress(indices: IntArray, minCodeSize: Int, blocks: SubBlockWriter) {
        val clearCode = 1 shl minCodeSize
        val eoiCode = clearCode + 1
        var bitBuffer = 0L
        var bitCount = 0

        fun emit(code: Int, size: Int) {
            bitBuffer = bitBuffer or (code.toLong() shl bitCount)
            bitCount += size
            while (bitCount >= 8) {
                blocks.writeByte((bitBuffer and 0xFF).toInt())
                bitBuffer = bitBuffer ushr 8
                bitCount -= 8
            }
        }

        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        val table = HashMap<Int, Int>()
        emit(clearCode, codeSize)
        var prefix = indices[0]
        for (i in 1 until indices.size) {
            val k = indices[i]
            val key = (prefix shl 8) or k
            val existing = table[key]
            if (existing != null) {
                prefix = existing
            } else {
                emit(prefix, codeSize)
                if (nextCode < MAX_CODE_ENTRIES) {
                    table[key] = nextCode
                    nextCode++
                    if (nextCode - 1 == (1 shl codeSize) && codeSize < 12) {
                        codeSize++
                    }
                } else {
                    emit(clearCode, codeSize)
                    table.clear()
                    codeSize = minCodeSize + 1
                    nextCode = eoiCode + 1
                }
                prefix = k
            }
        }
        emit(prefix, codeSize)
        emit(eoiCode, codeSize)
        if (bitCount > 0) {
            blocks.writeByte((bitBuffer and 0xFF).toInt())
        }
    }

    /** Chunks compressed bytes into GIF data sub-blocks (≤255 bytes each). */
    private class SubBlockWriter(private val out: OutputStream) {
        private val block = ByteArray(MAX_BLOCK)
        private var filled = 0

        fun writeByte(value: Int) {
            block[filled] = value.toByte()
            filled++
            if (filled == MAX_BLOCK) flushBlock()
        }

        private fun flushBlock() {
            if (filled > 0) {
                out.write(filled)
                out.write(block, 0, filled)
                filled = 0
            }
        }

        fun finish() {
            flushBlock()
            out.write(0x00) // block terminator
        }
    }

    private companion object {
        const val MAX_COLORS = 256
        const val MAX_CODE_ENTRIES = 4096
        const val MAX_BLOCK = 255
    }
}
