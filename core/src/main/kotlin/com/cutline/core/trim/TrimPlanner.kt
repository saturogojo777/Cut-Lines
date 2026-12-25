package com.cutline.core.trim

import com.cutline.core.split.SplitPlanner
import kotlin.math.floor
import kotlin.math.round

/**
 * Pure-Kotlin trim planning for the Cutline Trimmer (Phase 2) — no Android
 * dependencies, fully unit-testable on the JVM.
 *
 * Rules mirror `SplitPlanner` (Phase 1): clips shorter than [MIN_CLIP_MS] are
 * rejected (never silently dropped), marks/ranges clamp to the shortest A/V
 * track bound supplied by the caller, and timecodes use `MM:SS.mmm`.
 */
object TrimPlanner {

    /** Same floor as Splitter clips — one minimum-clip rule across tools. */
    const val MIN_CLIP_MS: Long = SplitPlanner.MIN_CLIP_MS

    /** Fallback frame rate when the source doesn't report one (VFR-safe). */
    const val DEFAULT_FPS: Double = 30.0

    data class TrimRange(val startMs: Long, val endMs: Long) {
        val durationMs: Long get() = endMs - startMs
    }

    sealed interface TrimResult {
        data class Ok(val range: TrimRange) : TrimResult
        data class Invalid(val reason: String) : TrimResult
        data class TooShort(val durationMs: Long) : TrimResult
    }

    sealed interface ParseResult {
        data class Ok(val ms: Long) : ParseResult
        data class Error(val reason: String) : ParseResult
    }

    /**
     * Validates a trim range against [durationMs] (the shortest-track bound).
     * Out-of-range ends clamp into bounds; inverted or sub-minimum ranges are
     * reported, never silently repaired.
     */
    fun planTrim(
        durationMs: Long,
        startMs: Long,
        endMs: Long,
        minClipMs: Long = MIN_CLIP_MS
    ): TrimResult {
        if (durationMs <= 0L) {
            return TrimResult.Invalid("Video duration is not available yet")
        }
        if (durationMs < minClipMs) {
            return TrimResult.TooShort(durationMs)
        }
        val start = startMs.coerceIn(0L, durationMs)
        val end = endMs.coerceIn(0L, durationMs)
        if (end <= start) {
            return TrimResult.Invalid("End must be after Start")
        }
        if (end - start < minClipMs) {
            return TrimResult.TooShort(end - start)
        }
        return TrimResult.Ok(TrimRange(start, end))
    }

    /** Drag clamp for the start handle: keeps the minimum gap to [endMs]. */
    fun moveStart(
        endMs: Long,
        newStartMs: Long,
        minClipMs: Long = MIN_CLIP_MS
    ): Long {
        val latestStart = (endMs - minClipMs).coerceAtLeast(0L)
        return newStartMs.coerceIn(0L, latestStart)
    }

    /** Drag clamp for the end handle: keeps the minimum gap from [startMs]. */
    fun moveEnd(
        startMs: Long,
        durationMs: Long,
        newEndMs: Long,
        minClipMs: Long = MIN_CLIP_MS
    ): Long {
        val earliestEnd = (startMs + minClipMs).coerceAtMost(durationMs)
        return newEndMs.coerceIn(earliestEnd, durationMs.coerceAtLeast(earliestEnd))
    }

    // ------------------------------------------------------------- timecode

    /** Formats milliseconds as `MM:SS.mmm` (minutes may exceed 59). */
    fun formatTimecode(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val millis = safe % 1_000L
        return "${minutes.toString().padStart(2, '0')}:" +
            "${seconds.toString().padStart(2, '0')}." +
            millis.toString().padStart(3, '0')
    }

    /**
     * Parses typed timecodes: `MM:SS.mmm`, `HH:MM:SS.mmm`, `MM:SS`, or bare
     * seconds (`90.5`). The fractional part accepts 1–3 digits (` .5` = 500 ms)
     * with `.` or `,` as the separator. Invalid input is an [ParseResult.Error]
     * with a human-readable reason — callers must not apply it.
     */
    fun parseTimecode(text: String): ParseResult {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return ParseResult.Error("Empty time")
        if (cleaned.startsWith("-")) return ParseResult.Error("Time cannot be negative")

        val parts = cleaned.split(":")
        if (parts.size > 3) return ParseResult.Error("Use MM:SS.mmm")

        // Split the fractional milliseconds off the last part.
        val lastRaw = parts.last()
        val separators = listOf('.', ',').filter { lastRaw.contains(it) }
        if (separators.size > 1) return ParseResult.Error("Use MM:SS.mmm")
        var millis = 0L
        var lastPart = lastRaw
        if (separators.size == 1) {
            val sep = separators.single()
            val pieces = lastRaw.split(sep)
            if (pieces.size != 2 || pieces[0].isEmpty()) {
                return ParseResult.Error("Use MM:SS.mmm")
            }
            val frac = pieces[1]
            if (frac.isEmpty() || frac.length > 3 || !frac.all { it.isDigit() }) {
                return ParseResult.Error("Milliseconds must be 1–3 digits")
            }
            millis = frac.padEnd(3, '0').toLong()
            lastPart = pieces[0]
        }

        val numbers = mutableListOf<Long>()
        for (part in parts.dropLast(1) + lastPart) {
            if (part.isEmpty() || !part.all { it.isDigit() }) {
                return ParseResult.Error("Use MM:SS.mmm")
            }
            numbers += part.toLongOrNull() ?: return ParseResult.Error("Time is too large")
        }

        val totalSeconds: Long = when (numbers.size) {
            1 -> numbers[0]
            2 -> {
                if (numbers[1] > 59L) return ParseResult.Error("Seconds must be under 60")
                numbers[0] * 60L + numbers[1]
            }
            else -> {
                if (numbers[1] > 59L) return ParseResult.Error("Minutes must be under 60")
                if (numbers[2] > 59L) return ParseResult.Error("Seconds must be under 60")
                numbers[0] * 3_600L + numbers[1] * 60L + numbers[2]
            }
        }
        return ParseResult.Ok(totalSeconds * 1_000L + millis)
    }

    // ------------------------------------------------------------ frame math

    /** Defensive fps parse (device-reported strings vary); 30 fps fallback. */
    fun parseFps(raw: String?): Double {
        val value = raw?.toDoubleOrNull() ?: return DEFAULT_FPS
        return if (value.isFinite() && value in 1.0..240.0) value else DEFAULT_FPS
    }

    private fun safeFps(fps: Double): Double =
        if (fps.isFinite() && fps > 0.0) fps else DEFAULT_FPS

    /** Milliseconds per frame at [fps] (rounded, minimum 1 ms). */
    fun frameDurationMs(fps: Double): Long =
        round(1_000.0 / safeFps(fps)).toLong().coerceAtLeast(1L)

    /** One frame forward from [posMs], clamped to [durationMs]. */
    fun stepForward(posMs: Long, fps: Double, durationMs: Long): Long {
        val cap = durationMs.coerceAtLeast(0L)
        return (posMs.coerceAtLeast(0L) + frameDurationMs(fps)).coerceIn(0L, cap)
    }

    /** One frame back from [posMs], clamped at zero. */
    fun stepBackward(posMs: Long, fps: Double): Long =
        (posMs.coerceAtLeast(0L) - frameDurationMs(fps)).coerceAtLeast(0L)

    /** Index of the frame containing [posMs] at [fps]. */
    fun frameIndexAt(posMs: Long, fps: Double): Long =
        floor(posMs.coerceAtLeast(0L) * safeFps(fps) / 1_000.0).toLong()

    /** Presentation time (ms) of frame [index] at [fps]. */
    fun timeForFrame(index: Long, fps: Double): Long =
        round(index.coerceAtLeast(0L) * 1_000.0 / safeFps(fps)).toLong()
}
