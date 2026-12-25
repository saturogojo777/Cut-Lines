package com.cutline.core.gif

import com.cutline.core.gif.GifPlanner.Fps
import com.cutline.core.gif.GifPlanner.Loop
import com.cutline.core.gif.GifPlanner.WidthPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GifPlannerTest {

    @Test
    fun `frame times start exactly at start and step by the fps interval`() {
        val times = GifPlanner.frameTimesMs(1000L, 6000L, 10)
        assertEquals(50, times.size)
        assertEquals(1000L, times.first())
        assertEquals(5900L, times.last())
    }

    @Test
    fun `frame times at five fps step two hundred ms`() {
        val times = GifPlanner.frameTimesMs(0L, 5000L, 5)
        assertEquals(25, times.size)
        assertEquals(0L, times.first())
        assertEquals(4800L, times.last())
    }

    @Test
    fun `frame times are empty for an empty or reversed range`() {
        assertTrue(GifPlanner.frameTimesMs(5000L, 5000L, 10).isEmpty())
        assertTrue(GifPlanner.frameTimesMs(6000L, 5000L, 10).isEmpty())
    }

    @Test
    fun `delay centiseconds map from the fps presets`() {
        assertEquals(20, GifPlanner.delayCs(5))
        assertEquals(12, GifPlanner.delayCs(8))
        assertEquals(10, GifPlanner.delayCs(10))
        assertEquals(8, GifPlanner.delayCs(12))
        assertEquals(7, GifPlanner.delayCs(15))
        assertEquals(2, GifPlanner.delayCs(0))
    }

    @Test
    fun `width preset shrinks but never upscales`() {
        assertEquals(640 to 360, GifPlanner.resolveSize(1920, 1080, WidthPreset.W640))
        assertEquals(320 to 240, GifPlanner.resolveSize(320, 240, WidthPreset.W640))
        assertEquals(480 to 270, GifPlanner.resolveSize(1280, 720, WidthPreset.W480))
    }

    @Test
    fun `unusable display falls back before scaling`() {
        assertEquals(480 to 270, GifPlanner.resolveSize(0, 0, WidthPreset.W480))
    }

    @Test
    fun `plan carries times delays size and loop`() {
        val plan = GifPlanner.plan(2000L, 7000L, Fps.FPS10, WidthPreset.W320, Loop.INFINITE, 1920, 1080)!!
        assertEquals(50, plan.frameTimesMs.size)
        assertEquals(10, plan.delayCs)
        assertEquals(320 to 180, plan.width to plan.height)
        assertEquals(0, plan.loopCount)
    }

    @Test
    fun `play once plan has no loop count`() {
        val plan = GifPlanner.plan(0L, 2000L, Fps.FPS5, WidthPreset.W480, Loop.ONCE, 640, 480)!!
        assertNull(plan.loopCount)
    }

    @Test
    fun `plan is null when no frame fits the range`() {
        assertNull(GifPlanner.plan(1000L, 1000L, Fps.FPS10, WidthPreset.W320, Loop.ONCE, 640, 480))
    }

    @Test
    fun `validate flags empty overlong and out of bounds ranges`() {
        assertTrue(GifPlanner.validate(5000L, 5000L, 60_000L).any { it.contains("after") })
        assertTrue(GifPlanner.validate(0L, 21_000L, 60_000L).any { it.contains("20 seconds") })
        assertTrue(GifPlanner.validate(0L, 61_000L - 40_000L, 20_000L).any { it.contains("past the video") })
        assertTrue(GifPlanner.validate(0L, 20_000L, 60_000L).isEmpty())
        assertTrue(GifPlanner.validate(40_000L, 60_000L, 60_000L).isEmpty())
    }

    @Test
    fun `output file name is the base plus gif`() {
        assertEquals("my clip.gif", GifPlanner.outputFileName("my clip.mp4"))
        assertEquals("a_b.gif", GifPlanner.outputFileName("a/b.mp4"))
        assertEquals("video.gif", GifPlanner.outputFileName(".mp4"))
    }
}
