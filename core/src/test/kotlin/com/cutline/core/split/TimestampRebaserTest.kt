package com.cutline.core.split

import org.junit.Assert.assertEquals
import org.junit.Test

class TimestampRebaserTest {

    @Test
    fun `first clip maps absolute timestamps unchanged`() {
        val rebaser = TimestampRebaser(0L)
        assertEquals(0L, rebaser.map(0, 0L))
        assertEquals(33_000L, rebaser.map(0, 33_000L))
        assertEquals(66_000L, rebaser.map(0, 66_000L))
    }

    @Test
    fun `continuation clip rebases to its own start`() {
        val rebaser = TimestampRebaser(0L)
        rebaser.map(0, 29_000_000L)
        rebaser.reset(30_000_000L)
        assertEquals(0L, rebaser.map(0, 30_000_000L))
        assertEquals(33_000L, rebaser.map(0, 30_033_000L))
    }

    @Test
    fun `samples before the clip start clamp at zero`() {
        // AAC priming can report a first audio sample slightly before the
        // video keyframe that opens the clip.
        val rebaser = TimestampRebaser(5_000_000L)
        assertEquals(0L, rebaser.map(1, 4_999_000L))
        assertEquals(1_000L, rebaser.map(1, 5_001_000L))
    }

    @Test
    fun `repeated and backward timestamps become strictly increasing per track`() {
        val rebaser = TimestampRebaser(0L)
        assertEquals(1_000L, rebaser.map(1, 1_000L))
        assertEquals(1_001L, rebaser.map(1, 1_000L)) // repeat clamped forward
        assertEquals(1_002L, rebaser.map(1, 500L)) // backward clamped forward
        assertEquals(2_000L, rebaser.map(1, 2_000L))
    }

    @Test
    fun `tracks clamp independently`() {
        val rebaser = TimestampRebaser(0L)
        assertEquals(10_000L, rebaser.map(0, 10_000L))
        assertEquals(9_000L, rebaser.map(1, 9_000L))
        assertEquals(10_001L, rebaser.map(0, 9_500L))
        assertEquals(9_001L, rebaser.map(1, 9_000L))
    }

    @Test
    fun `reset clears per-track history`() {
        val rebaser = TimestampRebaser(0L)
        rebaser.map(0, 60_000_000L)
        rebaser.reset(60_000_000L)
        assertEquals(0L, rebaser.map(0, 60_000_000L))
        assertEquals(33_000L, rebaser.map(0, 60_033_000L))
    }
}
