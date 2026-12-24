package com.cutline.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {

    @Test
    fun `zero formats as 00_00_00`() {
        assertEquals("00:00.00", TimeFormat.timecode(0L))
    }

    @Test
    fun `12400 ms formats as 00_12_40 matching the locked UI`() {
        assertEquals("00:12.40", TimeFormat.timecode(12_400L))
    }

    @Test
    fun `1240 ms formats as 00_01_24`() {
        assertEquals("00:01.24", TimeFormat.timecode(1_240L))
    }

    @Test
    fun `75555 ms formats as 01_15_55`() {
        assertEquals("01:15.55", TimeFormat.timecode(75_555L))
    }

    @Test
    fun `one hour formats as 60_00_00`() {
        assertEquals("60:00.00", TimeFormat.timecode(3_600_000L))
    }

    @Test
    fun `negative input clamps to zero`() {
        assertEquals("00:00.00", TimeFormat.timecode(-500L))
    }

    @Test
    fun `centiseconds truncate rather than round`() {
        assertEquals("00:00.99", TimeFormat.timecode(999L))
    }

    @Test
    fun `clip count starts at one`() {
        assertEquals(1, TimeFormat.clipCount(0))
        assertEquals(3, TimeFormat.clipCount(2))
        assertEquals(1, TimeFormat.clipCount(-1))
    }
}
