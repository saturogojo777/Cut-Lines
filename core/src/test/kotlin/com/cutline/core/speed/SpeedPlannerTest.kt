package com.cutline.core.speed

import com.cutline.core.speed.SpeedPlanner.AudioMode
import com.cutline.core.speed.SpeedPlanner.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedPlannerTest {

    @Test
    fun `output duration divides by speed`() {
        assertEquals(60_000L, SpeedPlanner.outputDurationMs(120_000L, 2f))
        assertEquals(240_000L, SpeedPlanner.outputDurationMs(60_000L, 0.25f))
        assertEquals(120_000L, SpeedPlanner.outputDurationMs(120_000L, 1f))
        // rounding: 10s at 3x = 3.333s -> 3333ms
        assertEquals(3_333L, SpeedPlanner.outputDurationMs(10_000L, 3f))
        assertEquals(0L, SpeedPlanner.outputDurationMs(0L, 2f))
        assertEquals(0L, SpeedPlanner.outputDurationMs(5_000L, 0f))
    }

    @Test
    fun `speed validation bounds the presets`() {
        assertTrue(SpeedPlanner.validate(1_000L, 0.25f) is Validation.Ok)
        assertTrue(SpeedPlanner.validate(1_000L, 4f) is Validation.Ok)
        assertTrue(SpeedPlanner.validate(1_000L, 1f) is Validation.Ok)
        assertTrue(SpeedPlanner.validate(1_000L, 0f) is Validation.Invalid)
        assertTrue(SpeedPlanner.validate(1_000L, 0.1f) is Validation.Invalid)
        assertTrue(SpeedPlanner.validate(1_000L, 5f) is Validation.Invalid)
        assertTrue(SpeedPlanner.validate(1_000L, Float.NaN) is Validation.Invalid)
        assertTrue(SpeedPlanner.validate(0L, 2f) is Validation.Invalid)
        assertTrue(SpeedPlanner.validate(-1L, 2f) is Validation.Invalid)
    }

    @Test
    fun `speed label trims trailing zeros`() {
        assertEquals("2", SpeedPlanner.speedLabel(2f))
        assertEquals("1", SpeedPlanner.speedLabel(1f))
        assertEquals("4", SpeedPlanner.speedLabel(4f))
        assertEquals("0.5", SpeedPlanner.speedLabel(0.5f))
        assertEquals("0.25", SpeedPlanner.speedLabel(0.25f))
        assertEquals("0.75", SpeedPlanner.speedLabel(0.75f))
        assertEquals("1.5", SpeedPlanner.speedLabel(1.5f))
        assertEquals("1.25", SpeedPlanner.speedLabel(1.25f))
    }

    @Test
    fun `output name appends the speed suffix`() {
        assertEquals("clip_2x.mp4", SpeedPlanner.outputFileName("clip.mp4", 2f))
        assertEquals("clip_0.5x.mp4", SpeedPlanner.outputFileName("clip.mp4", 0.5f))
        assertEquals("my_clip_0.25x.mp4", SpeedPlanner.outputFileName("my clip.mp4", 0.25f))
        assertEquals("video_1x.mp4", SpeedPlanner.outputFileName("", 1f))
    }

    @Test
    fun `frame rate cap only applies when speeding up`() {
        assertNull(SpeedPlanner.frameRateCap(30f, 1f))
        assertNull(SpeedPlanner.frameRateCap(30f, 0.5f))
        assertEquals(30, SpeedPlanner.frameRateCap(30f, 2f))
        assertEquals(24, SpeedPlanner.frameRateCap(23.976f, 2f))
        assertEquals(60, SpeedPlanner.frameRateCap(59.94f, 1.5f))
        // unknown fps -> sane fallback
        assertEquals(30, SpeedPlanner.frameRateCap(null, 4f))
        assertEquals(30, SpeedPlanner.frameRateCap(0f, 4f))
        // clamped bounds
        assertEquals(15, SpeedPlanner.frameRateCap(8f, 4f))
        assertEquals(120, SpeedPlanner.frameRateCap(240f, 2f))
    }

    @Test
    fun `presets stay inside the valid band`() {
        assertTrue(SpeedPlanner.PRESETS.all { SpeedPlanner.isValidSpeed(it) })
        assertEquals(8, SpeedPlanner.PRESETS.size)
        assertEquals(0.25f, SpeedPlanner.PRESETS.first())
        assertEquals(4f, SpeedPlanner.PRESETS.last())
    }

    @Test
    fun `audio modes carry display labels`() {
        assertEquals("Keep Pitch", AudioMode.KEEP_PITCH.label)
        assertEquals("Natural", AudioMode.NATURAL.label)
        assertEquals("Mute", AudioMode.MUTE.label)
    }
}
