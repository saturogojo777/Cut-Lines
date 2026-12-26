package com.cutline.core.split

/**
 * Pure-Kotlin split planning for the Cutline Splitter (Fast stream-copy path).
 * No Android dependencies — fully unit-testable on the JVM.
 *
 * Rules (see specs/splitter.md):
 * - Marks clamp to the shortest A/V track (Media3 #921 lesson).
 * - Clips shorter than [MIN_CLIP_MS] are rejected (never silently dropped).
 * - At most [MAX_CLIPS] clips per export.
 * - Keyframe snapping: a Fast cut starts at the previous sync sample.
 */
object SplitPlanner {

    const val MIN_CLIP_MS = 500L
    const val MAX_CLIPS = 10
    const val MAX_MARKS = MAX_CLIPS - 1

    data class ClipRange(val index: Int, val startMs: Long, val endMs: Long) {
        val durationMs: Long get() = endMs - startMs
    }

    sealed interface PlanResult {
        data class Ok(val clips: List<ClipRange>, val totalMs: Long) : PlanResult
        data class TooShort(val clipIndex: Int, val durationMs: Long) : PlanResult
        data class Empty(val reason: String) : PlanResult
    }

    /** min(video, audio) — the export bound for every mark and clip end. */
    fun shortestTrackMs(videoMs: Long, audioMs: Long?): Long {
        val video = videoMs.coerceAtLeast(0L)
        return if (audioMs == null) video else minOf(video, audioMs.coerceAtLeast(0L))
    }

    /** Sorted, deduplicated marks strictly inside (0, boundsMs). */
    fun clampMarks(marks: Collection<Long>, boundsMs: Long): List<Long> {
        val bounds = boundsMs.coerceAtLeast(0L)
        return marks
            .map { it.coerceIn(0L, bounds) }
            .filter { it > 0L && it < bounds }
            .distinct()
            .sorted()
    }

    /** Builds the clip list or explains why the plan is invalid. */
    fun plan(
        durationMs: Long,
        marks: Collection<Long>,
        minClipMs: Long = MIN_CLIP_MS
    ): PlanResult {
        if (durationMs <= 0L) {
            return PlanResult.Empty("Video duration is not available yet")
        }
        if (durationMs < minClipMs) {
            return PlanResult.Empty("Video is shorter than the minimum clip length")
        }
        val clean = clampMarks(marks, durationMs)
        if (clean.size > MAX_MARKS) {
            return PlanResult.Empty("Too many marks — maximum is $MAX_CLIPS clips")
        }
        val bounds = listOf(0L) + clean + listOf(durationMs)
        val clips = bounds.zipWithNext { start, end -> ClipRange(0, start, end) }
            .mapIndexed { i, clip -> clip.copy(index = i) }
        for (clip in clips) {
            if (clip.durationMs < minClipMs) {
                return PlanResult.TooShort(clip.index, clip.durationMs)
            }
        }
        return PlanResult.Ok(clips, durationMs)
    }

    /**
     * Marks at every [intervalMs] that still leave a valid final clip
     * (used by the 15s/30s/60s/90s duration presets).
     */
    fun intervalMarks(
        durationMs: Long,
        intervalMs: Long,
        minClipMs: Long = MIN_CLIP_MS,
        maxMarks: Int = MAX_MARKS
    ): List<Long> {
        if (intervalMs <= 0L || durationMs <= 0L) return emptyList()
        return generateSequence(intervalMs) { it + intervalMs }
            .takeWhile { it <= durationMs - minClipMs }
            .take(maxMarks)
            .toList()
    }

    /** Marks splitting the video into [parts] equal clips (empty if any part would be tiny). */
    fun equalPartsMarks(
        durationMs: Long,
        parts: Int,
        minClipMs: Long = MIN_CLIP_MS
    ): List<Long> {
        if (parts < 2 || durationMs <= 0L) return emptyList()
        if (durationMs / parts < minClipMs) return emptyList()
        return (1 until parts)
            .map { durationMs * it / parts }
            .distinct()
            .filter { it in 1L until durationMs }
            .take(MAX_MARKS)
    }

    /**
     * Fast path truth: a stream-copy cut starts at the sync sample at-or-before the mark.
     * Returns true when the snap moves the start enough to warn the user about (#F59E0B).
     */
    fun needsKeyframeWarning(markMs: Long, snappedMs: Long, toleranceMs: Long = 40L): Boolean =
        (markMs - snappedMs) > toleranceMs

    /** Largest keyframe at-or-before [markMs] (null when no keyframe precedes it). */
    fun snapToKeyframe(markMs: Long, keyframes: Collection<Long>): Long? =
        keyframes.filter { it <= markMs }.maxOrNull()

    /** Safe filesystem base name for `Movies/Cutline/<base>/…`. */
    fun sanitizeBaseName(name: String): String {
        val withoutExtension = name.substringBeforeLast('.', name)
        val cleaned = withoutExtension
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('_')
        // Defence in depth against numeric Photo Picker ids (1001251403):
        // an all-digit stem must never become a folder name (see
        // VideoNamePolicy for the pick-time resolver).
        val stem = cleaned.substringBeforeLast('.', cleaned)
        if (stem.isNotEmpty() && stem.all { it.isDigit() }) return "video"
        return cleaned.ifBlank { "video" }.take(64)
    }

    /**
     * Deterministic part name. With a known [total] the format is
     * `Beach_part_3of7.mp4` — unambiguous when parts from different splits
     * share a folder. Without a total (legacy calls) it stays `Beach_03.mp4`.
     */
    fun clipFileName(
        baseName: String,
        index: Int,
        extension: String = "mp4",
        total: Int = 0
    ): String {
        val base = sanitizeBaseName(baseName)
        return if (total > 1) {
            val number = (index + 1).coerceIn(1, total)
            "${base}_part_${number}of$total.$extension"
        } else {
            val number = (index + 1).coerceAtLeast(1).toString().padStart(2, '0')
            "${base}_$number.$extension"
        }
    }

    // ------------------------------------------------------------ By Size (MB)

    /** One elementary sample as enumerated by MediaExtractor (no decode needed). */
    data class SampleInfo(val timeUs: Long, val sizeBytes: Int, val isSync: Boolean)

    /**
     * A byte-budget part covering samples in [startUs, endUs).
     * [oversizedGop] is true when a single GOP alone exceeded the budget,
     * so the part is unavoidably larger than the target — the UI warns.
     */
    data class SizePart(
        val index: Int,
        val startUs: Long,
        val endUs: Long,
        val bytes: Long,
        val oversizedGop: Boolean
    ) {
        val startMs: Long get() = startUs / 1000L
        val endMs: Long get() = endUs / 1000L
        val durationMs: Long get() = endMs - startMs
    }

    enum class SizePreset(val mb: Int, val label: String) {
        MB_16(16, "16 MB"),
        MB_25(25, "25 MB"),
        MB_50(50, "50 MB"),
        CUSTOM(0, "Custom MB")
    }

    /** Decimal MB (1 MB = 1,000,000 bytes) — conservative vs WhatsApp's 16 MB limit. */
    fun budgetBytes(mb: Int): Long = mb.coerceAtLeast(1).toLong() * 1_000_000L

    /**
     * Partitions [samples] into byte-budget parts that only cut at sync
     * samples (keyframes): whole GOPs are packed while they fit the
     * budget, so a part never ends mid-GOP and — apart from the
     * oversized-GOP case and the min-clip merge below — never exceeds
     * [budgetBytes] in sample bytes. Parts shorter than [minClipMs]
     * merge forward (a tiny tail merges backward) so no clip is tiny.
     * Returns empty when there is nothing safe to cut.
     */
    fun planBySize(
        samples: List<SampleInfo>,
        budgetBytes: Long,
        durationUs: Long,
        minClipMs: Long = MIN_CLIP_MS
    ): List<SizePart> {
        if (samples.isEmpty() || budgetBytes <= 0L || durationUs <= 0L) return emptyList()
        val inRange = samples.filter { it.timeUs in 0 until durationUs }
        if (inRange.isEmpty()) return emptyList()

        // GOPs: maximal runs starting at a sync sample (sample 0 always starts one).
        data class Gop(val startUs: Long, val endUs: Long, val bytes: Long)
        val gops = mutableListOf<Gop>()
        var gopStart = 0
        var gopBytes = 0L
        for (i in inRange.indices) {
            val s = inRange[i]
            if (i > 0 && s.isSync) {
                gops += Gop(inRange[gopStart].timeUs, s.timeUs, gopBytes)
                gopStart = i
                gopBytes = 0L
            }
            gopBytes += s.sizeBytes.coerceAtLeast(0)
        }
        gops += Gop(inRange[gopStart].timeUs, durationUs, gopBytes)
        if (gops.isEmpty()) return emptyList()

        // Greedy pack whole GOPs under the budget.
        class Raw(var startUs: Long, var endUs: Long, var bytes: Long, var oversized: Boolean)
        val raw = mutableListOf<Raw>()
        var cur: Raw? = null
        for (gop in gops) {
            val c = cur
            if (c == null) {
                cur = Raw(gop.startUs, gop.endUs, gop.bytes, gop.bytes > budgetBytes)
            } else if (c.bytes + gop.bytes <= budgetBytes) {
                c.endUs = gop.endUs
                c.bytes += gop.bytes
            } else {
                raw += c
                cur = Raw(gop.startUs, gop.endUs, gop.bytes, gop.bytes > budgetBytes)
            }
        }
        cur?.let { raw += it }
        if (raw.isEmpty()) return emptyList()

        // Min-clip merge: a tiny part absorbs the next one; a tiny tail folds back.
        val minUs = minClipMs * 1000L
        val merged = mutableListOf<Raw>()
        for (part in raw) {
            val last = merged.lastOrNull()
            if (last != null && (last.endUs - last.startUs) < minUs) {
                last.endUs = part.endUs
                last.bytes += part.bytes
                last.oversized = last.oversized || part.oversized
            } else {
                merged += part
            }
        }
        if (merged.size > 1) {
            val tail = merged.last()
            if (tail.endUs - tail.startUs < minUs) {
                val prev = merged[merged.lastIndex - 1]
                prev.endUs = tail.endUs
                prev.bytes += tail.bytes
                prev.oversized = prev.oversized || tail.oversized
                merged.removeAt(merged.lastIndex)
            }
        }
        return merged.mapIndexed { i, p -> SizePart(i, p.startUs, p.endUs, p.bytes, p.oversized) }
    }
}
