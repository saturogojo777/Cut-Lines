package com.cutline.core

import java.util.Locale

/**
 * Pure-Kotlin time formatting shared by every Cutline tool screen.
 * Format matches the locked UI readout: mm:ss.cc (minutes:seconds.centiseconds).
 * No Android dependencies — unit-testable on the JVM.
 */
object TimeFormat {

    /** Formats milliseconds as mm:ss.cc, clamping negatives to 00:00.00. */
    fun timecode(millis: Long): String {
        val total = millis.coerceAtLeast(0L)
        val minutes = total / 60_000L
        val seconds = (total % 60_000L) / 1_000L
        val centiseconds = (total % 1_000L) / 10L
        return String.format(
            Locale.US,
            "%02d:%02d.%02d",
            minutes,
            seconds,
            centiseconds
        )
    }

    /** Number of clips produced from [markCount] split marks (0 marks = 1 clip). */
    fun clipCount(markCount: Int): Int = (markCount + 1).coerceAtLeast(1)
}
