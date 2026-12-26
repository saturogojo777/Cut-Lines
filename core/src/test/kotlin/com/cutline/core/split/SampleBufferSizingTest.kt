package com.cutline.core.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SampleBufferSizingTest {

    @Test
    fun `initial capacity floors at 1 MB`() {
        assertEquals(
            SampleBufferSizing.MIN_CAPACITY_BYTES,
            SampleBufferSizing.initialCapacity(largestSampleBytes = 0, trackMaxInputSize = 0)
        )
        assertEquals(
            SampleBufferSizing.MIN_CAPACITY_BYTES,
            SampleBufferSizing.initialCapacity(largestSampleBytes = -5, trackMaxInputSize = -1)
        )
    }

    @Test
    fun `initial capacity honours largest sample and track max input size`() {
        assertEquals(
            3 * 1024 * 1024,
            SampleBufferSizing.initialCapacity(
                largestSampleBytes = 3 * 1024 * 1024, trackMaxInputSize = 1024
            )
        )
        assertEquals(
            4 * 1024 * 1024,
            SampleBufferSizing.initialCapacity(
                largestSampleBytes = 1024, trackMaxInputSize = 4 * 1024 * 1024
            )
        )
    }

    @Test
    fun `initial capacity never exceeds the 16 MB ceiling`() {
        assertEquals(
            SampleBufferSizing.MAX_CAPACITY_BYTES,
            SampleBufferSizing.initialCapacity(
                largestSampleBytes = 64 * 1024 * 1024, trackMaxInputSize = 0
            )
        )
    }

    @Test
    fun `growth doubles until the sample fits`() {
        // The on-device case: a sample larger than the starting buffer.
        assertEquals(
            4 * 1024 * 1024,
            SampleBufferSizing.grownCapacity(
                currentCapacity = 2 * 1024 * 1024, requiredBytes = 3 * 1024 * 1024
            )
        )
        assertEquals(
            16 * 1024 * 1024,
            SampleBufferSizing.grownCapacity(
                currentCapacity = 2 * 1024 * 1024, requiredBytes = 9 * 1024 * 1024
            )
        )
    }

    @Test
    fun `growth never shrinks and caps at 16 MB`() {
        assertEquals(
            2 * 1024 * 1024,
            SampleBufferSizing.grownCapacity(
                currentCapacity = 2 * 1024 * 1024, requiredBytes = 1024
            )
        )
        assertEquals(
            SampleBufferSizing.MAX_CAPACITY_BYTES,
            SampleBufferSizing.grownCapacity(
                currentCapacity = 8 * 1024 * 1024, requiredBytes = 64 * 1024 * 1024
            )
        )
        assertTrue(
            SampleBufferSizing.isTooSmall(
                capacity = 2 * 1024 * 1024, requiredBytes = 3 * 1024 * 1024
            )
        )
        assertFalse(
            SampleBufferSizing.isTooSmall(
                capacity = 4 * 1024 * 1024, requiredBytes = 3 * 1024 * 1024
            )
        )
    }
}
