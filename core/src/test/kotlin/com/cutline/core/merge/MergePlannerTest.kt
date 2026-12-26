package com.cutline.core.merge

import com.cutline.core.merge.MergePlanner.ClipSpec
import com.cutline.core.merge.MergePlanner.ResolutionPreset
import com.cutline.core.merge.MergePlanner.Validation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MergePlannerTest {

    private fun clip(
        name: String = "clip",
        durationMs: Long = 5_000L,
        w: Int = 1920,
        h: Int = 1080,
        rotation: Int = 0,
        audio: Boolean = true
    ) = ClipSpec(name, durationMs, w, h, rotation, audio)

    @Test
    fun `validate requires at least two readable clips`() {
        assertTrue(MergePlanner.validate(emptyList()) is Validation.Invalid)
        assertTrue(MergePlanner.validate(listOf(clip())) is Validation.Invalid)
        assertEquals(Validation.Ok, MergePlanner.validate(listOf(clip(), clip())))
        val bad = listOf(clip(), clip(durationMs = 0L))
        val result = MergePlanner.validate(bad)
        assertTrue(result is Validation.Invalid && result.reason.contains("Clip 2"))
    }

    @Test
    fun `validate caps the list at ten clips`() {
        val ten = List(10) { clip() }
        val eleven = List(11) { clip() }
        assertEquals(Validation.Ok, MergePlanner.validate(ten))
        assertTrue(MergePlanner.validate(eleven) is Validation.Invalid)
    }

    @Test
    fun `move up and down reorder without mutating the input`() {
        val a = clip("a"); val b = clip("b"); val c = clip("c")
        val list = listOf(a, b, c)
        assertEquals(listOf(b, a, c), MergePlanner.moveUp(list, 1))
        assertEquals(listOf(a, c, b), MergePlanner.moveDown(list, 1))
        assertEquals(listOf(a, b, c), MergePlanner.moveUp(list, 0))
        assertEquals(listOf(a, b, c), MergePlanner.moveDown(list, 2))
        assertEquals(listOf(a, b, c), list)
    }

    @Test
    fun `remove drops exactly one clip`() {
        val a = clip("a"); val b = clip("b"); val c = clip("c")
        assertEquals(listOf(a, c), MergePlanner.removeAt(listOf(a, b, c), 1))
        assertEquals(listOf(a, b, c), MergePlanner.removeAt(listOf(a, b, c), 9))
    }

    @Test
    fun `total duration sums effective clip durations`() {
        val clips = listOf(clip(durationMs = 1500L), clip(durationMs = 2500L), clip(durationMs = 500L))
        assertEquals(4500L, MergePlanner.totalDurationMs(clips))
        assertEquals(0L, MergePlanner.totalDurationMs(emptyList()))
    }

    @Test
    fun `naming follows the first clip with the merged suffix`() {
        assertEquals("beach_merged", MergePlanner.mergedBaseName("beach"))
        assertEquals("beach_merged.mp4", MergePlanner.outputFileName("beach"))
        assertEquals("my_video_merged.mp4", MergePlanner.outputFileName("my video"))
    }

    @Test
    fun `match first uses the first clip display size even floored`() {
        val clips = listOf(clip(w = 1919, h = 1079), clip(w = 640, h = 480))
        val size = MergePlanner.resolveOutputSize(clips, ResolutionPreset.MATCH_FIRST)
        assertEquals(1918, size.width)
        assertEquals(1078, size.height)
    }

    @Test
    fun `rotation swaps display dimensions for portrait clips`() {
        val portrait = clip(w = 1080, h = 1920, rotation = 90)
        assertEquals(1920, MergePlanner.displaySize(portrait).width)
        assertEquals(1080, MergePlanner.displaySize(portrait).height)
        val size = MergePlanner.resolveOutputSize(
            listOf(portrait, clip()), ResolutionPreset.MATCH_FIRST
        )
        assertEquals(1920, size.width)
        assertEquals(1080, size.height)
    }

    @Test
    fun `boxed presets fit inside the box and never upscale`() {
        // 4K source fits down to the 1080p box preserving aspect
        val big = listOf(clip(w = 3840, h = 2160))
        val down = MergePlanner.resolveOutputSize(big, ResolutionPreset.P1080)
        assertEquals(1920, down.width)
        assertEquals(1080, down.height)
        // 720p source stays 720p under the 1080p preset (no upscale)
        val small = listOf(clip(w = 1280, h = 720))
        val same = MergePlanner.resolveOutputSize(small, ResolutionPreset.P1080)
        assertEquals(1280, same.width)
        assertEquals(720, same.height)
        // portrait fits the landscape 720p box preserving aspect:
        // scale = 720/1280 = 0.5625 -> 404x720 (width even-floored)
        val portrait = listOf(clip(w = 720, h = 1280))
        val fitted = MergePlanner.resolveOutputSize(portrait, ResolutionPreset.P720)
        assertEquals(404, fitted.width)
        assertEquals(720, fitted.height)
    }

    @Test
    fun `audio helpers count silent segments only in audible merges`() {
        val mixed = listOf(clip(audio = true), clip(audio = false), clip(audio = false))
        assertTrue(MergePlanner.anyAudio(mixed))
        assertEquals(2, MergePlanner.silentSegmentCount(mixed))
        val silent = listOf(clip(audio = false), clip(audio = false))
        assertFalse(MergePlanner.anyAudio(silent))
        assertEquals(0, MergePlanner.silentSegmentCount(silent))
    }

    @Test
    fun `orientation mismatch counts only opposite-class clips`() {
        val landscape = ClipSpec("a", 1_000L, 1920, 1080, 0, true)
        val portraitCoded = ClipSpec("b", 1_000L, 1920, 1080, 90, true)
        val portrait = ClipSpec("c", 1_000L, 1080, 1920, 0, true)
        val square = ClipSpec("d", 1_000L, 720, 720, 0, true)
        assertEquals(
            2,
            MergePlanner.mismatchedOrientationCount(listOf(landscape, portraitCoded, portrait, square))
        )
        assertEquals(
            0,
            MergePlanner.mismatchedOrientationCount(listOf(portrait, portraitCoded, square))
        )
        // Square first clip pins no orientation — nothing counts as mismatched.
        assertEquals(
            0,
            MergePlanner.mismatchedOrientationCount(listOf(square, landscape, portrait))
        )
        assertEquals(0, MergePlanner.mismatchedOrientationCount(emptyList()))
    }

    @Test
    fun `empty list resolves to a sane default canvas`() {
        val size = MergePlanner.resolveOutputSize(emptyList(), ResolutionPreset.MATCH_FIRST)
        assertEquals(1280, size.width)
        assertEquals(720, size.height)
    }
}
