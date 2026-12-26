package com.cutline.core.crop

import com.cutline.core.crop.CropPlanner.AspectPreset
import com.cutline.core.crop.CropPlanner.CropRect
import com.cutline.core.crop.CropPlanner.LayoutMode
import com.cutline.core.crop.CropPlanner.ResolutionPreset
import com.cutline.core.crop.CropPlanner.Size
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropPlannerTest {

    private fun planOk(
        rect: CropRect,
        w: Int = 1920,
        h: Int = 1080,
        res: ResolutionPreset = ResolutionPreset.ORIGINAL,
        layout: LayoutMode = LayoutMode.FIT
    ): CropPlanner.CropPlan =
        (CropPlanner.plan(rect, w, h, res, layout) as CropPlanner.CropResult.Ok).plan

    @Test
    fun `ndc conversion maps full frame to minus one one minus one one`() {
        val ndc = CropPlanner.toNdc(CropRect.FULL)
        assertEquals(-1f, ndc.left, 0.0001f)
        assertEquals(1f, ndc.right, 0.0001f)
        assertEquals(-1f, ndc.bottom, 0.0001f)
        assertEquals(1f, ndc.top, 0.0001f)
    }

    @Test
    fun `ndc conversion flips y so top of frame is plus one`() {
        // top-third crop: UI top=0 bottom=1/3 -> NDC top=1, bottom=1/3
        val ndc = CropPlanner.toNdc(CropRect(0.25f, 0f, 0.75f, 1f / 3f))
        assertEquals(-0.5f, ndc.left, 0.0001f)
        assertEquals(0.5f, ndc.right, 0.0001f)
        assertEquals(1f / 3f, ndc.bottom, 0.001f)
        assertEquals(1f, ndc.top, 0.0001f)
        // bottom-half crop: UI top=0.5 bottom=1 -> NDC top=0, bottom=-1
        val bottom = CropPlanner.toNdc(CropRect(0f, 0.5f, 1f, 1f))
        assertEquals(0f, bottom.top, 0.0001f)
        assertEquals(-1f, bottom.bottom, 0.0001f)
    }

    @Test
    fun `clamp rect orders edges and enforces bounds and minimum`() {
        val flipped = CropPlanner.clampRect(CropRect(0.8f, 0.9f, 0.2f, 0.1f))
        assertEquals(0.2f, flipped.left, 0.0001f)
        assertEquals(0.1f, flipped.top, 0.0001f)
        assertEquals(0.8f, flipped.right, 0.0001f)
        assertEquals(0.9f, flipped.bottom, 0.0001f)

        val outOfBounds = CropPlanner.clampRect(CropRect(-0.5f, -1f, 1.5f, 2f))
        assertEquals(CropRect.FULL, outOfBounds)

        val tiny = CropPlanner.clampRect(CropRect(0.4f, 0.4f, 0.41f, 0.41f))
        assertTrue(tiny.width >= CropPlanner.MIN_CROP_FRACTION - 0.0001f)
        assertTrue(tiny.height >= CropPlanner.MIN_CROP_FRACTION - 0.0001f)
    }

    @Test
    fun `aspect presets resolve to pixel aspects`() {
        assertEquals(null, CropPlanner.aspectFor(AspectPreset.FREE, 1920, 1080))
        assertEquals(16f / 9f, CropPlanner.aspectFor(AspectPreset.LANDSCAPE_16_9, 1920, 1080)!!, 0.0001f)
        assertEquals(9f / 16f, CropPlanner.aspectFor(AspectPreset.PORTRAIT_9_16, 1920, 1080)!!, 0.0001f)
        assertEquals(1f, CropPlanner.aspectFor(AspectPreset.SQUARE_1_1, 1920, 1080)!!, 0.0001f)
        assertEquals(4f / 3f, CropPlanner.aspectFor(AspectPreset.STANDARD_4_3, 1920, 1080)!!, 0.0001f)
        assertEquals(16f / 9f, CropPlanner.aspectFor(AspectPreset.ORIGINAL, 1920, 1080)!!, 0.0001f)
        assertEquals(9f / 16f, CropPlanner.aspectFor(AspectPreset.ORIGINAL, 1080, 1920)!!, 0.0001f)
        assertEquals(null, CropPlanner.aspectFor(AspectPreset.ORIGINAL, 0, 0))
    }

    @Test
    fun `fit rect to aspect keeps center and clamps inside frame`() {
        // square lock on a 16:9 frame, starting from full frame
        val fitted = CropPlanner.fitRectToAspect(CropRect.FULL, 1f, 1920, 1080)
        assertEquals(0.5625f, fitted.width, 0.001f)
        assertEquals(1f, fitted.height, 0.001f)
        assertEquals(0.21875f, fitted.left, 0.001f)
        assertEquals(0f, fitted.top, 0.001f)
        // pixel aspect of result is 1:1
        val pxAspect = (fitted.width * 1920f) / (fitted.height * 1080f)
        assertEquals(1f, pxAspect, 0.002f)

        // off-center small rect keeps its center
        val small = CropPlanner.fitRectToAspect(CropRect(0.1f, 0.2f, 0.3f, 0.4f), 16f / 9f, 1920, 1080)
        assertEquals(0.2f, (small.left + small.right) / 2f, 0.001f)
        assertEquals(0.3f, (small.top + small.bottom) / 2f, 0.001f)
        assertTrue(small.left >= 0f && small.right <= 1f)
        assertTrue(small.top >= 0f && small.bottom <= 1f)
    }

    @Test
    fun `output size original floors to even with minimum two`() {
        assertEquals(Size(1920, 1080), CropPlanner.outputSize(Size(1920, 1080), ResolutionPreset.ORIGINAL))
        assertEquals(Size(1918, 1078), CropPlanner.outputSize(Size(1919, 1079), ResolutionPreset.ORIGINAL))
        assertEquals(Size(2, 2), CropPlanner.outputSize(Size(1, 1), ResolutionPreset.ORIGINAL))
    }

    @Test
    fun `output size presets downscale and never upscale`() {
        // 4K crop into 720p
        assertEquals(Size(1280, 720), CropPlanner.outputSize(Size(3840, 2160), ResolutionPreset.P720))
        // small crop into 1080p: scaled down to crop long edge, aspect preserved
        assertEquals(Size(640, 360), CropPlanner.outputSize(Size(640, 480), ResolutionPreset.P1080))
        // exact 1080p crop stays 1080p
        assertEquals(Size(1920, 1080), CropPlanner.outputSize(Size(1920, 1080), ResolutionPreset.P1080))
        // 480p box is 854 wide
        assertEquals(Size(854, 480), CropPlanner.outputSize(Size(1920, 1080), ResolutionPreset.P480))
    }

    @Test
    fun `output size presets swap frame for portrait crops`() {
        // portrait crop 480x640 into 1080p -> frame 1080x1920 scaled by 640/1920
        assertEquals(Size(360, 640), CropPlanner.outputSize(Size(480, 640), ResolutionPreset.P1080))
        // full portrait 1080x1920 crop into 720p -> 720x1280
        assertEquals(Size(720, 1280), CropPlanner.outputSize(Size(1080, 1920), ResolutionPreset.P720))
    }

    @Test
    fun `plan rejects tiny crops and unusable dims`() {
        // 0.02 min fraction on a 640px frame = 13px < 16px guard
        val tiny = CropPlanner.plan(CropRect(0.4f, 0.4f, 0.405f, 0.9f), 640, 360,
            ResolutionPreset.ORIGINAL, LayoutMode.FIT)
        assertTrue(tiny is CropPlanner.CropResult.Invalid)

        val noDims = CropPlanner.plan(CropRect.FULL, 0, 1080,
            ResolutionPreset.ORIGINAL, LayoutMode.FIT)
        assertTrue(noDims is CropPlanner.CropResult.Invalid)
    }

    @Test
    fun `plan computes ndc cropped pixels and output`() {
        val plan = planOk(CropRect(0.25f, 0f, 0.75f, 1f))
        assertEquals(Size(960, 1080), plan.croppedPx)
        assertEquals(Size(960, 1080), plan.output)
        assertEquals(-0.5f, plan.ndc.left, 0.0001f)
        assertEquals(0.5f, plan.ndc.right, 0.0001f)
        assertEquals(-1f, plan.ndc.bottom, 0.0001f)
        assertEquals(1f, plan.ndc.top, 0.0001f)

        val resized = planOk(
            CropRect.FULL, res = ResolutionPreset.P720, layout = LayoutMode.FILL
        )
        assertEquals(Size(1280, 720), resized.output)
        assertEquals(LayoutMode.FILL, resized.layout)
    }

    @Test
    fun `labels and default state detection`() {
        assertEquals("Free", CropPlanner.aspectLabel(AspectPreset.FREE))
        assertEquals("9:16", CropPlanner.aspectLabel(AspectPreset.PORTRAIT_9_16))
        assertEquals("Fit", CropPlanner.layoutLabel(LayoutMode.FIT))
        assertEquals("Fill", CropPlanner.layoutLabel(LayoutMode.FILL))
        assertEquals("Stretch", CropPlanner.layoutLabel(LayoutMode.STRETCH))
        assertEquals("Original", CropPlanner.resolutionLabel(ResolutionPreset.ORIGINAL))
        assertEquals("1080p", CropPlanner.resolutionLabel(ResolutionPreset.P1080))
        assertEquals("720p", CropPlanner.resolutionLabel(ResolutionPreset.P720))
        assertEquals("480p", CropPlanner.resolutionLabel(ResolutionPreset.P480))

        assertTrue(
            CropPlanner.isDefaultState(
                CropRect.FULL, AspectPreset.FREE, LayoutMode.FIT, ResolutionPreset.ORIGINAL
            )
        )
        assertTrue(
            !CropPlanner.isDefaultState(
                CropRect(0.1f, 0f, 1f, 1f), AspectPreset.FREE, LayoutMode.FIT, ResolutionPreset.ORIGINAL
            )
        )
    }

    @Test
    fun `output naming is deterministic`() {
        assertEquals("holiday_cropped.mp4", CropPlanner.outputFileName("holiday"))
    }

    @Test
    fun `fill trims sides when crop is wider than the output frame`() {
        val (w, h) = CropPlanner.visibleFractions(
            1920, 1080, 1080, 1920, CropPlanner.LayoutMode.FILL
        )
        assertEquals(0.3158f, w, 0.001f)
        assertEquals(1f, h, 0.001f)
    }

    @Test
    fun `fill trims top and bottom when crop is taller than the output frame`() {
        val (w, h) = CropPlanner.visibleFractions(
            1080, 1080, 1920, 1080, CropPlanner.LayoutMode.FILL
        )
        assertEquals(1f, w, 0.001f)
        assertEquals(0.5625f, h, 0.001f)
    }

    @Test
    fun `fit and stretch never trim and degenerate sizes stay full`() {
        assertEquals(
            1f to 1f,
            CropPlanner.visibleFractions(1920, 1080, 1080, 1920, CropPlanner.LayoutMode.FIT)
        )
        assertEquals(
            1f to 1f,
            CropPlanner.visibleFractions(1920, 1080, 1080, 1920, CropPlanner.LayoutMode.STRETCH)
        )
        assertEquals(
            1f to 1f,
            CropPlanner.visibleFractions(0, 0, 0, 0, CropPlanner.LayoutMode.FILL)
        )
        // Same aspect: nothing trimmed even in FILL.
        assertEquals(
            1f to 1f,
            CropPlanner.visibleFractions(1280, 720, 1920, 1080, CropPlanner.LayoutMode.FILL)
        )
    }
}
