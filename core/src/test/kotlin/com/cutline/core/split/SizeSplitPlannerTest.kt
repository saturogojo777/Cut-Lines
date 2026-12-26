package com.cutline.core.split

import com.cutline.core.split.SplitPlanner.SampleInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SizeSplitPlannerTest {

    /** One sync sample per GOP carrying the whole GOP byte count. */
    private fun gopSamples(gopDurationUs: Long, gopBytes: Int, gopCount: Int): List<SampleInfo> =
        (0 until gopCount).map { i ->
            SampleInfo(timeUs = i * gopDurationUs, sizeBytes = gopBytes, isSync = true)
        }

    @Test
    fun `packs whole GOPs under the budget and cuts at keyframes only`() {
        // 10 GOPs of 2 MB and 1 s each; budget 16 MB fits exactly 8 GOPs
        val samples = gopSamples(1_000_000L, 2_000_000, 10)
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 16_000_000L, durationUs = 10_000_000L)
        assertEquals(2, parts.size)
        assertEquals(16_000_000L, parts[0].bytes)
        assertEquals(4_000_000L, parts[1].bytes)
        assertEquals(0L, parts[0].startUs)
        assertEquals(8_000_000L, parts[0].endUs)
        assertEquals(8_000_000L, parts[1].startUs)
        assertEquals(10_000_000L, parts[1].endUs)
        assertFalse(parts[0].oversizedGop)
        assertFalse(parts[1].oversizedGop)
        assertEquals(0, parts[0].index)
        assertEquals(1, parts[1].index)
    }

    @Test
    fun `single GOP larger than budget forms its own oversized part`() {
        val samples = gopSamples(2_000_000L, 20_000_000, 3)
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 16_000_000L, durationUs = 6_000_000L)
        assertEquals(3, parts.size)
        assertTrue(parts.all { it.oversizedGop })
        assertTrue(parts.all { it.bytes == 20_000_000L })
    }

    @Test
    fun `budget covering the whole file yields one part`() {
        val samples = gopSamples(1_000_000L, 2_000_000, 3)
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 50_000_000L, durationUs = 3_000_000L)
        assertEquals(1, parts.size)
        assertEquals(6_000_000L, parts[0].bytes)
        assertFalse(parts[0].oversizedGop)
    }

    @Test
    fun `tiny GOP parts merge forward to satisfy the minimum clip length`() {
        // 10 GOPs of 200 ms and 1 MB each; budget fits one GOP per part greedily
        val samples = gopSamples(200_000L, 1_000_000, 10)
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 1_000_000L, durationUs = 2_000_000L)
        assertEquals(3, parts.size)
        assertTrue(parts.all { it.durationMs >= SplitPlanner.MIN_CLIP_MS })
        assertEquals(600L, parts[0].durationMs)
        assertEquals(600L, parts[1].durationMs)
        assertEquals(800L, parts[2].durationMs)
        // contiguity preserved through merges
        assertEquals(parts[0].endUs, parts[1].startUs)
        assertEquals(parts[1].endUs, parts[2].startUs)
        assertEquals(2_000_000L, parts[2].endUs)
    }

    @Test
    fun `multi sample GOPs sum their sample bytes`() {
        // each GOP = sync 5 MB + two non-sync 3 MB samples = 11 MB
        val samples = mutableListOf<SampleInfo>()
        var t = 0L
        repeat(3) {
            samples += SampleInfo(t, 5_000_000, true)
            samples += SampleInfo(t + 100_000L, 3_000_000, false)
            samples += SampleInfo(t + 200_000L, 3_000_000, false)
            t += 1_000_000L
        }
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 16_000_000L, durationUs = 3_000_000L)
        assertEquals(3, parts.size)
        assertTrue(parts.all { it.bytes == 11_000_000L })
    }

    @Test
    fun `stream with no sync samples after the first is one GOP`() {
        val samples = (0 until 5).map { i ->
            SampleInfo(timeUs = i * 1_000_000L, sizeBytes = 4_000_000, isSync = i == 0)
        }
        val parts = SplitPlanner.planBySize(samples, budgetBytes = 16_000_000L, durationUs = 5_000_000L)
        assertEquals(1, parts.size)
        assertTrue(parts[0].oversizedGop)
        assertEquals(20_000_000L, parts[0].bytes)
    }

    @Test
    fun `degenerate inputs yield no parts`() {
        val samples = gopSamples(1_000_000L, 1_000_000, 3)
        assertTrue(SplitPlanner.planBySize(emptyList(), 16_000_000L, 3_000_000L).isEmpty())
        assertTrue(SplitPlanner.planBySize(samples, 0L, 3_000_000L).isEmpty())
        assertTrue(SplitPlanner.planBySize(samples, 16_000_000L, 0L).isEmpty())
        // samples at or beyond the duration bound are excluded
        val beyond = samples + SampleInfo(timeUs = 3_000_000L, sizeBytes = 9_000_000, isSync = true)
        val parts = SplitPlanner.planBySize(beyond, budgetBytes = 50_000_000L, durationUs = 3_000_000L)
        assertEquals(1, parts.size)
        assertEquals(3_000_000L, parts[0].bytes)
    }

    @Test
    fun `budget bytes helper uses decimal MB and WhatsApp sized parts stay within 16 MB`() {
        assertEquals(16_000_000L, SplitPlanner.budgetBytes(16))
        assertEquals(50_000_000L, SplitPlanner.budgetBytes(50))
        assertEquals(1_000_000L, SplitPlanner.budgetBytes(0))
        // 20 MB file in 2 MB GOPs at the 16 MB preset: every part within budget
        val samples = gopSamples(1_000_000L, 2_000_000, 10)
        val parts = SplitPlanner.planBySize(
            samples, budgetBytes = SplitPlanner.budgetBytes(16), durationUs = 10_000_000L
        )
        assertTrue(parts.all { it.bytes <= SplitPlanner.budgetBytes(16) })
    }

    @Test
    fun `custom 5 MB budget packs exactly at the boundary (on-device regression)`() {
        // Screenshot regression: By Size Custom 5 MB on a 480p video.
        // Each 1 s GOP is exactly the 5 MB budget, so every GOP is its
        // own part and boundaries land exactly on keyframe timestamps.
        val samples = gopSamples(1_000_000L, 5_000_000, 3)
        val parts = SplitPlanner.planBySize(
            samples, budgetBytes = SplitPlanner.budgetBytes(5), durationUs = 3_000_000L
        )
        assertEquals(3, parts.size)
        assertTrue(parts.all { it.bytes == 5_000_000L })
        assertTrue(parts.all { !it.oversizedGop })
        assertEquals(0L, parts[0].startUs)
        assertEquals(1_000_000L, parts[0].endUs)
        assertEquals(1_000_000L, parts[1].startUs)
        assertEquals(2_000_000L, parts[1].endUs)
        assertEquals(3_000_000L, parts[2].endUs)
    }

    @Test
    fun `first sample offset is preserved instead of assuming zero`() {
        // Some containers/ads start their first video sample after t=0
        // (edit-list priming). The part must start at the real first
        // sample timestamp so the copy loop writes true PTS values.
        val samples = (0 until 3).map { i ->
            SampleInfo(timeUs = 500_000L + i * 1_000_000L, sizeBytes = 2_000_000, isSync = true)
        }
        val parts = SplitPlanner.planBySize(
            samples, budgetBytes = SplitPlanner.budgetBytes(50), durationUs = 3_500_000L
        )
        assertEquals(1, parts.size)
        assertEquals(500_000L, parts[0].startUs)
        assertEquals(3_500_000L, parts[0].endUs)
        assertEquals(500L, parts[0].startMs)
    }

    @Test
    fun `rollover boundary is the exact keyframe start of the next part`() {
        // 2 MB/s GOPs with a 4 MB budget: parts must roll over exactly
        // at t=2s and t=4s — the sync sample at the boundary belongs
        // to the next part, never to both or neither.
        val samples = gopSamples(1_000_000L, 2_000_000, 5)
        val parts = SplitPlanner.planBySize(
            samples, budgetBytes = SplitPlanner.budgetBytes(4), durationUs = 5_000_000L
        )
        assertEquals(3, parts.size)
        assertEquals(listOf(0L, 2_000_000L, 4_000_000L), parts.map { it.startUs })
        assertEquals(listOf(2_000_000L, 4_000_000L, 5_000_000L), parts.map { it.endUs })
        for (i in 0 until parts.lastIndex) {
            assertEquals(parts[i].endUs, parts[i + 1].startUs)
        }
    }

    @Test
    fun `preset labels are stable`() {
        assertEquals("16 MB", SplitPlanner.SizePreset.MB_16.label)
        assertEquals("25 MB", SplitPlanner.SizePreset.MB_25.label)
        assertEquals("50 MB", SplitPlanner.SizePreset.MB_50.label)
        assertEquals("Custom MB", SplitPlanner.SizePreset.CUSTOM.label)
    }
}
