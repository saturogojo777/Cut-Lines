package com.cutline.core.split

import com.cutline.core.split.SplitPlanner.PlanResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SplitPlannerTest {

    // --- shortest-track bounds (Media3 #921 lesson) ---

    @Test
    fun `shortest track prefers audio when it is shorter`() {
        assertEquals(3_000L, SplitPlanner.shortestTrackMs(3_000L, 3_030L))
    }

    @Test
    fun `shortest track prefers video when audio is longer or missing`() {
        assertEquals(3_000L, SplitPlanner.shortestTrackMs(3_000L, 3_500L))
        assertEquals(3_000L, SplitPlanner.shortestTrackMs(3_000L, null))
    }

    // --- mark clamping ---

    @Test
    fun `clamp sorts dedups and keeps marks strictly inside bounds`() {
        val marks = listOf(5_000L, 1_000L, 5_000L, 0L, 10_000L, 12_000L, -50L)
        assertEquals(listOf(1_000L, 5_000L), SplitPlanner.clampMarks(marks, 10_000L))
    }

    @Test
    fun `clamp to shortest bound drops marks at or beyond the bound`() {
        val bounds = SplitPlanner.shortestTrackMs(20_000L, 15_000L)
        // A mark past the shortest track coerces to the bound itself — an edge, not a
        // split point — so it is dropped rather than kept as a zero-length final clip.
        assertEquals(emptyList<Long>(), SplitPlanner.clampMarks(listOf(18_000L), bounds))
        assertEquals(emptyList<Long>(), SplitPlanner.clampMarks(listOf(15_000L), 15_000L))
        // Marks strictly inside the bound survive untouched.
        assertEquals(listOf(14_000L), SplitPlanner.clampMarks(listOf(14_000L), bounds))
    }

    // --- plan ---

    @Test
    fun `plan with no marks yields one clip covering everything`() {
        val result = SplitPlanner.plan(60_000L, emptyList())
        val ok = result as PlanResult.Ok
        assertEquals(1, ok.clips.size)
        assertEquals(0L, ok.clips[0].startMs)
        assertEquals(60_000L, ok.clips[0].endMs)
        assertEquals(60_000L, ok.totalMs)
    }

    @Test
    fun `plan splits at marks and numbers clips deterministically`() {
        val ok = SplitPlanner.plan(90_000L, listOf(30_000L, 60_000L)) as PlanResult.Ok
        assertEquals(3, ok.clips.size)
        assertEquals(listOf(0L, 30_000L, 60_000L, 90_000L), ok.clips.flatMap { listOf(it.startMs, it.endMs) }.distinct())
        assertEquals(listOf(0, 1, 2), ok.clips.map { it.index })
    }

    @Test
    fun `plan rejects a clip shorter than half a second`() {
        val result = SplitPlanner.plan(10_000L, listOf(9_900L))
        val tooShort = result as PlanResult.TooShort
        assertEquals(1, tooShort.clipIndex)
        assertEquals(100L, tooShort.durationMs)
    }

    @Test
    fun `plan accepts a clip of exactly the minimum length`() {
        val ok = SplitPlanner.plan(10_000L, listOf(9_500L)) as PlanResult.Ok
        assertEquals(2, ok.clips.size)
        assertEquals(500L, ok.clips[1].durationMs)
    }

    @Test
    fun `plan rejects unknown duration and excess marks`() {
        assertTrue(SplitPlanner.plan(0L, emptyList()) is PlanResult.Empty)
        val tenMarks = (1L..10L).map { it * 1_000L }
        val result = SplitPlanner.plan(120_000L, tenMarks)
        assertTrue(result is PlanResult.Empty)
    }

    // --- duration presets (15s / 30s / 60s / 90s) ---

    @Test
    fun `interval marks leave a valid final clip`() {
        assertEquals(listOf(15_000L, 30_000L), SplitPlanner.intervalMarks(40_000L, 15_000L))
        assertEquals(listOf(30_000L), SplitPlanner.intervalMarks(45_000L, 30_000L))
    }

    @Test
    fun `interval marks never exceed the cap and ignore bad input`() {
        val marks = SplitPlanner.intervalMarks(10 * 60_000L, 15_000L)
        assertEquals(SplitPlanner.MAX_MARKS, marks.size)
        assertEquals(emptyList<Long>(), SplitPlanner.intervalMarks(10_000L, 0L))
    }

    // --- equal parts ---

    @Test
    fun `equal parts produce evenly sized marks`() {
        assertEquals(listOf(25_000L, 50_000L, 75_000L), SplitPlanner.equalPartsMarks(100_000L, 4))
    }

    @Test
    fun `equal parts reject too many parts for the duration`() {
        assertEquals(emptyList<Long>(), SplitPlanner.equalPartsMarks(1_000L, 4))
        assertEquals(emptyList<Long>(), SplitPlanner.equalPartsMarks(60_000L, 1))
    }

    // --- keyframe snapping ---

    @Test
    fun `snap picks the keyframe at or before the mark`() {
        val keyframes = listOf(0L, 4_000L, 8_000L, 12_000L)
        assertEquals(8_000L, SplitPlanner.snapToKeyframe(11_500L, keyframes))
        assertEquals(12_000L, SplitPlanner.snapToKeyframe(12_000L, keyframes))
        assertNull(SplitPlanner.snapToKeyframe(500L, listOf(1_000L)))
    }

    @Test
    fun `keyframe warning fires only for meaningful backward snaps`() {
        assertTrue(SplitPlanner.needsKeyframeWarning(markMs = 11_500L, snappedMs = 8_000L))
        assertFalse(SplitPlanner.needsKeyframeWarning(markMs = 11_500L, snappedMs = 11_480L))
        assertFalse(SplitPlanner.needsKeyframeWarning(markMs = 11_500L, snappedMs = 11_500L))
    }

    // --- deterministic numbered filenames ---

    @Test
    fun `clip file names are deterministic and zero padded`() {
        assertEquals("Beach_01.mp4", SplitPlanner.clipFileName("Beach", 0))
        assertEquals("Beach_10.mp4", SplitPlanner.clipFileName("Beach", 9))
        assertEquals("Beach_02.mp4", SplitPlanner.clipFileName("Beach.mp4", 1))
    }

    @Test
    fun `part names carry the total when known and stay clean`() {
        assertEquals(
            "Beach_part_1of7.mp4",
            SplitPlanner.clipFileName("Beach", 0, total = 7)
        )
        assertEquals(
            "Beach_part_3of7.mp4",
            SplitPlanner.clipFileName("Beach.mp4", 2, total = 7)
        )
        assertEquals(
            "Beach_part_7of7.mp4",
            SplitPlanner.clipFileName("Beach", 6, total = 7)
        )
        // Single-part split keeps the plain numbered form.
        assertEquals("Beach_01.mp4", SplitPlanner.clipFileName("Beach", 0, total = 1))
    }

    @Test
    fun `sanitize strips illegal characters and always returns a usable base`() {
        assertEquals("My_Trip_2026", SplitPlanner.sanitizeBaseName("My Trip/2026!.mp4"))
        assertEquals("video", SplitPlanner.sanitizeBaseName("///"))
        assertEquals("video", SplitPlanner.sanitizeBaseName(""))
        assertEquals("a.b", SplitPlanner.sanitizeBaseName("a.b.mp4"))
        // Numeric Photo Picker ids must never become folder names (Oppo bug).
        assertEquals("video", SplitPlanner.sanitizeBaseName("1001251403"))
        assertEquals("video", SplitPlanner.sanitizeBaseName("1001251403.mp4"))
        assertEquals("2026_trip", SplitPlanner.sanitizeBaseName("2026_trip.mp4"))
    }
}
