package com.cutline.core.rotate

import com.cutline.core.rotate.RotatePlanner.Size
import com.cutline.core.rotate.RotatePlanner.TransformState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RotatePlannerTest {

    @Test
    fun `quarter turns normalize into zero to three`() {
        assertEquals(0, RotatePlanner.normalizeQuarters(0))
        assertEquals(1, RotatePlanner.normalizeQuarters(1))
        assertEquals(3, RotatePlanner.normalizeQuarters(-1))
        assertEquals(0, RotatePlanner.normalizeQuarters(4))
        assertEquals(1, RotatePlanner.normalizeQuarters(5))
        assertEquals(2, RotatePlanner.normalizeQuarters(-2))
        assertEquals(0, TransformState(quarterTurns = 8).normalizedQuarters)
    }

    @Test
    fun `display size swaps only for odd metadata rotations`() {
        assertEquals(Size(1920, 1080), RotatePlanner.displaySize(1920, 1080, 0))
        assertEquals(Size(1080, 1920), RotatePlanner.displaySize(1920, 1080, 90))
        assertEquals(Size(1920, 1080), RotatePlanner.displaySize(1920, 1080, 180))
        assertEquals(Size(1080, 1920), RotatePlanner.displaySize(1920, 1080, 270))
        assertEquals(Size(1080, 1920), RotatePlanner.displaySize(1920, 1080, -90))
        assertEquals(Size(1080, 1920), RotatePlanner.displaySize(1920, 1080, 450))
    }

    @Test
    fun `even floor never goes below 2`() {
        assertEquals(2, RotatePlanner.evenFloor(1))
        assertEquals(2, RotatePlanner.evenFloor(2))
        assertEquals(2, RotatePlanner.evenFloor(3))
        assertEquals(1918, RotatePlanner.evenFloor(1919))
        assertEquals(1080, RotatePlanner.evenFloor(1080))
    }

    @Test
    fun `effective size swaps on odd turns and floors to even`() {
        assertEquals(
            Size(1080, 1920),
            RotatePlanner.effectiveSize(1920, 1080, TransformState(quarterTurns = 1))
        )
        assertEquals(
            Size(1920, 1080),
            RotatePlanner.effectiveSize(1920, 1080, TransformState(quarterTurns = 2))
        )
        assertEquals(
            Size(1918, 1078),
            RotatePlanner.effectiveSize(1919, 1079, TransformState())
        )
        // odd turn: output width derives from display height (1079 -> 1078)
        assertEquals(
            Size(1078, 1918),
            RotatePlanner.effectiveSize(1919, 1079, TransformState(quarterTurns = 3))
        )
        assertEquals(
            Size(2, 2),
            RotatePlanner.effectiveSize(1, 1, TransformState(quarterTurns = 1))
        )
    }

    @Test
    fun `expected coded sizes include baked and metadata-path candidates`() {
        // portrait phone video: coded landscape + 90 metadata -> display 1080x1920
        val rotated = RotatePlanner.expectedCodedSizes(1920, 1080, 90, TransformState(quarterTurns = 1))
        assertEquals(listOf(Size(1920, 1080), Size(1920, 1080)).distinct(), rotated)
        // baked candidate for display 1080x1920 turned once CW -> 1920x1080 (same as coded here);
        // use a distinguishing case: coded 1280x720 no metadata, turn once -> baked 720x1280
        val turned = RotatePlanner.expectedCodedSizes(1280, 720, 0, TransformState(quarterTurns = 1))
        assertEquals(listOf(Size(720, 1280), Size(1280, 720)), turned)
        // identity collapses to one candidate
        val identity = RotatePlanner.expectedCodedSizes(1280, 720, 0, TransformState())
        assertEquals(listOf(Size(1280, 720)), identity)
    }

    @Test
    fun `scale factors carry flip signs and even magnitudes`() {
        val even = RotatePlanner.scaleFactors(1920, 1080, TransformState())
        assertEquals(1f, even.scaleX, 0f)
        assertEquals(1f, even.scaleY, 0f)

        val flipH = RotatePlanner.scaleFactors(1920, 1080, TransformState(flipHorizontal = true))
        assertEquals(-1f, flipH.scaleX, 0f)
        assertEquals(1f, flipH.scaleY, 0f)

        val odd = RotatePlanner.scaleFactors(1919, 1079, TransformState(quarterTurns = 1))
        assertEquals(1918f / 1919f, odd.scaleX, 0.0001f)
        assertEquals(1078f / 1079f, odd.scaleY, 0.0001f)

        val flipBothOdd = RotatePlanner.scaleFactors(
            1919, 1079, TransformState(flipHorizontal = true, flipVertical = true)
        )
        assertEquals(-(1918f / 1919f), flipBothOdd.scaleX, 0.0001f)
        assertEquals(-(1078f / 1079f), flipBothOdd.scaleY, 0.0001f)
    }

    @Test
    fun `sart rotation converts clockwise quarters to counterclockwise degrees`() {
        assertEquals(0f, RotatePlanner.sartRotationDegrees(TransformState(0)), 0f)
        assertEquals(270f, RotatePlanner.sartRotationDegrees(TransformState(1)), 0f)
        assertEquals(180f, RotatePlanner.sartRotationDegrees(TransformState(2)), 0f)
        assertEquals(90f, RotatePlanner.sartRotationDegrees(TransformState(3)), 0f)
        // -1 quarter normalizes to 3 (270 CW), i.e. 90 CCW for SART
        assertEquals(90f, RotatePlanner.sartRotationDegrees(TransformState(-1)), 0f)
    }

    @Test
    fun `describe renders readout states`() {
        assertEquals("Original orientation", RotatePlanner.describe(TransformState()))
        assertEquals("90° CW", RotatePlanner.describe(TransformState(quarterTurns = 1)))
        assertEquals("270° CW", RotatePlanner.describe(TransformState(quarterTurns = -1)))
        assertEquals("Flip H", RotatePlanner.describe(TransformState(flipHorizontal = true)))
        assertEquals(
            "180° CW · Flip H · Flip V",
            RotatePlanner.describe(
                TransformState(quarterTurns = 2, flipHorizontal = true, flipVertical = true)
            )
        )
    }

    @Test
    fun `output naming is deterministic`() {
        assertEquals("holiday_rotated.mp4", RotatePlanner.outputFileName("holiday"))
    }

    @Test
    fun `size usability requires positive dims`() {
        assertTrue(RotatePlanner.isUsableSize(2, 2))
        assertTrue(!RotatePlanner.isUsableSize(0, 1080))
        assertTrue(!RotatePlanner.isUsableSize(1920, -1))
    }
}
