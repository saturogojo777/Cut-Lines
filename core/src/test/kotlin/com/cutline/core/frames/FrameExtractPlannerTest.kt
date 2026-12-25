package com.cutline.core.frames

import com.cutline.core.frames.FrameExtractPlanner.Mode
import com.cutline.core.frames.FrameExtractPlanner.Plan
import com.cutline.core.frames.FrameExtractPlanner.StillFormat
import com.cutline.core.frames.FrameExtractPlanner.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameExtractPlannerTest {

    @Test
    fun `single mode clamps the scrub position inside the video`() {
        val plan = FrameExtractPlanner.plan(Mode.SINGLE, 60_000L, singleMs = 12_345L)
        assertEquals(listOf(12_345L), plan.timestampsMs)
        assertFalse(plan.capped)
        // beyond the end clamps to the last millisecond
        val late = FrameExtractPlanner.plan(Mode.SINGLE, 60_000L, singleMs = 600_000L)
        assertEquals(listOf(59_999L), late.timestampsMs)
        // negative clamps to zero
        val early = FrameExtractPlanner.plan(Mode.SINGLE, 60_000L, singleMs = -50L)
        assertEquals(listOf(0L), early.timestampsMs)
    }

    @Test
    fun `every n sec walks from zero while inside the duration`() {
        val plan = FrameExtractPlanner.plan(
            Mode.EVERY_N_SEC, 12_000L, intervalSec = 5
        )
        assertEquals(listOf(0L, 5_000L, 10_000L), plan.timestampsMs)
        assertFalse(plan.capped)
        // exact multiple stops before duration
        val exact = FrameExtractPlanner.plan(
            Mode.EVERY_N_SEC, 10_000L, intervalSec = 5
        )
        assertEquals(listOf(0L, 5_000L), exact.timestampsMs)
        // 1s steps on a 3s clip
        val dense = FrameExtractPlanner.plan(
            Mode.EVERY_N_SEC, 3_000L, intervalSec = 1
        )
        assertEquals(listOf(0L, 1_000L, 2_000L), dense.timestampsMs)
    }

    @Test
    fun `every n sec caps at one hundred frames and reports it`() {
        // 600s at 1s steps would be 600 frames -> capped to the first 100
        val plan = FrameExtractPlanner.plan(
            Mode.EVERY_N_SEC, 600_000L, intervalSec = 1
        )
        assertEquals(100, plan.frameCount)
        assertTrue(plan.capped)
        assertEquals(0L, plan.timestampsMs.first())
        assertEquals(99_000L, plan.timestampsMs.last())
    }

    @Test
    fun `equal count centers frames between start and end`() {
        val plan = FrameExtractPlanner.plan(
            Mode.EQUAL_COUNT, 100_000L, count = 4
        )
        // (2i+1)*100000/8 = 12500, 37500, 62500, 87500
        assertEquals(
            listOf(12_500L, 37_500L, 62_500L, 87_500L),
            plan.timestampsMs
        )
        assertFalse(plan.capped)
        // count=1 grabs the middle
        val mid = FrameExtractPlanner.plan(
            Mode.EQUAL_COUNT, 90_000L, count = 1
        )
        assertEquals(listOf(45_000L), mid.timestampsMs)
        // count=2 -> quarter and three-quarter points
        val halves = FrameExtractPlanner.plan(
            Mode.EQUAL_COUNT, 80_000L, count = 2
        )
        assertEquals(listOf(20_000L, 60_000L), halves.timestampsMs)
    }

    @Test
    fun `equal count coerces into the supported band`() {
        val huge = FrameExtractPlanner.plan(
            Mode.EQUAL_COUNT, 60_000L, count = 500
        )
        assertEquals(100, huge.frameCount)
        val zero = FrameExtractPlanner.plan(
            Mode.EQUAL_COUNT, 60_000L, count = 0
        )
        assertEquals(1, zero.frameCount)
        assertEquals(1, FrameExtractPlanner.coerceCount(0))
        assertEquals(100, FrameExtractPlanner.coerceCount(10_000))
    }

    @Test
    fun `empty videos plan no frames`() {
        assertTrue(
            FrameExtractPlanner.plan(Mode.SINGLE, 0L, singleMs = 0L)
                .timestampsMs.isEmpty()
        )
        assertTrue(
            FrameExtractPlanner.plan(Mode.EVERY_N_SEC, 0L, intervalSec = 5)
                .timestampsMs.isEmpty()
        )
        assertTrue(
            FrameExtractPlanner.plan(Mode.EQUAL_COUNT, -5L, count = 10)
                .timestampsMs.isEmpty()
        )
    }

    @Test
    fun `frame names pad the index and follow the format`() {
        assertEquals(
            "clip_frame_001.jpg",
            FrameExtractPlanner.frameFileName("clip.mp4", 1, StillFormat.JPEG)
        )
        assertEquals(
            "clip_frame_042.png",
            FrameExtractPlanner.frameFileName("clip.mp4", 42, StillFormat.PNG)
        )
        assertEquals(
            "my_clip_frame_100.jpg",
            FrameExtractPlanner.frameFileName("my clip.mp4", 100, StillFormat.JPEG)
        )
        assertEquals(
            "video_frame_001.jpg",
            FrameExtractPlanner.frameFileName("", 1, StillFormat.JPEG)
        )
    }

    @Test
    fun `still formats carry extensions and mime types`() {
        assertEquals("jpg", StillFormat.JPEG.extension)
        assertEquals("png", StillFormat.PNG.extension)
        assertEquals("image/jpeg", StillFormat.JPEG.mimeType)
        assertEquals("image/png", StillFormat.PNG.mimeType)
    }

    @Test
    fun `validation rejects empty plans and unreadable videos`() {
        val ok = FrameExtractPlanner.plan(Mode.SINGLE, 60_000L, singleMs = 1_000L)
        assertEquals(Validation.Ok, FrameExtractPlanner.validate(60_000L, ok))
        assertTrue(
            FrameExtractPlanner.validate(0L, ok) is Validation.Invalid
        )
        assertTrue(
            FrameExtractPlanner.validate(60_000L, Plan(emptyList(), false))
                is Validation.Invalid
        )
    }

    @Test
    fun `interval coercion respects the supported band`() {
        assertEquals(1, FrameExtractPlanner.coerceIntervalSec(0))
        assertEquals(5, FrameExtractPlanner.coerceIntervalSec(5))
        assertEquals(3600, FrameExtractPlanner.coerceIntervalSec(99_999))
    }
}
