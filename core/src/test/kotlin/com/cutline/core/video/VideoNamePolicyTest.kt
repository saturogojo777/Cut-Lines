package com.cutline.core.video

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoNamePolicyTest {

    private val fallback = VideoNamePolicy.fallbackName("20261224_143005")

    @Test
    fun `fallback name is a clean Cutline timestamp`() {
        assertEquals("Cutline_20261224_143005", fallback)
    }

    @Test
    fun `real display names are kept`() {
        assertEquals(
            "VID-20251224-WA0001.mp4",
            VideoNamePolicy.resolveDisplayName("VID-20251224-WA0001.mp4", "1001251403", fallback)
        )
        assertEquals(
            "My Trip.mp4",
            VideoNamePolicy.resolveDisplayName("My Trip.mp4", "1001251403", fallback)
        )
    }

    @Test
    fun `numeric picker id from DISPLAY_NAME is rejected`() {
        // The Oppo A96 defect: DISPLAY_NAME (or its fallback) is the picker id.
        assertEquals(
            fallback,
            VideoNamePolicy.resolveDisplayName("1001251403", "1001251403", fallback)
        )
    }

    @Test
    fun `numeric id with extension is still rejected`() {
        assertTrue(VideoNamePolicy.isNumericIdName("1001251403.mp4"))
        assertFalse(VideoNamePolicy.isUsableDisplayName("1001251403.mp4"))
    }

    @Test
    fun `missing name falls back to the last path segment when usable`() {
        assertEquals(
            "beach_clip",
            VideoNamePolicy.resolveDisplayName(null, "beach_clip", fallback)
        )
        assertEquals(
            fallback,
            VideoNamePolicy.resolveDisplayName(null, null, fallback)
        )
        assertEquals(
            fallback,
            VideoNamePolicy.resolveDisplayName("  ", "", fallback)
        )
    }

    @Test
    fun `names that merely contain digits stay usable`() {
        assertTrue(VideoNamePolicy.isUsableDisplayName("video2026.mp4"))
        assertTrue(VideoNamePolicy.isUsableDisplayName("2026_trip.mp4"))
        assertFalse(VideoNamePolicy.isNumericIdName("2026_trip.mp4"))
    }

    @Test
    fun `single character and blank names are not usable`() {
        assertFalse(VideoNamePolicy.isUsableDisplayName("a"))
        assertFalse(VideoNamePolicy.isUsableDisplayName(""))
        assertFalse(VideoNamePolicy.isUsableDisplayName(null))
    }
}
