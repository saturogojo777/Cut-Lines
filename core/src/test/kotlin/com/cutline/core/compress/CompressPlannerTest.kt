package com.cutline.core.compress

import com.cutline.core.compress.CompressPlanner.Mode
import com.cutline.core.compress.CompressPlanner.QualityPreset
import com.cutline.core.compress.CompressPlanner.ResolutionCap
import com.cutline.core.compress.CompressPlanner.SourceFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CompressPlannerTest {

    // Reference source: 60 s, 20 MB file, 1080p with audio.
    // Total bitrate = 2_666_666 bps; video share = 2_538_666 bps.
    private val reference = SourceFacts(
        durationMs = 60_000L,
        fileSizeBytes = 20_000_000L,
        displayWidth = 1920,
        displayHeight = 1080,
        hasAudio = true
    )

    @Test
    fun `source bitrate comes from container size over duration`() {
        assertEquals(2_666_666L, CompressPlanner.sourceBitrateBps(20_000_000L, 60_000L))
    }

    @Test
    fun `source bitrate is zero when unmeasurable`() {
        assertEquals(0L, CompressPlanner.sourceBitrateBps(0L, 60_000L))
        assertEquals(0L, CompressPlanner.sourceBitrateBps(20_000_000L, 0L))
        assertEquals(0L, CompressPlanner.sourceBitrateBps(-1L, 60_000L))
    }

    @Test
    fun `balanced preset scales video bitrate to sixty five percent`() {
        val plan = CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.ORIGINAL, reference)
        assertNotNull(plan)
        assertEquals(1_650_133, plan!!.videoBitrateBps)
        assertEquals(CompressPlanner.DEFAULT_AUDIO_BITRATE_BPS, plan.audioBitrateBps)
        assertEquals(1920, plan.outputWidth)
        assertEquals(1080, plan.outputHeight)
        assertFalse(plan.alreadySmaller)
        assertFalse(plan.resolutionCapped)
    }

    @Test
    fun `small and high presets scale by their fractions`() {
        val small = CompressPlanner.plan(Mode.QUALITY, QualityPreset.SMALL, 25.0, ResolutionCap.ORIGINAL, reference)!!
        assertEquals(1_015_466, small.videoBitrateBps)
        val high = CompressPlanner.plan(Mode.QUALITY, QualityPreset.HIGH, 25.0, ResolutionCap.ORIGINAL, reference)!!
        assertEquals(2_284_799, high.videoBitrateBps)
    }

    @Test
    fun `quality plan needs a measurable source bitrate`() {
        val unknown = reference.copy(fileSizeBytes = -1L)
        assertNull(CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.ORIGINAL, unknown))
        val problems = CompressPlanner.validate(Mode.QUALITY, unknown)
        assertTrue(problems.any { it.contains("file size") })
    }

    @Test
    fun `target size derives bitrate from the wanted bytes`() {
        val plan = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 16.0, ResolutionCap.ORIGINAL, reference)!!
        assertEquals(2_005_333, plan.videoBitrateBps)
        assertEquals(15_999_997L, plan.estimatedBytes)
        assertFalse(plan.alreadySmaller)
    }

    @Test
    fun `target larger than the source flags already smaller and caps at source bitrate`() {
        val plan = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 50.0, ResolutionCap.ORIGINAL, reference)!!
        assertTrue(plan.alreadySmaller)
        assertEquals(2_538_666, plan.videoBitrateBps)
    }

    @Test
    fun `target size still plans when the file size is unknown`() {
        val unknown = reference.copy(fileSizeBytes = -1L)
        val plan = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 16.0, ResolutionCap.ORIGINAL, unknown)!!
        assertEquals(2_005_333, plan.videoBitrateBps)
        assertFalse(plan.alreadySmaller)
        assertTrue(CompressPlanner.validate(Mode.TARGET_SIZE, unknown).isEmpty())
    }

    @Test
    fun `tiny target clamps at the bitrate floor not below`() {
        val long = reference.copy(durationMs = 600_000L, fileSizeBytes = 200_000_000L)
        val plan = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 1.0, ResolutionCap.ORIGINAL, long)!!
        assertEquals(CompressPlanner.MIN_VIDEO_BITRATE_BPS, plan.videoBitrateBps)
    }

    @Test
    fun `low bitrate source below the floor does not crash the clamp`() {
        val tiny = SourceFacts(60_000L, 1_000_000L, 640, 360, hasAudio = true)
        val plan = CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.ORIGINAL, tiny)!!
        assertEquals(CompressPlanner.MIN_VIDEO_BITRATE_BPS, plan.videoBitrateBps)
    }

    @Test
    fun `silent source plans no audio bitrate`() {
        val silent = reference.copy(hasAudio = false)
        val plan = CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.ORIGINAL, silent)!!
        assertEquals(0, plan.audioBitrateBps)
        // Total 2_666_666 is all video here; 65% of it:
        assertEquals(1_733_333, plan.videoBitrateBps)
    }

    @Test
    fun `zero duration plans nothing and validates with a reason`() {
        val broken = reference.copy(durationMs = 0L)
        assertNull(CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 16.0, ResolutionCap.ORIGINAL, broken))
        assertTrue(CompressPlanner.validate(Mode.TARGET_SIZE, broken).any { it.contains("duration") })
    }

    @Test
    fun `resolution cap fits inside the box preserving aspect`() {
        assertEquals(1920 to 1080, CompressPlanner.resolveOutputSize(3840, 2160, ResolutionCap.P1080))
        assertEquals(1280 to 720, CompressPlanner.resolveOutputSize(2560, 1440, ResolutionCap.P720))
        assertEquals(852 to 480, CompressPlanner.resolveOutputSize(1920, 1080, ResolutionCap.P480))
    }

    @Test
    fun `resolution cap never upscales smaller sources`() {
        assertEquals(1280 to 720, CompressPlanner.resolveOutputSize(1280, 720, ResolutionCap.P1080))
        assertEquals(640 to 360, CompressPlanner.resolveOutputSize(640, 360, ResolutionCap.P720))
    }

    @Test
    fun `odd dimensions floor to even and unusable display falls back`() {
        assertEquals(1278 to 718, CompressPlanner.resolveOutputSize(1279, 719, ResolutionCap.ORIGINAL))
        assertEquals(1280 to 720, CompressPlanner.resolveOutputSize(0, 0, ResolutionCap.ORIGINAL))
    }

    @Test
    fun `plan reports when the cap actually shrinks the frame`() {
        val capped = CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.P720, reference)!!
        assertTrue(capped.resolutionCapped)
        assertEquals(1280 to 720, capped.outputWidth to capped.outputHeight)
    }

    @Test
    fun `output file name appends the compressed suffix`() {
        assertEquals("my video_compressed.mp4", CompressPlanner.outputFileName("my video.mp4"))
        assertEquals("a_b_compressed.mp4", CompressPlanner.outputFileName("a/b.mp4"))
        assertEquals("video_compressed.mp4", CompressPlanner.outputFileName(".mp4"))
        assertEquals("clip_compressed.mp4", CompressPlanner.outputFileName("clip"))
    }

    @Test
    fun `smaller targets always request strictly smaller bitrates (on-device regression)`() {
        // Oppo A96 regression: two different targets produced identical
        // outputs because the requested bitrate never reached an encoder.
        // The planner half of that contract: the request itself must move
        // monotonically with the target.
        val big = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 16.0, ResolutionCap.ORIGINAL, reference)!!
        val mid = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 10.0, ResolutionCap.ORIGINAL, reference)!!
        val small = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 5.0, ResolutionCap.ORIGINAL, reference)!!
        assertTrue(big.videoBitrateBps > mid.videoBitrateBps)
        assertTrue(mid.videoBitrateBps > small.videoBitrateBps)
        assertEquals(9_999_997L, mid.estimatedBytes)
        assertEquals(5_000_002L, small.estimatedBytes)
    }

    @Test
    fun `quality presets request strictly ordered bitrates`() {
        val small = CompressPlanner.plan(Mode.QUALITY, QualityPreset.SMALL, 25.0, ResolutionCap.ORIGINAL, reference)!!
        val balanced = CompressPlanner.plan(Mode.QUALITY, QualityPreset.BALANCED, 25.0, ResolutionCap.ORIGINAL, reference)!!
        val high = CompressPlanner.plan(Mode.QUALITY, QualityPreset.HIGH, 25.0, ResolutionCap.ORIGINAL, reference)!!
        assertTrue(small.videoBitrateBps < balanced.videoBitrateBps)
        assertTrue(balanced.videoBitrateBps < high.videoBitrateBps)
    }

    @Test
    fun `requested bitrate never exceeds the source video bitrate`() {
        val huge = CompressPlanner.plan(Mode.TARGET_SIZE, QualityPreset.BALANCED, 500.0, ResolutionCap.ORIGINAL, reference)!!
        assertEquals(2_538_666, huge.videoBitrateBps)
        assertTrue(huge.alreadySmaller)
    }

    @Test
    fun `format bytes uses binary units with one decimal`() {
        assertEquals("0 B", CompressPlanner.formatBytes(0L))
        assertEquals("412 B", CompressPlanner.formatBytes(412L))
        assertEquals("1023 B", CompressPlanner.formatBytes(1023L))
        assertEquals("1 KB", CompressPlanner.formatBytes(1024L))
        assertEquals("1.5 KB", CompressPlanner.formatBytes(1536L))
        assertEquals("11.8 MB", CompressPlanner.formatBytes(12_400_000L))
        assertEquals("1 GB", CompressPlanner.formatBytes(1_073_741_824L))
    }
}
