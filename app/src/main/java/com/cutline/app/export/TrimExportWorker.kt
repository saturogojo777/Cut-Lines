package com.cutline.app.export

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.split.SplitPlanner
import com.cutline.core.trim.TrimPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Trimmer export worker (Phase 2). One range in → one validated clip in
 * `Movies/Cutline/<base>/<base>_trim.mp4`. The original is never touched.
 *
 * Modes: [MODE_FAST] stream-copy (keyframe-snapped start), [MODE_EXACT]
 * Media3 Transformer re-encode via [ExactTransformerExporter]. Both paths
 * share [ClipExportSupport] closed-file validation/publishing, and green
 * success is only reported after validation passes.
 */
class TrimExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_START_MS = "start_ms"
        const val KEY_END_MS = "end_ms"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_BASE_NAME = "base_name"
        const val KEY_MODE = "mode"

        const val MODE_FAST = "fast"
        const val MODE_EXACT = "exact"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_BYTES = "bytes"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4212
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val startMs = inputData.getLong(KEY_START_MS, 0L)
        val endMs = inputData.getLong(KEY_END_MS, -1L)
        val reportedDuration = inputData.getLong(KEY_DURATION_MS, 0L)
        val mode = inputData.getString(KEY_MODE) ?: MODE_FAST
        val baseName = SplitPlanner.sanitizeBaseName(inputData.getString(KEY_BASE_NAME) ?: "video")
        if (uriString == null) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "No video selected"))
        }

        val tempDir = File(applicationContext.cacheDir, "trim_export_$id")
        var extractor: MediaExtractor? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            pfd = applicationContext.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
                ?: return@withContext Result.failure(workDataOf(KEY_ERROR to "Can't open the selected video"))
            val source = MediaExtractor()
            extractor = source
            source.setDataSource(pfd.fileDescriptor)

            var videoIndex = -1
            var audioIndex = -1
            var videoDuration = 0L
            var audioDuration: Long? = null
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                when {
                    mime.startsWith("video/") && videoIndex < 0 -> {
                        videoIndex = i
                        videoDuration = (format.getLongOrNull(MediaFormat.KEY_DURATION) ?: 0L) / 1000
                    }
                    mime.startsWith("audio/") && audioIndex < 0 -> {
                        audioIndex = i
                        audioDuration = format.getLongOrNull(MediaFormat.KEY_DURATION)?.div(1000)
                    }
                }
            }
            if (videoIndex < 0) {
                source.release()
                return@withContext Result.failure(workDataOf(KEY_ERROR to "No video track found"))
            }

            val boundsMs = SplitPlanner.shortestTrackMs(
                videoMs = videoDuration.takeIf { it > 0 } ?: reportedDuration,
                audioMs = audioDuration
            )
            val plan = TrimPlanner.planTrim(boundsMs, startMs, endMs)
            val range = when (plan) {
                is TrimPlanner.TrimResult.Ok -> plan.range
                is TrimPlanner.TrimResult.TooShort ->
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Trimmed clip is under 0.5s — widen the range")
                    )
                is TrimPlanner.TrimResult.Invalid ->
                    return@withContext Result.failure(workDataOf(KEY_ERROR to plan.reason))
            }

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(applicationContext, "Trimming video…", 0)
                )
            )

            tempDir.mkdirs()
            val displayName = "${baseName}_trim.mp4"
            val tempFile = File(tempDir, displayName)
            val expectedMs: Long

            if (mode == MODE_EXACT) {
                val exporter = ExactTransformerExporter(applicationContext)
                var lastAnnounced = -1
                val completed = exporter.exportRanges(
                    uri = Uri.parse(uriString),
                    ranges = listOf(range),
                    outputFiles = listOf(tempFile),
                    onProgress = { permille ->
                        if (permille - lastAnnounced >= 10 || permille >= 1000) {
                            lastAnnounced = permille
                            setProgress(workDataOf(KEY_PROGRESS to permille))
                            setForeground(
                                ForegroundInfo(
                                    NOTIFICATION_ID,
                                    ClipExportSupport.progressNotification(
                                        applicationContext, "Trimming video…", permille
                                    )
                                )
                            )
                        }
                    },
                    isCancelled = { isStopped }
                )
                if (!completed || isStopped) {
                    return@withContext Result.success() // cancelled — temps cleaned in finally
                }
                expectedMs = range.durationMs
            } else {
                // Fast stream-copy: start snaps back to the previous keyframe;
                // validation expects that snapped duration.
                source.selectTrack(videoIndex)
                if (audioIndex >= 0) source.selectTrack(audioIndex)
                source.seekTo(range.startMs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val snappedStartMs = if (range.startMs <= 0L) {
                    0L
                } else {
                    (source.sampleTime / 1000).coerceAtLeast(0L)
                }
                val copied = copyRange(
                    source,
                    tempFile,
                    range.endMs,
                    listOfNotNull(videoIndex, audioIndex.takeIf { it >= 0 })
                )
                if (!copied) {
                    if (isStopped) return@withContext Result.success()
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Read failed while copying the trimmed clip")
                    )
                }
                expectedMs = (range.endMs - snappedStartMs).coerceAtLeast(0L)
            }

            if (!ClipExportSupport.probeClip(tempFile, expectedMs)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Validation failed — nothing was published")
                )
            }
            val outBytes = tempFile.length()
            val (contentUri, path) = ClipExportSupport.publish(
                applicationContext, tempFile, displayName, baseName
            )
            tempFile.delete()
            return@withContext Result.success(
                workDataOf(
                    KEY_FIRST_URI to (contentUri ?: ""),
                    KEY_SAVE_PATH to path,
                    KEY_BYTES to outBytes,
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: ExactExportException) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Exact export failed")))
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
     * Stream-copies samples with presentation time < [endMs]. False on failure.
     * MediaMuxer contract: every selected track is added and `start()` is
     * called before the first write.
     */
    private fun copyRange(
        source: MediaExtractor,
        output: File,
        endMs: Long,
        trackIndices: List<Int>
    ): Boolean {
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val trackMap = HashMap<Int, Int>()
        val buffer = java.nio.ByteBuffer.allocateDirect(2 * 1024 * 1024)
        return try {
            for (trackIndex in trackIndices) {
                trackMap[trackIndex] = muxer.addTrack(source.getTrackFormat(trackIndex))
            }
            muxer.start()
            val endUs = endMs * 1000
            while (true) {
                if (isStopped) break
                val trackIndex = source.sampleTrackIndex
                if (trackIndex < 0) break
                val timeUs = source.sampleTime
                if (timeUs < 0 || timeUs >= endUs) break
                val muxTrack = trackMap[trackIndex]
                if (muxTrack == null) {
                    if (!source.advance()) break
                    continue
                }
                val size = source.readSampleData(buffer, 0)
                if (size < 0) break
                val info = MediaCodec.BufferInfo().apply {
                    offset = 0
                    this.size = size
                    presentationTimeUs = timeUs
                    val extractorFlags = source.sampleFlags
                    flags = (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }) or (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0) {
                        MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
                    } else {
                        0
                    })
                }
                muxer.writeSampleData(muxTrack, buffer, info)
                if (!source.advance()) break
            }
            if (trackMap.isEmpty()) false else {
                muxer.stop()
                true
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

    private fun MediaFormat.getLongOrNull(key: String): Long? =
        if (containsKey(key)) getLong(key) else null
}
