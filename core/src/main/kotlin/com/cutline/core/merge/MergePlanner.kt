package com.cutline.core.merge

import com.cutline.core.rotate.RotatePlanner
import com.cutline.core.split.SplitPlanner

/**
 * Pure-Kotlin Merger planning (Phase 6) — no Android dependencies,
 * fully unit-testable on the JVM.
 *
 * The worker probes each clip into a [ClipSpec] (effective duration =
 * shortest A/V track, coded dims + rotation, audio presence); everything
 * about ordering, totals, naming, and the output canvas is decided here
 * so the screen, worker, and tests share one honest model.
 */
object MergePlanner {

    const val MAX_CLIPS = 10
    const val MIN_CLIPS = 2

    /** One probed clip. [durationMs] is the effective (shortest-track) length. */
    data class ClipSpec(
        val baseName: String,
        val durationMs: Long,
        val codedWidth: Int,
        val codedHeight: Int,
        val rotationDegrees: Int,
        val hasAudio: Boolean
    )

    sealed interface Validation {
        data object Ok : Validation
        data class Invalid(val reason: String) : Validation
    }

    enum class ResolutionPreset(val label: String, val boxWidth: Int, val boxHeight: Int) {
        MATCH_FIRST("Match First", 0, 0),
        P1080("1080p", 1920, 1080),
        P720("720p", 1280, 720)
    }

    fun validate(clips: List<ClipSpec>): Validation {
        if (clips.size < MIN_CLIPS) {
            return Validation.Invalid("Add at least $MIN_CLIPS videos to merge")
        }
        if (clips.size > MAX_CLIPS) {
            return Validation.Invalid("At most $MAX_CLIPS clips can be merged at once")
        }
        clips.forEachIndexed { index, clip ->
            if (clip.durationMs <= 0L) {
                return Validation.Invalid("Clip ${index + 1} couldn't be read — remove it and try again")
            }
        }
        return Validation.Ok
    }

    /** Pure list move; no-op (same list) at the boundaries. */
    fun moveUp(clips: List<ClipSpec>, index: Int): List<ClipSpec> {
        if (index !in 1 until clips.size) return clips
        val next = clips.toMutableList()
        val item = next.removeAt(index)
        next.add(index - 1, item)
        return next
    }

    fun moveDown(clips: List<ClipSpec>, index: Int): List<ClipSpec> {
        if (index !in 0 until clips.lastIndex) return clips
        val next = clips.toMutableList()
        val item = next.removeAt(index)
        next.add(index + 1, item)
        return next
    }

    fun removeAt(clips: List<ClipSpec>, index: Int): List<ClipSpec> {
        if (index !in clips.indices) return clips
        val next = clips.toMutableList()
        next.removeAt(index)
        return next
    }

    fun totalDurationMs(clips: List<ClipSpec>): Long = clips.sumOf { it.durationMs }

    /** Folder/export base: `<first>_merged` (sanitized like every other tool). */
    fun mergedBaseName(firstBaseName: String): String =
        "${SplitPlanner.sanitizeBaseName(firstBaseName)}_merged"

    fun outputFileName(firstBaseName: String): String = "${mergedBaseName(firstBaseName)}.mp4"

    fun anyAudio(clips: List<ClipSpec>): Boolean = clips.any { it.hasAudio }

    /**
     * Clips whose display orientation (portrait/landscape) differs from the
     * first clip's. The output canvas is pinned to the first clip, so these
     * segments are letterboxed (pillarboxed) — counted so the UI can warn
     * instead of surprising the user after export. Square clips are neutral.
     */
    fun mismatchedOrientationCount(clips: List<ClipSpec>): Int {
        val first = clips.firstOrNull() ?: return 0
        val firstClass = orientationClass(displaySize(first))
        if (firstClass == 0) return 0
        return clips.drop(1).count { clip ->
            val cls = orientationClass(displaySize(clip))
            cls != 0 && cls != firstClass
        }
    }

    private fun orientationClass(size: RotatePlanner.Size): Int = when {
        size.height > size.width -> 1 // portrait
        size.width > size.height -> -1 // landscape
        else -> 0 // square
    }

    /** Clips that will play silent inside an otherwise audible merge. */
    fun silentSegmentCount(clips: List<ClipSpec>): Int =
        if (anyAudio(clips)) clips.count { !it.hasAudio } else 0

    /** Display dims of one clip (rotation applied); coded fallback when unusable. */
    fun displaySize(clip: ClipSpec): RotatePlanner.Size =
        if (RotatePlanner.isUsableSize(clip.codedWidth, clip.codedHeight)) {
            RotatePlanner.displaySize(clip.codedWidth, clip.codedHeight, clip.rotationDegrees)
        } else {
            RotatePlanner.Size(1280, 720)
        }

    /**
     * Output canvas for the merge. MATCH_FIRST uses the first clip's
     * display size. Boxed presets fit the first clip inside the box
     * preserving aspect and never upscale. Always even, minimum 2 —
     * encoders require even dimensions.
     */
    fun resolveOutputSize(clips: List<ClipSpec>, preset: ResolutionPreset): RotatePlanner.Size {
        val first = clips.firstOrNull() ?: return RotatePlanner.Size(1280, 720)
        val display = displaySize(first)
        if (preset == ResolutionPreset.MATCH_FIRST) {
            return RotatePlanner.Size(
                RotatePlanner.evenFloor(display.width),
                RotatePlanner.evenFloor(display.height)
            )
        }
        val scale = minOf(
            1.0,
            preset.boxWidth.toDouble() / display.width.coerceAtLeast(1),
            preset.boxHeight.toDouble() / display.height.coerceAtLeast(1)
        )
        return RotatePlanner.Size(
            RotatePlanner.evenFloor((display.width * scale).toInt()),
            RotatePlanner.evenFloor((display.height * scale).toInt())
        )
    }
}
