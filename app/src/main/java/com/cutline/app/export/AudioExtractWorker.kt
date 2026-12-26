package com.cutline.app.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.audio.AudioExtractPlanner
import com.cutline.core.split.SampleBufferSizing
import com.cutline.core.split.SplitPlanner
import com.cutline.core.split.TimestampRebaser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Audio Extractor export worker (Phase 5). Pulls the soundtrack out of the
 * source video into `Music/Cutline/<base>/`. The original is never touched.
 *
 * - `.m4a` = bit-exact stream copy of AAC ([AudioExtractPlanner] rejects
 *   every other codec for this format, with a pointer to WAV).
 * - `.wav` = [MediaCodec] decode of any supported codec to PCM16 with a
 *   hand-written RIFF header — the universal fallback (MP3 output needs a
 *   native encoder; see research/audio-extract-oss-audit.md).
 *
 * Success is only reported after [ClipExportSupport.probeAudio] passes on
 * the finished temp file. Cancel deletes temps; nothing publishes early.
 */
class AudioExtractWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_BASE_NAME = "base_name"
        const val KEY_FORMAT = "format"
        const val KEY_START_MS = "start_ms"
        const val KEY_END_MS = "end_ms"
        const val KEY_DURATION_MS = "duration_ms"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_FOLDER_PATH = "folder_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4215

        private const val MAX_WAV_DATA_BYTES = 4_294_967_251L // 2^32-1 minus header slack
        private const val TAG = "AudioExtractWorker"
        private const val MAX_DROPPED_SAMPLES = 60
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val reportedDuration = inputData.getLong(KEY_DURATION_MS, 0L)
        val startMs = inputData.getLong(KEY_START_MS, 0L).coerceAtLeast(0L)
        val endInputMs = inputData.getLong(KEY_END_MS, -1L)
        val baseName = SplitPlanner.sanitizeBaseName(inputData.getString(KEY_BASE_NAME) ?: "video")
        if (uriString == null) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "No video selected"))
        }
        val format = when (inputData.getString(KEY_FORMAT)) {
            AudioExtractPlanner.OutputFormat.WAV.extension -> AudioExtractPlanner.OutputFormat.WAV
            else -> AudioExtractPlanner.OutputFormat.M4A
        }

        val tempDir = File(applicationContext.cacheDir, "audio_export_$id")
        var extractor: MediaExtractor? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            pfd = applicationContext.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Can't open the selected video")
                )
            val source = MediaExtractor()
            extractor = source
            source.setDataSource(pfd.fileDescriptor)

            var audioIndex = -1
            var audioFormat: MediaFormat? = null
            var trackDurationMs = 0L
            for (i in 0 until source.trackCount) {
                val trackFormat = source.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioIndex = i
                    audioFormat = trackFormat
                    trackDurationMs = trackFormat.getLongOrNull(MediaFormat.KEY_DURATION)
                        ?.div(1000) ?: 0L
                    break
                }
            }
            val probedFormat = audioFormat
            if (audioIndex < 0 || probedFormat == null) {
                source.release()
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "This video has no audio track to extract")
                )
            }

            val info = AudioExtractPlanner.AudioInfo(
                mime = probedFormat.getString(MediaFormat.KEY_MIME),
                channels = probedFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 0),
                sampleRate = probedFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 0),
                durationMs = trackDurationMs.takeIf { it > 0 } ?: reportedDuration
            )
            when (val check = AudioExtractPlanner.inspect(info)) {
                is AudioExtractPlanner.CheckResult.Invalid -> {
                    source.release()
                    return@withContext Result.failure(workDataOf(KEY_ERROR to check.reason))
                }
                AudioExtractPlanner.CheckResult.Ok -> Unit
            }
            when (val check = AudioExtractPlanner.checkFormat(format, info.mime)) {
                is AudioExtractPlanner.CheckResult.Invalid -> {
                    source.release()
                    return@withContext Result.failure(workDataOf(KEY_ERROR to check.reason))
                }
                AudioExtractPlanner.CheckResult.Ok -> Unit
            }

            val durationMs = info.durationMs
            val endMs = (if (endInputMs < 0L) durationMs else endInputMs)
                .coerceAtMost(durationMs)
            when (val check = AudioExtractPlanner.validateRange(durationMs, startMs, endMs)) {
                is AudioExtractPlanner.CheckResult.Invalid -> {
                    source.release()
                    return@withContext Result.failure(workDataOf(KEY_ERROR to check.reason))
                }
                AudioExtractPlanner.CheckResult.Ok -> Unit
            }
            val expectedMs = (endMs - startMs).coerceAtLeast(0L)

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(applicationContext, "Extracting audio…", 0)
                )
            )

            tempDir.mkdirs()
            val displayName = AudioExtractPlanner.outputFileName(baseName, format)
            val tempFile = File(tempDir, displayName)
            var lastAnnounced = -1
            val onProgress: suspend (Int) -> Unit = { permille ->
                val clamped = permille.coerceIn(0, 1000)
                if (clamped - lastAnnounced >= 10 || clamped >= 1000) {
                    lastAnnounced = clamped
                    setProgress(workDataOf(KEY_PROGRESS to clamped))
                    setForeground(
                        ForegroundInfo(
                            NOTIFICATION_ID,
                            ClipExportSupport.progressNotification(
                                applicationContext, "Extracting audio…", clamped
                            )
                        )
                    )
                }
            }

            val written = when (format) {
                AudioExtractPlanner.OutputFormat.M4A -> copyAudio(
                    source = source,
                    audioIndex = audioIndex,
                    output = tempFile,
                    startUs = startMs * 1000,
                    endUs = endMs * 1000,
                    onProgress = onProgress
                )
                AudioExtractPlanner.OutputFormat.WAV -> decodeToWav(
                    source = source,
                    audioIndex = audioIndex,
                    mime = info.mime ?: "",
                    output = tempFile,
                    startUs = startMs * 1000,
                    endUs = endMs * 1000,
                    onProgress = onProgress
                )
            }
            if (!written) {
                if (isStopped) return@withContext Result.success() // cancelled — cleaned in finally
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to when (format) {
                            AudioExtractPlanner.OutputFormat.M4A ->
                                "Read failed while extracting the audio"
                            AudioExtractPlanner.OutputFormat.WAV ->
                                "Couldn't decode this audio — the codec isn't supported on this device"
                        }
                    )
                )
            }

            if (!ClipExportSupport.probeAudio(tempFile, expectedMs, format == AudioExtractPlanner.OutputFormat.WAV)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Validation failed — nothing was published")
                )
            }
            val (contentUri, path) = ClipExportSupport.publishAudio(
                applicationContext, tempFile, displayName, baseName, format.mimeType
            )
            tempFile.delete()
            return@withContext Result.success(
                workDataOf(
                    KEY_FIRST_URI to (contentUri ?: ""),
                    KEY_SAVE_PATH to path,
                    KEY_FOLDER_PATH to path.substringBeforeLast('/', ""),
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            try {
                extractor?.release()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
            tempDir.deleteRecursively()
        }
    }

    /**
     * Bit-exact AAC stream copy into an MPEG-4 muxer. Samples are rebased
     * so the first copied sample starts at 0; a ranged start seek lands on
     * the previous sync sample (≤ ~1 AAC frame of pre-roll, documented).
     */
    private suspend fun copyAudio(
        source: MediaExtractor,
        audioIndex: Int,
        output: File,
        startUs: Long,
        endUs: Long,
        onProgress: suspend (Int) -> Unit
    ): Boolean {
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val trackFormat = source.getTrackFormat(audioIndex)
        val trackMaxInputSize = if (trackFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
            trackFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
        } else {
            0
        }
        var buffer = ByteBuffer.allocateDirect(
            SampleBufferSizing.initialCapacity(0, trackMaxInputSize)
        )
        val rebaser = TimestampRebaser(0L)
        var rebaserStarted = false
        var samplesWritten = 0
        var droppedSamples = 0
        return try {
            source.selectTrack(audioIndex)
            source.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            val muxTrack = MuxerTrackSupport.addTrackSafe(muxer, trackFormat)
            muxer.start()
            val spanUs = (endUs - startUs).coerceAtLeast(1L)
            while (true) {
                if (isStopped) break
                val trackIndex = source.sampleTrackIndex
                if (trackIndex < 0) break
                val timeUs = source.sampleTime
                if (timeUs < 0) {
                    // Priming sample — skip it, don't abort the extraction.
                    if (!source.advance()) break
                    continue
                }
                if (timeUs >= endUs) break
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val required = runCatching { source.sampleSize }
                        .getOrDefault(0).toInt()
                    if (SampleBufferSizing.isTooSmall(buffer.capacity(), required)) {
                        val grown = SampleBufferSizing.grownCapacity(
                            buffer.capacity(), required
                        )
                        if (grown > buffer.capacity()) {
                            buffer = ByteBuffer.allocateDirect(grown)
                        }
                    }
                }
                var size = -1
                var growAttempts = 0
                while (true) {
                    buffer.clear()
                    try {
                        size = source.readSampleData(buffer, 0)
                    } catch (_: IllegalArgumentException) {
                        growAttempts++
                        val grown = SampleBufferSizing.grownCapacity(
                            buffer.capacity(), buffer.capacity() + 1
                        )
                        if (grown <= buffer.capacity() || growAttempts > 8) break
                        buffer = ByteBuffer.allocateDirect(grown)
                        continue
                    }
                    if (size >= 0) break
                    val requiredNow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        runCatching { source.sampleSize }.getOrDefault(-1).toInt()
                    } else {
                        -1
                    }
                    if (requiredNow > buffer.capacity() && growAttempts <= 8) {
                        val grown = SampleBufferSizing.grownCapacity(
                            buffer.capacity(), requiredNow
                        )
                        if (grown > buffer.capacity()) {
                            buffer = ByteBuffer.allocateDirect(grown)
                            growAttempts++
                            continue
                        }
                    }
                    break
                }
                if (size < 0) {
                    droppedSamples++
                    if (droppedSamples > MAX_DROPPED_SAMPLES) {
                        Log.w(TAG, "Audio copy dropped too many samples ($droppedSamples)")
                        break
                    }
                    if (!source.advance()) break
                    continue
                }
                if (!rebaserStarted) {
                    // Rebase so the first copied sample starts at 0 (keeps
                    // the documented ≤1-frame pre-roll from the sync seek).
                    rebaser.reset(timeUs)
                    rebaserStarted = true
                }
                val info = MediaCodec.BufferInfo().apply {
                    offset = 0
                    this.size = size
                    presentationTimeUs = rebaser.map(audioIndex, timeUs)
                    flags = 0
                }
                muxer.writeSampleData(muxTrack, buffer, info)
                samplesWritten++
                onProgress((((timeUs - startUs).coerceAtLeast(0L) * 1000) / spanUs).toInt())
                if (!source.advance()) break
            }
            if (droppedSamples > 0) {
                Log.w(TAG, "Audio copy dropped $droppedSamples unreadable sample(s)")
            }
            if (isStopped) {
                false
            } else {
                try {
                    muxer.stop()
                } catch (_: Exception) {
                    // probeAudio downstream still decides honesty.
                }
                samplesWritten > 0 && droppedSamples <= MAX_DROPPED_SAMPLES
            }
        } catch (_: Exception) {
            false
        } finally {
            try {
                muxer.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Decodes the audio track with MediaCodec and writes interleaved PCM16
     * LE WAV (44-byte RIFF header patched at the end). Returns false on
     * decode/read failure. PCM-float decoder output is converted by hand.
     */
    private suspend fun decodeToWav(
        source: MediaExtractor,
        audioIndex: Int,
        mime: String,
        output: File,
        startUs: Long,
        endUs: Long,
        onProgress: suspend (Int) -> Unit
    ): Boolean {
        var codec: MediaCodec? = null
        return try {
            val format = source.getTrackFormat(audioIndex)
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            val outFormat = decoder.outputFormat
            val channels = outFormat.getIntOrDefault(MediaFormat.KEY_CHANNEL_COUNT, 1)
                .coerceAtLeast(1)
            val sampleRate = outFormat.getIntOrDefault(MediaFormat.KEY_SAMPLE_RATE, 44_100)
                .coerceAtLeast(1)
            val pcmFloat = outFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                outFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) ==
                android.media.AudioFormat.ENCODING_PCM_FLOAT

            val bytesPerSample = if (pcmFloat) 4 else 2
            val bytesPerFrame = channels * bytesPerSample
            val byteRate = sampleRate * bytesPerFrame

            source.selectTrack(audioIndex)
            source.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            var dataBytes = 0L
            val spanUs = (endUs - startUs).coerceAtLeast(1L)
            FileOutputStream(output).use { out ->
                // Placeholder header — sizes patched once the PCM is written.
                out.write(wavHeader(channels, sampleRate, byteRate, bytesPerFrame, 0L, 0L))
                var inputDone = false
                var eosQueued = false
                var outputDone = false
                var emptyRounds = 0
                var nullInputRounds = 0
                while (!outputDone) {
                    if (isStopped) break
                    // Feed one input buffer when the decoder asks for one.
                    if (!eosQueued) {
                        val inputIndex = decoder.dequeueInputBuffer(10_000)
                        if (inputIndex >= 0) {
                            if (inputDone) {
                                decoder.queueInputBuffer(
                                    inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                eosQueued = true
                            } else {
                                val inputBuffer = decoder.getInputBuffer(inputIndex)
                                if (inputBuffer == null) {
                                    // Rare platform null — retry a few rounds
                                    // instead of crashing; persistent nulls
                                    // end the feed (EOS next round) so the
                                    // loop can never spin forever.
                                    nullInputRounds++
                                    if (nullInputRounds > 50) inputDone = true
                                    continue
                                }
                                nullInputRounds = 0
                                inputBuffer.clear()
                                val sampleSize = source.readSampleData(inputBuffer, 0)
                                val sampleTime = if (sampleSize >= 0) source.sampleTime else -1L
                                if (sampleSize < 0 || sampleTime < 0 || sampleTime >= endUs) {
                                    decoder.queueInputBuffer(
                                        inputIndex, 0, 0, sampleTime.coerceAtLeast(0L),
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    inputDone = true
                                    eosQueued = true
                                } else {
                                    decoder.queueInputBuffer(inputIndex, 0, sampleSize, sampleTime, 0)
                                    onProgress((((sampleTime - startUs).coerceAtLeast(0L) * 1000) / spanUs).toInt())
                                    if (!source.advance()) inputDone = true // EOS queued next round
                                }
                            }
                        }
                    }
                    // Drain whatever decoded PCM is ready.
                    val outputInfo = MediaCodec.BufferInfo()
                    var outputIndex = decoder.dequeueOutputBuffer(outputInfo, 10_000)
                    while (outputIndex >= 0) {
                        val outputBuffer = decoder.getOutputBuffer(outputIndex)
                        if (outputBuffer == null) {
                            decoder.releaseOutputBuffer(outputIndex, false)
                            outputIndex = decoder.dequeueOutputBuffer(outputInfo, 0)
                            continue
                        }
                        val frameCount = if (outputInfo.size > 0) {
                            outputInfo.size / bytesPerFrame.coerceAtLeast(1)
                        } else {
                            0
                        }
                        if (frameCount > 0) {
                            if (pcmFloat) {
                                writeFloatPcmAs16(outputBuffer, outputInfo, frameCount, channels, out)
                            } else {
                                outputBuffer.position(outputInfo.offset)
                                outputBuffer.limit(outputInfo.offset + outputInfo.size)
                                val bytes = ByteArray(outputInfo.size)
                                outputBuffer.get(bytes)
                                out.write(bytes)
                            }
                            dataBytes += frameCount.toLong() * channels * 2
                            if (dataBytes > MAX_WAV_DATA_BYTES) {
                                throw WavTooLongException(
                                    "This audio is too long for WAV (over ~4 GB) — " +
                                        "use a shorter range or the .m4a copy"
                                )
                            }
                        }
                        if (outputInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                            outputDone = true
                        }
                        decoder.releaseOutputBuffer(outputIndex, false)
                        outputIndex = decoder.dequeueOutputBuffer(outputInfo, 0)
                    }
                    if (eosQueued && outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER && !outputDone) {
                        // Decoder is flushing its final buffers; only give up
                        // after many empty rounds (validation decides honesty).
                        emptyRounds++
                        if (emptyRounds > 50) outputDone = true
                    } else {
                        emptyRounds = 0
                    }
                }
                if (!isStopped) {
                    patchWavHeader(output, channels, sampleRate, byteRate, bytesPerFrame, dataBytes)
                }
            }
            !isStopped && dataBytes > 0L
        } catch (e: WavTooLongException) {
            throw e
        } catch (_: Exception) {
            false
        } finally {
            try {
                codec?.stop()
            } catch (_: Exception) {
            }
            try {
                codec?.release()
            } catch (_: Exception) {
            }
        }
    }

    /** Converts interleaved PCM-float decoder output to PCM16 LE bytes. */
    private fun writeFloatPcmAs16(
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        frameCount: Int,
        channels: Int,
        out: FileOutputStream
    ) {
        buffer.position(info.offset)
        buffer.order(ByteOrder.LITTLE_ENDIAN)
        val floats = buffer.asFloatBuffer()
        val bytes = ByteArray(frameCount * channels * 2)
        var bytePos = 0
        repeat(frameCount * channels) {
            if (!floats.hasRemaining()) return@repeat
            val sample = floats.get().coerceIn(-1f, 1f)
            val pcm16 = (sample * Short.MAX_VALUE).toInt().toShort()
            bytes[bytePos++] = (pcm16.toInt() and 0xFF).toByte()
            bytes[bytePos++] = ((pcm16.toInt() shr 8) and 0xFF).toByte()
        }
        out.write(bytes, 0, bytePos)
    }

    /** 44-byte canonical WAV header for the given PCM layout. */
    private fun wavHeader(
        channels: Int,
        sampleRate: Int,
        byteRate: Int,
        blockAlign: Int,
        dataBytes: Long,
        riffSize: Long
    ): ByteArray {
        val header = ByteArray(44)
        fun putAscii(at: Int, text: String) {
            for (i in text.indices) header[at + i] = text[i].code.toByte()
        }
        fun putU16(at: Int, value: Int) {
            header[at] = (value and 0xFF).toByte()
            header[at + 1] = ((value shr 8) and 0xFF).toByte()
        }
        fun putU32(at: Int, value: Long) {
            header[at] = (value and 0xFF).toByte()
            header[at + 1] = ((value shr 8) and 0xFF).toByte()
            header[at + 2] = ((value shr 16) and 0xFF).toByte()
            header[at + 3] = ((value shr 24) and 0xFF).toByte()
        }
        putAscii(0, "RIFF")
        putU32(4, riffSize)
        putAscii(8, "WAVE")
        putAscii(12, "fmt ")
        putU32(16, 16L)
        putU16(20, 1) // PCM
        putU16(22, channels)
        putU32(24, sampleRate.toLong())
        putU32(28, byteRate.toLong())
        putU16(32, blockAlign)
        putU16(34, 16) // bits per sample in the stored file
        putAscii(36, "data")
        putU32(40, dataBytes)
        return header
    }

    private fun patchWavHeader(
        file: File,
        channels: Int,
        sampleRate: Int,
        byteRate: Int,
        blockAlign: Int,
        dataBytes: Long
    ) {
        RandomAccessFile(file, "rw").use { raf ->
            raf.seek(0L)
            raf.write(wavHeader(channels, sampleRate, byteRate, blockAlign, dataBytes, 36L + dataBytes))
        }
    }

    private fun MediaFormat.getLongOrNull(key: String): Long? =
        if (containsKey(key)) getLong(key) else null

    private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default
}


/** Raised when decoded PCM would exceed the RIFF/WAV 4 GB ceiling. */
private class WavTooLongException(message: String) : Exception(message)
