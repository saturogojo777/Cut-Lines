package com.cutline.core.speed

import com.cutline.core.split.SplitPlanner
import kotlin.math.roundToInt

/**
 * Pure planning logic for the Speed Changer (Phase 7): constant-speed
 * presets, output-duration math, output naming, and the output frame-rate
 * cap policy. No Android types — JVM-tested.
 *
 * Semantics were pinned against Media3 1.11.1 (see
 * `research/speed-oss-audit.md`): exports go through
 * `EditedMediaItem.setSpeed(SpeedParameters(provider, shouldMaintainPitch))`
 * and, for speed > 1, `setFrameRate(...)` caps the multiplied effective
 * frame rate so sped-up output does not balloon.
 */
object SpeedPlanner {

    /** UI preset speeds (x). 1x is included — it still re-encodes. */
    val PRESETS: List<Float> = listOf(0.25f, 0.5f, 0.75f, 1f, 1.5f, 2f, 3f, 4f)

    const val MIN_SPEED = 0.25f
    const val MAX_SPEED = 4f

    /** Fallback frame-rate cap when the container omits the source fps. */
    const val DEFAULT_FRAME_RATE_CAP = 30

    /** Cap bounds — below 15 judders, above 120 is encoder-hostile. */
    const val MIN_FRAME_RATE_CAP = 15
    const val MAX_FRAME_RATE_CAP = 120

    /** What happens to pitch/sound in the exported file. */
    enum class AudioMode(val label: String) {
        KEEP_PITCH("Keep Pitch"),
        NATURAL("Natural"),
        MUTE("Mute")
    }

    sealed interface Validation {
        data object Ok : Validation
        data class Invalid(val reason: String) : Validation
    }

    fun isValidSpeed(speed: Float): Boolean =
        speed.isFinite() && speed >= MIN_SPEED && speed <= MAX_SPEED

    /**
     * Expected output duration for [inputMs] at constant [speed]:
     * `round(inputMs / speed)`. Non-positive input stays 0.
     */
    fun outputDurationMs(inputMs: Long, speed: Float): Long {
        if (inputMs <= 0L || !isValidSpeed(speed)) return 0L
        return (inputMs.toDouble() / speed.toDouble()).roundToInt().toLong()
    }

    fun validate(durationMs: Long, speed: Float): Validation = when {
        durationMs <= 0L -> Validation.Invalid("That video has no readable duration")
        !isValidSpeed(speed) ->
            Validation.Invalid("Speed must be between ${speedLabel(MIN_SPEED)}x and ${speedLabel(MAX_SPEED)}x")
        else -> Validation.Ok
    }

    /**
     * Compact speed label: `2f -> "2"`, `0.5f -> "0.5"`, `1.25f -> "1.25"`,
     * `0.25f -> "0.25"`. Used in file names and the before→after readout.
     */
    fun speedLabel(speed: Float): String {
        if (!speed.isFinite()) return "0"
        val whole = speed.toInt()
        return if (speed == whole.toFloat()) {
            whole.toString()
        } else {
            speed.toString().trimEnd('0').trimEnd('.')
        }
    }

    /**
     * `<base>_<label>x.mp4` — base sanitized first (extension stripped,
     * unsafe chars replaced), suffix appended after.
     */
    fun outputFileName(displayName: String, speed: Float): String =
        "${SplitPlanner.sanitizeBaseName(displayName)}_${speedLabel(speed)}x.mp4"

    /**
     * Output frame-rate cap for `EditedMediaItem.setFrameRate`.
     *
     * Null when speed ≤ 1 (cap is a no-op there — untouched). When speeding
     * up, the effective output fps would multiply by [speed], so cap at the
     * source frame rate (rounded, clamped [MIN_FRAME_RATE_CAP]..
     * [MAX_FRAME_RATE_CAP]); unknown fps falls back to
     * [DEFAULT_FRAME_RATE_CAP].
     */
    fun frameRateCap(sourceFps: Float?, speed: Float): Int? {
        if (speed <= 1f) return null
        val fps = sourceFps?.takeIf { it.isFinite() && it > 0f }
            ?: return DEFAULT_FRAME_RATE_CAP
        return fps.roundToInt().coerceIn(MIN_FRAME_RATE_CAP, MAX_FRAME_RATE_CAP)
    }
}
