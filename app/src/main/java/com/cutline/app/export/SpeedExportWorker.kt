package com.cutline.app.export

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.SpeedParameters
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.speed.SpeedPlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Speed Changer export worker (Phase 7). Re-encodes one video at a constant
 * speed into `<base>_<speed>x.mp4` in `Movies/Cutline/<base>/` via the
 * shared Exact pipeline ([ExactTransformerExporter.exportMerged]).
 *
 * Speed is applied with the modern 1.11.1 API —
 * `EditedMediaItem.setSpeed(SpeedParameters(provider, shouldMaintainPitch))`
 * — never the deprecated speed-effect factories (see
 * `research/speed-oss-audit.md`). For speed > 1 the planner's frame-rate cap
 * is set so the multiplied effective fps does not bloat the output.
 * The original is never touched.
 */
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class)
class SpeedExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_NAME = "name"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_SPEED = "speed"
        const val KEY_AUDIO_MODE = "audio_mode"

        const val MODE_KEEP_PITCH = "keep_pitch"
        const val MODE_NATURAL = "natural"
        const val MODE_MUTE = "mute"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4217
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val displayName = inputData.getString(KEY_NAME) ?: "video"
        val fallbackDurationMs = inputData.getLong(KEY_DURATION_MS, 0L)
        val speed = inputData.getFloat(KEY_SPEED, 1f)
        val mode = when (inputData.getString(KEY_AUDIO_MODE)) {
            MODE_NATURAL -> SpeedPlanner.AudioMode.NATURAL
            MODE_MUTE -> SpeedPlanner.AudioMode.MUTE
            else -> SpeedPlanner.AudioMode.KEEP_PITCH
        }
        if (uriString.isNullOrBlank()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No video was selected")
            )
        }

        val tempDir = File(applicationContext.cacheDir, "speed_export_$id")

        try {
            val probed = probeSpeedSource(uriString, fallbackDurationMs)
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "That video couldn't be read — pick another one")
                )
            when (val validation = SpeedPlanner.validate(probed.durationMs, speed)) {
                is SpeedPlanner.Validation.Invalid -> {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to validation.reason)
                    )
                }
                SpeedPlanner.Validation.Ok -> Unit
            }

            val expectedMs = SpeedPlanner.outputDurationMs(probed.durationMs, speed)
            val includeAudio = probed.hasAudio && mode != SpeedPlanner.AudioMode.MUTE
            val provider = constantSpeedProvider(speed)
            val itemBuilder = EditedMediaItem.Builder(
                MediaItem.Builder().setUri(Uri.parse(uriString)).build()
            ).setSpeed(
                SpeedParameters(provider, mode == SpeedPlanner.AudioMode.KEEP_PITCH)
            )
            SpeedPlanner.frameRateCap(probed.frameRate, speed)?.let { cap ->
                itemBuilder.setFrameRate(cap)
            }
            val item = itemBuilder.build()

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(
                        applicationContext, "Changing speed…", 0
                    )
                )
            )

            tempDir.mkdirs()
            val baseName = SplitPlanner.sanitizeBaseName(displayName)
            val outputName = SpeedPlanner.outputFileName(displayName, speed)
            val tempFile = File(tempDir, outputName)

            var lastAnnounced = -1
            val completed = ExactTransformerExporter(applicationContext).exportMerged(
                items = listOf(item),
                includeAudio = includeAudio,
                totalDurationMs = expectedMs,
                outputFile = tempFile,
                onProgress = { permille ->
                    if (permille - lastAnnounced >= 10 || permille >= 1000) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(
                            ForegroundInfo(
                                NOTIFICATION_ID,
                                ClipExportSupport.progressNotification(
                                    applicationContext, "Changing speed…", permille
                                )
                            )
                        )
                    }
                },
                isCancelled = { isStopped },
                errorMessage = "Speed change failed — the video may use an unsupported codec",
                stallMessage = "Speed change stalled — the video may use variable frame rate."
            )
            if (!completed || isStopped) {
                return@withContext Result.success() // cancelled — temps cleaned in finally
            }

            if (!ClipExportSupport.probeClip(tempFile, expectedMs)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Validation failed — nothing was published")
                )
            }
            val (contentUri, path) = ClipExportSupport.publish(
                applicationContext, tempFile, outputName, baseName
            )
            tempFile.delete()
            return@withContext Result.success(
                workDataOf(
                    KEY_FIRST_URI to (contentUri ?: ""),
                    KEY_SAVE_PATH to path,
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: ExactExportException) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Speed change failed")))
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    /** Constant-speed [SpeedProvider]: same speed at every timestamp. */
    private fun constantSpeedProvider(speed: Float): SpeedProvider =
        object : SpeedProvider {
            override fun getSpeed(timeUs: Long): Float = speed
            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
        }

    private data class ProbedSource(
        val durationMs: Long,
        val frameRate: Float?,
        val hasAudio: Boolean
    )

    /**
     * Probes the source: effective duration (shortest A/V track, falling back
     * to the UI-reported duration), video frame rate, audio presence.
     * Null when unreadable or video-less.
     */
    private fun probeSpeedSource(
        uriString: String,
        fallbackDurationMs: Long
    ): ProbedSource? {
        var extractor: MediaExtractor? = null
        var pfd: android.os.ParcelFileDescriptor? = null
        return try {
            pfd = applicationContext.contentResolver.openFileDescriptor(
                Uri.parse(uriString), "r"
            ) ?: return null
            val source = MediaExtractor()
            extractor = source
            source.setDataSource(pfd.fileDescriptor)

            var hasVideo = false
            var videoDurationMs = 0L
            var frameRate: Float? = null
            var hasAudio = false
            var audioDurationMs: Long? = null
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                when {
                    mime.startsWith("video/") && !hasVideo -> {
                        hasVideo = true
                        videoDurationMs = format.getLongOrNull(MediaFormat.KEY_DURATION)
                            ?.div(1000) ?: 0L
                        // String literal on purpose: avoids depending on the
                        // KEY_FRAME_RATE constant's API level.
                        if (format.containsKey("frame-rate")) {
                            frameRate = format.getFloat("frame-rate")
                        }
                    }
                    mime.startsWith("audio/") && !hasAudio -> {
                        hasAudio = true
                        audioDurationMs = format.getLongOrNull(MediaFormat.KEY_DURATION)
                            ?.div(1000)
                    }
                }
            }
            if (!hasVideo) {
                null
            } else {
                val videoMs = videoDurationMs.takeIf { it > 0 } ?: fallbackDurationMs
                ProbedSource(
                    durationMs = SplitPlanner.shortestTrackMs(videoMs, audioDurationMs),
                    frameRate = frameRate,
                    hasAudio = hasAudio
                )
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                extractor?.release()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun MediaFormat.getLongOrNull(key: String): Long? =
        if (containsKey(key)) getLong(key) else null
}
