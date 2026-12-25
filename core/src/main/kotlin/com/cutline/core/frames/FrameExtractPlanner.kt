package com.cutline.core.frames

import com.cutline.core.split.SplitPlanner

/**
 * Pure planning logic for Video to Images (Phase 8): which timestamps to
 * grab, how many frames that yields, and how output files are named.
 * No Android types — JVM-tested.
 *
 * Semantics pinned in `research/frames-oss-audit.md`:
 * - Single: the scrub position, clamped inside the video.
 * - Every N Sec: 0, N, 2N, … while `< duration`.
 * - Equal Count: centered timestamps `(2i+1)·duration / (2·count)` —
 *   midpoint for count=1, and never the very first/last instant (black or
 *   missing-end frames are common there).
 * All modes cap at [MAX_FRAMES]; truncation is reported, never silent.
 */
object FrameExtractPlanner {

    const val MAX_FRAMES = 100
    const val MIN_INTERVAL_SEC = 1
    const val MAX_INTERVAL_SEC = 3600

    enum class Mode(val label: String) {
        SINGLE("Single"),
        EVERY_N_SEC("Every N Sec"),
        EQUAL_COUNT("Equal Count")
    }

    /** Still-image output format (shared by worker + UI). */
    enum class StillFormat(
        val label: String,
        val extension: String,
        val mimeType: String
    ) {
        JPEG("JPEG", "jpg", "image/jpeg"),
        PNG("PNG", "png", "image/png")
    }

    data class Plan(
        val timestampsMs: List<Long>,
        val capped: Boolean
    ) {
        val frameCount: Int get() = timestampsMs.size
    }

    sealed interface Validation {
        data object Ok : Validation
        data class Invalid(val reason: String) : Validation
    }

    /** Coerces an Equal Count request into the supported 1..[MAX_FRAMES]. */
    fun coerceCount(count: Int): Int = count.coerceIn(1, MAX_FRAMES)

    /** Coerces an Every-N-Sec interval into the supported seconds band. */
    fun coerceIntervalSec(intervalSec: Int): Int =
        intervalSec.coerceIn(MIN_INTERVAL_SEC, MAX_INTERVAL_SEC)

    /** Clamps a timestamp into `[0, durationMs - 1]` (0 for empty videos). */
    fun clampMs(timestampMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return timestampMs.coerceIn(0L, durationMs - 1L)
    }

    /**
     * Computes the grab list for [mode]. [singleMs] is the scrub position,
     * [intervalSec] the Every-N-Sec step, [count] the Equal Count total.
     * Empty duration → empty plan.
     */
    fun plan(
        mode: Mode,
        durationMs: Long,
        singleMs: Long = 0L,
        intervalSec: Int = 5,
        count: Int = 10
    ): Plan {
        if (durationMs <= 0L) return Plan(emptyList(), capped = false)
        return when (mode) {
            Mode.SINGLE -> Plan(
                listOf(clampMs(singleMs, durationMs)),
                capped = false
            )
            Mode.EVERY_N_SEC -> {
                val stepMs = coerceIntervalSec(intervalSec).toLong() * 1000L
                val all = generateSequence(0L) { it + stepMs }
                    .takeWhile { it < durationMs }
                    .map { clampMs(it, durationMs) }
                    .toList()
                Plan(
                    timestampsMs = all.take(MAX_FRAMES),
                    capped = all.size > MAX_FRAMES
                )
            }
            Mode.EQUAL_COUNT -> {
                val n = coerceCount(count)
                val stamps = (0 until n).map { i ->
                    clampMs((2L * i + 1L) * durationMs / (2L * n), durationMs)
                }
                Plan(stamps, capped = false)
            }
        }
    }

    fun validate(durationMs: Long, plan: Plan): Validation = when {
        durationMs <= 0L ->
            Validation.Invalid("That video has no readable duration")
        plan.timestampsMs.isEmpty() ->
            Validation.Invalid("No frames to extract")
        else -> Validation.Ok
    }

    /**
     * `<base>_frame_001.jpg` — base sanitized first, 1-based index
     * zero-padded to 3 (the 100-frame cap always fits).
     */
    fun frameFileName(
        displayName: String,
        index1Based: Int,
        format: StillFormat
    ): String {
        val base = SplitPlanner.sanitizeBaseName(displayName)
        val number = index1Based.coerceAtLeast(1).toString().padStart(3, '0')
        return "${base}_frame_${number}.${format.extension}"
    }
}
