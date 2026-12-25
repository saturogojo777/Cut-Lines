package com.cutline.core.audio

import com.cutline.core.split.SplitPlanner

/**
 * Pure-Kotlin Audio Extractor planning (Phase 5) — no Android dependencies,
 * fully unit-testable on the JVM.
 *
 * Format policy (see research/audio-extract-oss-audit.md):
 * - `.m4a` = bit-exact stream copy of AAC audio (the camera default).
 *   Any other codec is rejected with a pointer to WAV — MediaMuxer's
 *   MPEG-4 writer support for MP3/Opus/AC-3 tracks is device-dependent
 *   and never relied on.
 * - `.wav` = MediaCodec decode of any supported codec to PCM16. Universal
 *   fallback; larger files are the honest trade-off.
 * - MP3 output is NOT offered here (native-encoder spike recorded in the
 *   audit; dedicated follow-up PR).
 */
object AudioExtractPlanner {

    enum class OutputFormat(val extension: String, val mimeType: String) {
        M4A("m4a", "audio/mp4"),
        WAV("wav", "audio/x-wav")
    }

    /** Probed audio-track facts (all planner input; worker fills from MediaExtractor). */
    data class AudioInfo(
        val mime: String?,
        val channels: Int,
        val sampleRate: Int,
        val durationMs: Long
    )

    sealed interface CheckResult {
        data object Ok : CheckResult
        data class Invalid(val reason: String) : CheckResult
    }

    /** The only mime the MPEG-4 muxer accepts for bit-exact `.m4a` copying. */
    const val AAC_MIME = "audio/mp4a-latm"

    fun hasAudioTrack(info: AudioInfo): Boolean =
        !info.mime.isNullOrBlank() && info.mime.startsWith("audio/")

    /**
     * Track-presence + usability guard. A video with no audio track (or an
     * unreadable one) is rejected here with a plain reason — never mid-copy.
     */
    fun inspect(info: AudioInfo): CheckResult {
        if (!hasAudioTrack(info)) {
            return CheckResult.Invalid("This video has no audio track to extract")
        }
        if (info.channels < 1 || info.sampleRate < 1) {
            return CheckResult.Invalid("Can't read this audio track — it may be unsupported")
        }
        if (info.durationMs <= 0L) {
            return CheckResult.Invalid("Can't read this audio track's duration")
        }
        return CheckResult.Ok
    }

    /**
     * Codec compatibility for the chosen output format.
     * M4A_COPY requires AAC (bit-exact); WAV accepts any audio mime
     * (a missing platform decoder surfaces later as an honest worker failure).
     */
    fun checkFormat(format: OutputFormat, mime: String?): CheckResult {
        if (mime.isNullOrBlank() || !mime.startsWith("audio/")) {
            return CheckResult.Invalid("This video has no audio track to extract")
        }
        return when (format) {
            OutputFormat.M4A ->
                if (mime == AAC_MIME) {
                    CheckResult.Ok
                } else {
                    CheckResult.Invalid(
                        "This video's audio (${codecLabel(mime)}) can't be copied into .m4a " +
                            "without re-encoding — choose WAV instead"
                    )
                }
            OutputFormat.WAV -> CheckResult.Ok
        }
    }

    /**
     * Range validation for ranged extraction. [endMs] clamps to the track
     * duration (friendly); a selection under the shared minimum clip length
     * is rejected like Splitter/Trimmer clips.
     */
    fun validateRange(durationMs: Long, startMs: Long, endMs: Long): CheckResult {
        if (durationMs <= 0L) {
            return CheckResult.Invalid("Can't read this audio track's duration")
        }
        if (startMs < 0L) {
            return CheckResult.Invalid("Start can't be negative")
        }
        val end = endMs.coerceAtMost(durationMs)
        if (end <= startMs) {
            return CheckResult.Invalid("End must be after Start")
        }
        if (end - startMs < SplitPlanner.MIN_CLIP_MS) {
            return CheckResult.Invalid(
                "Selection is under ${SplitPlanner.MIN_CLIP_MS / 1000.0}s — widen the range"
            )
        }
        return CheckResult.Ok
    }

    /** Deterministic output name: `<base>_audio.m4a` / `<base>_audio.wav`. */
    fun outputFileName(baseName: String, format: OutputFormat): String =
        "${baseName}_audio.${format.extension}"

    fun formatLabel(format: OutputFormat): String = when (format) {
        OutputFormat.M4A -> ".m4a"
        OutputFormat.WAV -> ".wav"
    }

    /** Short human codec name for info rows and error copy. */
    fun codecLabel(mime: String?): String = when (mime) {
        AAC_MIME, "audio/aac" -> "AAC"
        "audio/mpeg" -> "MP3"
        "audio/opus" -> "Opus"
        "audio/ac3" -> "AC-3"
        "audio/eac3" -> "E-AC-3"
        "audio/raw" -> "PCM"
        "audio/amr-nb" -> "AMR-NB"
        "audio/amr-wb" -> "AMR-WB"
        "audio/vorbis" -> "Vorbis"
        "audio/flac" -> "FLAC"
        null -> "Unknown"
        else -> mime.removePrefix("audio/").uppercase()
    }
}
