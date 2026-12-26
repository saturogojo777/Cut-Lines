package com.cutline.core.split

/**
 * Pure sizing policy for the Fast stream-copy sample buffer
 * (SplitExportWorker). Kept Android-free so the growth/boundary rules
 * are JVM-testable.
 *
 * Why this exists (Oppo A96 on-device failure): the copy loop reused one
 * fixed 2 MB [java.nio.ByteBuffer] without ever resetting its position,
 * so every sample shrank the space left for the next one. A ≤5 MB part
 * exhausted the buffer inside clip 1 and the export died with the
 * generic "Read failed while copying clip 1". The worker now starts at
 * [initialCapacity], clears before every read, pre-grows to the exact
 * current sample size when the platform reports it, and — if a read
 * still reports the buffer as too small — grows and retries the same
 * sample up to [MAX_CAPACITY_BYTES] instead of aborting.
 */
object SampleBufferSizing {

    const val MIN_CAPACITY_BYTES = 1 * 1024 * 1024
    const val MAX_CAPACITY_BYTES = 16 * 1024 * 1024

    /**
     * Starting capacity: at least 1 MB, at least the track-reported
     * max input size and the largest enumerated sample (By Size mode),
     * never above [MAX_CAPACITY_BYTES].
     */
    fun initialCapacity(largestSampleBytes: Int, trackMaxInputSize: Int): Int =
        maxOf(
            MIN_CAPACITY_BYTES,
            largestSampleBytes.coerceAtLeast(0),
            trackMaxInputSize.coerceAtLeast(0)
        ).coerceAtMost(MAX_CAPACITY_BYTES)

    /**
     * Capacity that can hold [requiredBytes]: double [currentCapacity]
     * (never below [MIN_CAPACITY_BYTES]) until it fits or the
     * [MAX_CAPACITY_BYTES] ceiling is reached. Never shrinks.
     */
    fun grownCapacity(currentCapacity: Int, requiredBytes: Int): Int {
        var capacity = maxOf(currentCapacity.coerceAtLeast(0), MIN_CAPACITY_BYTES)
            .coerceAtMost(MAX_CAPACITY_BYTES)
        if (requiredBytes <= capacity) return capacity
        while (capacity < requiredBytes && capacity < MAX_CAPACITY_BYTES) {
            capacity = minOf(MAX_CAPACITY_BYTES, capacity * 2)
        }
        return capacity
    }

    /** True when a sample of [requiredBytes] cannot fit in [capacity]. */
    fun isTooSmall(capacity: Int, requiredBytes: Int): Boolean =
        requiredBytes > capacity
}
