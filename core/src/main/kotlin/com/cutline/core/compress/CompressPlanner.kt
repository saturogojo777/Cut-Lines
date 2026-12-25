package com.cutline.core.compress

import java.util.Locale
import kotlin.math.roundToInt

/**
 * Pure planning logic for the Compressor tool (Phase 9).
 *
 * No Android APIs here: the screen and [CompressExportWorker-equivalent]
 * code both feed facts in and get a plan out, so the estimate shown in the
 * UI and the bitrates handed to Media3's encoder factory always agree.
 *
 * QUALITY mode scales the source video bitrate by a preset fraction.
 * TARGET_SIZE mode derives the total bitrate from the wanted file size:
 * `totalBps = targetMB * 8_000_000 / durationSec` (decimal MB), then
 * subtracts the audio share. Both are clamped: a sane floor (200 kbps,
 * inside virtually every hardware encoder's supported range — see the
 * Phase 9 OSS audit) and never above the source video bitrate when known.
 */
object CompressPlanner {

    enum class Mode { QUALITY, TARGET_SIZE }

    enum class QualityPreset(val label: String, val bitrateFraction: Double) {
        SMALL("Small", 0.40),
        BALANCED("Balanced", 0.65),
        HIGH("High", 0.90)
    }

    enum class ResolutionCap(val label: String, val boxWidth: Int, val boxHeight: Int) {
        ORIGINAL("Original", Int.MAX_VALUE, Int.MAX_VALUE),
        P1080("1080p", 1920, 1080),
        P720("720p", 1280, 720),
        P480("480p", 854, 480)
    }

    /** Floor for the requested video bitrate (encoders clamp upward anyway). */
    const val MIN_VIDEO_BITRATE_BPS = 200_000

    /** Audio re-encode rate when the source has audio (matches Media3 default). */
    const val DEFAULT_AUDIO_BITRATE_BPS = 128_000

    /** Custom target-size band accepted by the UI stepper. */
    const val MIN_TARGET_MB = 1.0
    const val MAX_TARGET_MB = 1000.0

    /** Facts about the source file, gathered by the platform layer. */
    data class SourceFacts(
        val durationMs: Long,
        /** -1 when the size could not be read. */
        val fileSizeBytes: Long,
        val displayWidth: Int,
        val displayHeight: Int,
        val hasAudio: Boolean
    )

    data class Plan(
        val videoBitrateBps: Int,
        val audioBitrateBps: Int,
        val outputWidth: Int,
        val outputHeight: Int,
        val estimatedBytes: Long,
        /** Target-size mode only: the source already fits the target. */
        val alreadySmaller: Boolean,
        /** True when the resolution cap actually shrinks the frame. */
        val resolutionCapped: Boolean
    )

    /** Total-stream bitrate estimate from container size; 0 when unmeasurable. */
    fun sourceBitrateBps(fileSizeBytes: Long, durationMs: Long): Long {
        if (fileSizeBytes <= 0L || durationMs <= 0L) return 0L
        return fileSizeBytes * 8L * 1000L / durationMs
    }

    /** Fit display dims inside the cap box preserving aspect; never upscale. */
    fun resolveOutputSize(displayWidth: Int, displayHeight: Int, cap: ResolutionCap): Pair<Int, Int> {
        var w = displayWidth
        var h = displayHeight
        if (w <= 0 || h <= 0) {
            w = 1280
            h = 720
        }
        if (cap == ResolutionCap.ORIGINAL) {
            return evenFloor(w) to evenFloor(h)
        }
        if (w > cap.boxWidth || h > cap.boxHeight) {
            val scale = minOf(cap.boxWidth.toDouble() / w, cap.boxHeight.toDouble() / h)
            w = (w * scale).roundToInt()
            h = (h * scale).roundToInt()
        }
        return evenFloor(w) to evenFloor(h)
    }

    private fun evenFloor(value: Int): Int {
        val v = if (value % 2 != 0) value - 1 else value
        return if (v < 2) 2 else v
    }

    fun audioBitrateFor(hasAudio: Boolean): Int =
        if (hasAudio) DEFAULT_AUDIO_BITRATE_BPS else 0

    /**
     * Build the compression plan, or null when the chosen mode cannot be
     * computed (QUALITY needs a measurable source bitrate). Callers surface
     * [validate]'s reason instead of guessing.
     */
    fun plan(
        mode: Mode,
        quality: QualityPreset,
        targetMb: Double,
        cap: ResolutionCap,
        source: SourceFacts
    ): Plan? {
        if (source.durationMs <= 0L) return null
        val durationSec = source.durationMs / 1000.0
        val audioBps = audioBitrateFor(source.hasAudio)
        val totalSourceBps = sourceBitrateBps(source.fileSizeBytes, source.durationMs)
        val sourceVideoBps = if (totalSourceBps > 0L) {
            maxOf(0L, totalSourceBps - audioBps).toInt()
        } else {
            0
        }

        var alreadySmaller = false
        val videoBps: Int = when (mode) {
            Mode.QUALITY -> {
                if (sourceVideoBps <= 0) return null
                val requested = (sourceVideoBps * quality.bitrateFraction).roundToInt()
                requested.coerceIn(MIN_VIDEO_BITRATE_BPS, maxOf(MIN_VIDEO_BITRATE_BPS, sourceVideoBps))
            }
            Mode.TARGET_SIZE -> {
                val targetBytes = (targetMb * 1_000_000.0).toLong()
                if (source.fileSizeBytes in 1..targetBytes) alreadySmaller = true
                val totalBps = (targetMb * 8_000_000.0 / durationSec).roundToInt()
                val wanted = totalBps - audioBps
                if (sourceVideoBps > 0) {
                    wanted.coerceIn(MIN_VIDEO_BITRATE_BPS, maxOf(MIN_VIDEO_BITRATE_BPS, sourceVideoBps))
                } else {
                    maxOf(wanted, MIN_VIDEO_BITRATE_BPS)
                }
            }
        }

        val (outW, outH) = resolveOutputSize(source.displayWidth, source.displayHeight, cap)
        val resolutionCapped =
            outW < source.displayWidth || outH < source.displayHeight
        val estimatedBytes = ((videoBps + audioBps).toLong() * source.durationMs / 8000L)
        return Plan(
            videoBitrateBps = videoBps,
            audioBitrateBps = audioBps,
            outputWidth = outW,
            outputHeight = outH,
            estimatedBytes = estimatedBytes.coerceAtLeast(0L),
            alreadySmaller = alreadySmaller,
            resolutionCapped = resolutionCapped
        )
    }

    /** Human-readable validation problems; empty list means the plan can run. */
    fun validate(mode: Mode, source: SourceFacts): List<String> {
        val problems = mutableListOf<String>()
        if (source.durationMs <= 0L) {
            problems += "Could not read the video duration."
        }
        if (mode == Mode.QUALITY && sourceBitrateBps(source.fileSizeBytes, source.durationMs) <= 0L) {
            problems += "Could not read the file size, so quality presets have no source bitrate to scale."
        }
        return problems
    }

    fun outputFileName(originalName: String): String {
        val base = originalName.substringBeforeLast('.').trim()
            .replace(Regex("[^A-Za-z0-9 _-]+"), "_").trim()
        val safe = base.ifBlank { "video" }
        return "${safe}_compressed.mp4"
    }

    /** `412 B`, `1.5 KB`, `12.4 MB`, `1.25 GB` style sizes (US locale). */
    fun formatBytes(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIndex = -1
        while (value >= 1024.0 && unitIndex < units.lastIndex) {
            value /= 1024.0
            unitIndex++
        }
        val text = String.format(Locale.US, "%.1f", value).removeSuffix(".0")
        return "$text ${units[unitIndex]}"
    }
}
