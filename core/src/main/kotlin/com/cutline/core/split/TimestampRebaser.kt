package com.cutline.core.split

/**
 * Pure timestamp policy for Fast stream-copy (MediaExtractor → MediaMuxer).
 *
 * Two defects this prevents on real devices:
 * 1. Continuation clips were written with **absolute** source timestamps
 *    (clip 2 starting at pts 30 s), which some muxers/players handle badly.
 *    Every clip now rebases to its own start so the first sample sits at 0.
 * 2. Per-track timestamps can repeat or step backwards (AAC priming,
 *    edit-list offsets). `MediaMuxer.writeSampleData` requires strictly
 *    increasing timestamps per track, so backward samples are clamped to
 *    `last + 1` µs instead of throwing.
 *
 * Android-free so the rules are JVM-unit-testable.
 */
class TimestampRebaser(startUs: Long) {

    private var clipStartUs: Long = startUs
    private val lastByTrack = HashMap<Int, Long>()

    /** Start mapping a new clip whose first sample is at [startUs]. */
    fun reset(startUs: Long) {
        clipStartUs = startUs
        lastByTrack.clear()
    }

    /**
     * Maps a source sample timestamp to its muxer timestamp inside the
     * current clip: rebased to the clip start, clamped at 0, and forced
     * strictly increasing per track.
     */
    fun map(trackIndex: Int, sampleTimeUs: Long): Long {
        var rebased = sampleTimeUs - clipStartUs
        if (rebased < 0L) rebased = 0L
        val last = lastByTrack[trackIndex]
        if (last != null && rebased <= last) {
            rebased = last + 1L
        }
        lastByTrack[trackIndex] = rebased
        return rebased
    }
}
