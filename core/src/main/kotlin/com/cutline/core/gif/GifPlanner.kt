package com.cutline.core.gif

import kotlin.math.roundToInt

/**
 * Pure planning logic for the Video to GIF tool (Phase 10).
 *
 * No Android APIs here: the screen and worker both feed facts in and get a
 * plan out, so the frame count the UI shows and the timestamps the worker
 * extracts always agree. Frame timestamps are
 * `startMs + round(k * 1000 / fps)` for k = 0,1,… while `< endMs`, i.e.
 * the first grabbed frame is exactly at the chosen start.
 */
object GifPlanner {

    enum class Fps(val label: String, val value: Int) {
        FPS5("5", 5),
        FPS8("8", 8),
        FPS10("10", 10),
        FPS12("12", 12),
        FPS15("15", 15)
    }

    enum class WidthPreset(val label: String, val width: Int) {
        W320("320", 320),
        W480("480", 480),
        W640("640", 640)
    }

    /** [loopCount] null means "play once" (NETSCAPE2.0 extension omitted). */
    enum class Loop(val label: String, val loopCount: Int?) {
        INFINITE("Loop", 0),
        ONCE("Once", null)
    }

    /** Trim cap: GIFs balloon fast, so selections are limited to 20 s. */
    const val MAX_SPAN_MS = 20_000L

    data class Plan(
        val startMs: Long,
        val endMs: Long,
        val fps: Int,
        val width: Int,
        val height: Int,
        val frameTimesMs: List<Long>,
        val delayCs: Int,
        val loopCount: Int?
    )

    /** Frame timestamps for the range; empty when start >= end. */
    fun frameTimesMs(startMs: Long, endMs: Long, fps: Int): List<Long> {
        if (fps <= 0 || endMs <= startMs) return emptyList()
        val times = mutableListOf<Long>()
        var k = 0
        while (true) {
            val t = startMs + (k * 1000.0 / fps).roundToInt()
            if (t >= endMs) break
            times += t
            k++
        }
        return times
    }

    /** GIF delays are centiseconds: 5/8/10/12/15 fps → 20/12/10/8/7 cs. */
    fun delayCs(fps: Int): Int {
        // Locked preset table (spec): 5/8/10/12/15 fps -> 20/12/10/8/7 cs.
        // A table is required because round(100/8) ties at 12.5, where
        // roundToInt rounds up to 13 but the spec (and the web mirror's
        // half-even rounding) use 12.
        return when (fps) {
            5 -> 20
            8 -> 12
            10 -> 10
            12 -> 8
            15 -> 7
            else -> if (fps <= 0) 2 else maxOf(2, (100.0 / fps).roundToInt())
        }
    }

    /** Output size: preset width, never upscale, aspect preserved. */
    fun resolveSize(displayWidth: Int, displayHeight: Int, preset: WidthPreset): Pair<Int, Int> {
        var w = displayWidth
        var h = displayHeight
        if (w <= 0 || h <= 0) {
            w = 854
            h = 480
        }
        if (preset.width >= w) return w to h
        val outH = (h.toDouble() * preset.width / w).roundToInt().coerceAtLeast(1)
        return preset.width to outH
    }

    fun plan(
        startMs: Long,
        endMs: Long,
        fps: Fps,
        preset: WidthPreset,
        loop: Loop,
        displayWidth: Int,
        displayHeight: Int
    ): Plan? {
        val times = frameTimesMs(startMs, endMs, fps.value)
        if (times.isEmpty()) return null
        val (outW, outH) = resolveSize(displayWidth, displayHeight, preset)
        return Plan(
            startMs = startMs,
            endMs = endMs,
            fps = fps.value,
            width = outW,
            height = outH,
            frameTimesMs = times,
            delayCs = delayCs(fps.value),
            loopCount = loop.loopCount
        )
    }

    /** Human-readable validation problems; empty list means the range can run. */
    fun validate(startMs: Long, endMs: Long, durationMs: Long): List<String> {
        val problems = mutableListOf<String>()
        if (endMs <= startMs) {
            problems += "End must be after the start."
        } else if (endMs - startMs > MAX_SPAN_MS) {
            problems += "Selection is longer than 20 seconds — trim it down."
        }
        if (durationMs > 0L && endMs > durationMs) {
            problems += "End is past the video duration."
        }
        return problems
    }

    fun outputFileName(originalName: String): String {
        val base = originalName.substringBeforeLast('.').trim()
            .replace(Regex("[^A-Za-z0-9 _-]+"), "_").trim()
        val safe = base.ifBlank { "video" }
        return "$safe.gif"
    }
}
