package com.cutline.core.trim

import com.cutline.core.trim.TrimPlanner.ParseResult
import com.cutline.core.trim.TrimPlanner.TrimResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrimPlannerTest {

    // --- plan ---

    @Test
    fun `plan accepts a valid range and reports its duration`() {
        val ok = TrimPlanner.planTrim(60_000L, 3_250L, 9_750L) as TrimResult.Ok
        assertEquals(3_250L, ok.range.startMs)
        assertEquals(9_750L, ok.range.endMs)
        assertEquals(6_500L, ok.range.durationMs)
    }

    @Test
    fun `plan clamps out-of-bounds ends into the video`() {
        val ok = TrimPlanner.planTrim(10_000L, -500L, 20_000L) as TrimResult.Ok
        assertEquals(0L, ok.range.startMs)
        assertEquals(10_000L, ok.range.endMs)
    }

    @Test
    fun `plan rejects inverted ranges and unknown durations`() {
        assertTrue(TrimPlanner.planTrim(10_000L, 5_000L, 5_000L) is TrimResult.Invalid)
        assertTrue(TrimPlanner.planTrim(10_000L, 6_000L, 5_000L) is TrimResult.Invalid)
        assertTrue(TrimPlanner.planTrim(0L, 0L, 0L) is TrimResult.Invalid)
    }

    @Test
    fun `plan rejects sub-minimum ranges but accepts exactly the minimum`() {
        val tooShort = TrimPlanner.planTrim(10_000L, 1_000L, 1_400L) as TrimResult.TooShort
        assertEquals(400L, tooShort.durationMs)
        assertTrue(TrimPlanner.planTrim(10_000L, 1_000L, 1_500L) is TrimResult.Ok)
        val tinyVideo = TrimPlanner.planTrim(300L, 0L, 300L) as TrimResult.TooShort
        assertEquals(300L, tinyVideo.durationMs)
    }

    @Test
    fun `handle moves respect bounds and the minimum gap`() {
        // start cannot pass end-500ms nor go below 0
        assertEquals(9_500L, TrimPlanner.moveStart(10_000L, 20_000L))
        assertEquals(0L, TrimPlanner.moveStart(10_000L, -5L))
        assertEquals(4_000L, TrimPlanner.moveStart(10_000L, 4_000L))
        // end cannot precede start+500ms nor exceed duration
        assertEquals(4_500L, TrimPlanner.moveEnd(4_000L, 10_000L, 100L))
        assertEquals(10_000L, TrimPlanner.moveEnd(4_000L, 10_000L, 99_000L))
        assertEquals(9_000L, TrimPlanner.moveEnd(4_000L, 10_000L, 9_000L))
    }

    // --- timecode format ---

    @Test
    fun `format renders MM SS millis with zero padding`() {
        assertEquals("00:00.000", TrimPlanner.formatTimecode(0L))
        assertEquals("01:01.234", TrimPlanner.formatTimecode(61_234L))
        assertEquals("00:03.250", TrimPlanner.formatTimecode(3_250L))
        assertEquals("61:01.007", TrimPlanner.formatTimecode(3_661_007L))
        assertEquals("00:00.000", TrimPlanner.formatTimecode(-12L))
    }

    // --- timecode parse ---

    @Test
    fun `parse accepts MM SS millis and common variants`() {
        assertEquals(3_250L, (TrimPlanner.parseTimecode("00:03.250") as ParseResult.Ok).ms)
        assertEquals(184_500L, (TrimPlanner.parseTimecode("3:4.5") as ParseResult.Ok).ms)
        assertEquals(600_000L, (TrimPlanner.parseTimecode("10:00") as ParseResult.Ok).ms)
        assertEquals(1_250L, (TrimPlanner.parseTimecode(" 00:01.25 ") as ParseResult.Ok).ms)
        assertEquals(90_500L, (TrimPlanner.parseTimecode("90.5") as ParseResult.Ok).ms)
        assertEquals(3_723_004L, (TrimPlanner.parseTimecode("01:02:03.004") as ParseResult.Ok).ms)
        assertEquals(45_296_789L, (TrimPlanner.parseTimecode("12:34:56.789") as ParseResult.Ok).ms)
    }

    @Test
    fun `parse round-trips through format`() {
        val parsed = (TrimPlanner.parseTimecode("01:01.234") as ParseResult.Ok).ms
        assertEquals("01:01.234", TrimPlanner.formatTimecode(parsed))
    }

    @Test
    fun `parse rejects malformed input without guessing`() {
        assertTrue(TrimPlanner.parseTimecode("") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("abc") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("1:60.000") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("1:2:3:4") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("1:02.1234") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("-1:00.000") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("1..5") is ParseResult.Error)
        assertTrue(TrimPlanner.parseTimecode("12:34.") is ParseResult.Error)
    }

    // --- frame math ---

    @Test
    fun `frame duration rounds to whole milliseconds`() {
        assertEquals(33L, TrimPlanner.frameDurationMs(30.0))
        assertEquals(17L, TrimPlanner.frameDurationMs(60.0))
        assertEquals(42L, TrimPlanner.frameDurationMs(24.0))
        assertEquals(1L, TrimPlanner.frameDurationMs(2_000.0))
        // unusable fps falls back to 30
        assertEquals(33L, TrimPlanner.frameDurationMs(0.0))
        assertEquals(33L, TrimPlanner.frameDurationMs(Double.NaN))
    }

    @Test
    fun `frame stepping clamps at both ends`() {
        assertEquals(1_033L, TrimPlanner.stepForward(1_000L, 30.0, 10_000L))
        assertEquals(10_000L, TrimPlanner.stepForward(9_990L, 30.0, 10_000L))
        assertEquals(967L, TrimPlanner.stepBackward(1_000L, 30.0))
        assertEquals(0L, TrimPlanner.stepBackward(10L, 30.0))
        assertEquals(0L, TrimPlanner.stepBackward(0L, 30.0))
    }

    @Test
    fun `frame index and time are inverses at 30 fps`() {
        assertEquals(30L, TrimPlanner.frameIndexAt(1_000L, 30.0))
        assertEquals(0L, TrimPlanner.frameIndexAt(0L, 30.0))
        assertEquals(1_000L, TrimPlanner.timeForFrame(30L, 30.0))
        assertEquals(0L, TrimPlanner.timeForFrame(0L, 30.0))
    }

    @Test
    fun `fps parsing is defensive with a 30 fps fallback`() {
        assertEquals(29.97, TrimPlanner.parseFps("29.97"), 0.001)
        assertEquals(30.0, TrimPlanner.parseFps("30"), 0.001)
        assertEquals(30.0, TrimPlanner.parseFps(null), 0.001)
        assertEquals(30.0, TrimPlanner.parseFps("abc"), 0.001)
        assertEquals(30.0, TrimPlanner.parseFps("999"), 0.001)
        assertEquals(30.0, TrimPlanner.parseFps("0"), 0.001)
    }
}
