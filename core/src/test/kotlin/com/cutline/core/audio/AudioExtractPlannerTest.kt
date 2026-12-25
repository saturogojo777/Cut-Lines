package com.cutline.core.audio

import com.cutline.core.audio.AudioExtractPlanner.AudioInfo
import com.cutline.core.audio.AudioExtractPlanner.CheckResult
import com.cutline.core.audio.AudioExtractPlanner.OutputFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioExtractPlannerTest {

    private fun info(
        mime: String? = "audio/mp4a-latm",
        channels: Int = 2,
        sampleRate: Int = 48_000,
        durationMs: Long = 60_000L
    ) = AudioInfo(mime = mime, channels = channels, sampleRate = sampleRate, durationMs = durationMs)

    @Test
    fun `inspect rejects videos with no audio track`() {
        assertTrue(AudioExtractPlanner.inspect(info(mime = null)) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.inspect(info(mime = "video/avc")) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.inspect(info(mime = "")) is CheckResult.Invalid)
    }

    @Test
    fun `inspect rejects unreadable audio facts`() {
        assertTrue(AudioExtractPlanner.inspect(info(channels = 0)) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.inspect(info(sampleRate = 0)) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.inspect(info(durationMs = 0L)) is CheckResult.Invalid)
    }

    @Test
    fun `inspect accepts a normal AAC track`() {
        assertEquals(CheckResult.Ok, AudioExtractPlanner.inspect(info()))
    }

    @Test
    fun `m4a accepts AAC and rejects other codecs with a WAV pointer`() {
        assertEquals(CheckResult.Ok, AudioExtractPlanner.checkFormat(OutputFormat.M4A, "audio/mp4a-latm"))
        val opus = AudioExtractPlanner.checkFormat(OutputFormat.M4A, "audio/opus")
        assertTrue(opus is CheckResult.Invalid && opus.reason.contains("WAV"))
        val mp3 = AudioExtractPlanner.checkFormat(OutputFormat.M4A, "audio/mpeg")
        assertTrue(mp3 is CheckResult.Invalid && mp3.reason.contains("MP3"))
        val ac3 = AudioExtractPlanner.checkFormat(OutputFormat.M4A, "audio/ac3")
        assertTrue(ac3 is CheckResult.Invalid)
    }

    @Test
    fun `wav accepts any audio codec but still requires a track`() {
        assertEquals(CheckResult.Ok, AudioExtractPlanner.checkFormat(OutputFormat.WAV, "audio/opus"))
        assertEquals(CheckResult.Ok, AudioExtractPlanner.checkFormat(OutputFormat.WAV, "audio/ac3"))
        assertEquals(CheckResult.Ok, AudioExtractPlanner.checkFormat(OutputFormat.WAV, "audio/mpeg"))
        assertTrue(AudioExtractPlanner.checkFormat(OutputFormat.WAV, null) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.checkFormat(OutputFormat.WAV, "video/avc") is CheckResult.Invalid)
    }

    @Test
    fun `range validation clamps the end and guards the minimum selection`() {
        assertEquals(CheckResult.Ok, AudioExtractPlanner.validateRange(60_000L, 0L, 60_000L))
        // end past the duration clamps instead of failing
        assertEquals(CheckResult.Ok, AudioExtractPlanner.validateRange(60_000L, 10_000L, 999_000L))
        assertTrue(AudioExtractPlanner.validateRange(60_000L, -1L, 10_000L) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.validateRange(60_000L, 10_000L, 10_000L) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.validateRange(60_000L, 20_000L, 10_000L) is CheckResult.Invalid)
        // 300 ms selection is under the 500 ms minimum clip guard
        assertTrue(AudioExtractPlanner.validateRange(60_000L, 0L, 300L) is CheckResult.Invalid)
        assertTrue(AudioExtractPlanner.validateRange(0L, 0L, 1_000L) is CheckResult.Invalid)
    }

    @Test
    fun `output naming is deterministic per format`() {
        assertEquals("holiday_audio.m4a", AudioExtractPlanner.outputFileName("holiday", OutputFormat.M4A))
        assertEquals("holiday_audio.wav", AudioExtractPlanner.outputFileName("holiday", OutputFormat.WAV))
        assertEquals(".m4a", AudioExtractPlanner.formatLabel(OutputFormat.M4A))
        assertEquals(".wav", AudioExtractPlanner.formatLabel(OutputFormat.WAV))
    }

    @Test
    fun `codec labels are short and stable`() {
        assertEquals("AAC", AudioExtractPlanner.codecLabel("audio/mp4a-latm"))
        assertEquals("MP3", AudioExtractPlanner.codecLabel("audio/mpeg"))
        assertEquals("Opus", AudioExtractPlanner.codecLabel("audio/opus"))
        assertEquals("AC-3", AudioExtractPlanner.codecLabel("audio/ac3"))
        assertEquals("E-AC-3", AudioExtractPlanner.codecLabel("audio/eac3"))
        assertEquals("PCM", AudioExtractPlanner.codecLabel("audio/raw"))
        assertEquals("Unknown", AudioExtractPlanner.codecLabel(null))
    }
}
