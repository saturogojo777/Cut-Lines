package com.cutline.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.gif.GifPlanner
import com.cutline.core.gif.GifStreamWriter
import com.cutline.core.rotate.RotatePlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Video to GIF export worker (Phase 10). Grabs frames at the planner's
 * timestamps with [MediaMetadataRetriever] (Phase 8 accuracy pattern:
 * `OPTION_CLOSEST` on API 27+, adaptive rotation guard) and streams them
 * one at a time into our own GIF89a encoder ([GifStreamWriter]) — each
 * bitmap is recycled before the next seek, so memory stays flat.
 *
 * Publishes to `Pictures/Cutline/<base>/<base>.gif`. The closed file is
 * validated (non-empty, `GIF89a` header, at least one frame written)
 * before anything is published. The original video is never touched.
 */
class GifExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_NAME = "name"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_START_MS = "start_ms"
        const val KEY_END_MS = "end_ms"
        const val KEY_FPS = "fps"
        const val KEY_WIDTH = "width"
        const val KEY_LOOP = "loop"

        const val LOOP_INFINITE = "infinite"
        const val LOOP_ONCE = "once"

        const val KEY_PROGRESS = "progress"
        const val KEY_FRAMES = "frames"
        const val KEY_SKIPPED_FRAMES = "skipped_frames"

        private const val TAG = "GifExportWorker"
        const val KEY_BYTES = "bytes"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4220
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val displayName = inputData.getString(KEY_NAME) ?: "video"
        val fallbackDurationMs = inputData.getLong(KEY_DURATION_MS, 0L)
        val startMs = inputData.getLong(KEY_START_MS, 0L)
        val endMs = inputData.getLong(KEY_END_MS, 0L)
        val fps = GifPlanner.Fps.entries.firstOrNull {
            it.value == inputData.getInt(KEY_FPS, 10)
        } ?: GifPlanner.Fps.FPS10
        val preset = GifPlanner.WidthPreset.entries.firstOrNull {
            it.width == inputData.getInt(KEY_WIDTH, 480)
        } ?: GifPlanner.WidthPreset.W480
        val loop = if (inputData.getString(KEY_LOOP) == LOOP_ONCE) {
            GifPlanner.Loop.ONCE
        } else {
            GifPlanner.Loop.INFINITE
        }
        if (uriString.isNullOrBlank()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No video was selected")
            )
        }

        val tempDir = File(applicationContext.cacheDir, "gif_export_$id")
        var retriever: MediaMetadataRetriever? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            val probed = probeSource(uriString, fallbackDurationMs)
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "That video couldn't be read — pick another one")
                )

            val problems = GifPlanner.validate(startMs, endMs, probed.durationMs)
            if (problems.isNotEmpty()) {
                return@withContext Result.failure(workDataOf(KEY_ERROR to problems.first()))
            }
            val display = RotatePlanner.displaySize(
                probed.codedWidth, probed.codedHeight, probed.rotationDegrees
            )
            val plan = GifPlanner.plan(
                startMs, endMs, fps, preset, loop, display.width, display.height
            ) ?: return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No frames could be planned for that range")
            )

            pfd = applicationContext.contentResolver.openFileDescriptor(
                Uri.parse(uriString), "r"
            ) ?: return@withContext Result.failure(
                workDataOf(KEY_ERROR to "That video couldn't be opened")
            )
            val source = MediaMetadataRetriever()
            retriever = source
            source.setDataSource(pfd.fileDescriptor)

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(
                        applicationContext, "Making GIF…", 0
                    )
                )
            )
            tempDir.mkdirs()

            val primaryOption = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                MediaMetadataRetriever.OPTION_CLOSEST
            } else {
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            }
            val fallbackOption = if (primaryOption == MediaMetadataRetriever.OPTION_CLOSEST) {
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            } else {
                MediaMetadataRetriever.OPTION_CLOSEST
            }

            val outputName = GifPlanner.outputFileName(displayName)
            val tempFile = File(tempDir, outputName)
            var written = 0
            var skipped = 0
            var pendingDelayCs = 0
            var lastAnnounced = -1

            FileOutputStream(tempFile).use { out ->
                val writer = GifStreamWriter(out, plan.width, plan.height, plan.loopCount)
                for ((index, timestampMs) in plan.frameTimesMs.withIndex()) {
                    if (isStopped) {
                        return@withContext Result.success() // cancelled — temps cleaned in finally
                    }
                    val permille = index * 1000 / plan.frameTimesMs.size
                    if (permille - lastAnnounced >= 10 || permille >= 1000) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(
                            ForegroundInfo(
                                NOTIFICATION_ID,
                                ClipExportSupport.progressNotification(
                                    applicationContext, "Making GIF…", permille
                                )
                            )
                        )
                    }

                    // Prefer a retriever-scaled grab on API 28+ (avoids a
                    // full-resolution bitmap intermediate); fall back to the
                    // classic grab + manual scale below.
                    val grabbed = grabFrameScaled(
                        source, timestampMs * 1000L, primaryOption, plan.width, plan.height
                    ) ?: grabFrame(source, timestampMs * 1000L, primaryOption)
                        ?: grabFrameScaled(
                            source, timestampMs * 1000L, fallbackOption, plan.width, plan.height
                        )
                        ?: grabFrame(source, timestampMs * 1000L, fallbackOption)
                    if (grabbed == null) {
                        // No frame near this timestamp: skip the picture but
                        // keep its time — the delay accumulates onto the
                        // next written frame so playback speed stays honest.
                        skipped++
                        pendingDelayCs += plan.delayCs
                        continue
                    }
                    val upright = uprightBitmap(
                        grabbed, probed.codedWidth, probed.codedHeight, probed.rotationDegrees
                    )
                    try {
                        val scaled = if (upright.width == plan.width &&
                            upright.height == plan.height
                        ) {
                            upright
                        } else {
                            Bitmap.createScaledBitmap(
                                upright, plan.width, plan.height, true
                            )
                        }
                        try {
                            val pixels = IntArray(plan.width * plan.height)
                            scaled.getPixels(
                                pixels, 0, plan.width, 0, 0, plan.width, plan.height
                            )
                            writer.writeFrame(pixels, plan.delayCs + pendingDelayCs)
                            pendingDelayCs = 0
                            written++
                        } finally {
                            if (scaled !== upright) scaled.recycle()
                        }
                    } finally {
                        upright.recycle()
                    }
                }
                writer.finish()
            }

            if (skipped > 0) {
                Log.w(TAG, "GIF skipped $skipped ungrabbable frame(s); delays carried forward")
            }
            if (written == 0 || !hasGifHeader(tempFile)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "No frames could be extracted from that video")
                )
            }
            val baseName = SplitPlanner.sanitizeBaseName(displayName)
            val byteCount = tempFile.length()
            val (contentUri, path) = ClipExportSupport.publishImage(
                applicationContext, tempFile, outputName, baseName, "image/gif"
            )
            tempFile.delete()
            return@withContext Result.success(
                workDataOf(
                    KEY_FRAMES to written,
                    KEY_SKIPPED_FRAMES to skipped,
                    KEY_BYTES to byteCount,
                    KEY_FIRST_URI to (contentUri ?: ""),
                    KEY_SAVE_PATH to path,
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            try {
                retriever?.release()
            } catch (_: Exception) {
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            }
            tempDir.deleteRecursively()
        }
    }

    private fun grabFrame(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        option: Int
    ): Bitmap? = try {
        retriever.getFrameAtTime(timeUs, option)
    } catch (_: Exception) {
        null
    }

    /** API 28+ scaled grab: the retriever decodes at plan size, saving a full-res bitmap. */
    private fun grabFrameScaled(
        retriever: MediaMetadataRetriever,
        timeUs: Long,
        option: Int,
        width: Int,
        height: Int
    ): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return try {
            retriever.getScaledFrameAtTime(timeUs, option, width, height)
        } catch (_: Exception) {
            null
        }
    }

    /** Closed-file check: the temp file starts with the GIF89a signature. */
    private fun hasGifHeader(file: File): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            val header = ByteArray(6)
            val read = file.inputStream().use { it.read(header) }
            read == 6 && String(header, Charsets.US_ASCII) == "GIF89a"
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Rotates [bitmap] to display orientation **only when needed** (same
     * adaptive guard as Phase 8): retrievers differ by device on whether
     * they apply track rotation, so the portrait/landscape class decides.
     */
    private fun uprightBitmap(
        bitmap: Bitmap,
        codedWidth: Int,
        codedHeight: Int,
        rotationDegrees: Int
    ): Bitmap {
        val normalized = ((rotationDegrees % 360) + 360) % 360
        if (normalized != 90 && normalized != 270) return bitmap
        if (!RotatePlanner.isUsableSize(codedWidth, codedHeight)) return bitmap
        val display = RotatePlanner.displaySize(codedWidth, codedHeight, normalized)
        if (display.width == display.height) return bitmap
        val bitmapPortrait = bitmap.height > bitmap.width
        val displayPortrait = display.height > display.width
        if (bitmapPortrait == displayPortrait) return bitmap
        val matrix = Matrix().apply { postRotate(normalized.toFloat()) }
        val rotated = Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private data class ProbedSource(
        val durationMs: Long,
        val codedWidth: Int,
        val codedHeight: Int,
        val rotationDegrees: Int
    )

    private fun probeSource(uriString: String, fallbackDurationMs: Long): ProbedSource? {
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
            var codedWidth = 0
            var codedHeight = 0
            var rotation = 0
            var videoDurationMs = 0L
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("video/") || hasVideo) continue
                hasVideo = true
                codedWidth = format.getIntOrDefault(MediaFormat.KEY_WIDTH, 0)
                codedHeight = format.getIntOrDefault(MediaFormat.KEY_HEIGHT, 0)
                rotation = format.getIntOrDefault(MediaFormat.KEY_ROTATION, 0)
                videoDurationMs = format.getLongOrNull(MediaFormat.KEY_DURATION)
                    ?.div(1000) ?: 0L
            }
            if (!hasVideo) {
                null
            } else {
                ProbedSource(
                    durationMs = videoDurationMs.takeIf { it > 0 } ?: fallbackDurationMs,
                    codedWidth = codedWidth,
                    codedHeight = codedHeight,
                    rotationDegrees = rotation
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

    private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default
}
