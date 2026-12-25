package com.cutline.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.frames.FrameExtractPlanner
import com.cutline.core.rotate.RotatePlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Video to Images export worker (Phase 8). Grabs still frames at the
 * planner's timestamps with [MediaMetadataRetriever] and publishes them to
 * `Pictures/Cutline/<base>/` via [ClipExportSupport.publishImage].
 *
 * Accuracy: `OPTION_CLOSEST` on API 27+ (decodes the nearest real frame),
 * `OPTION_CLOSEST_SYNC` below; a null result retries once with the other
 * option. Rotation is corrected adaptively — retrievers differ by device
 * (AOSP applies track rotation, some vendors do not), so the bitmap is
 * rotated only when its portrait/landscape class disagrees with the
 * probed display dims (see `research/frames-oss-audit.md` §2).
 * The original video is never touched.
 */
class FrameExtractWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_NAME = "name"
        const val KEY_TIMESTAMPS_MS = "timestamps_ms"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_FORMAT = "format"

        const val FORMAT_JPEG = "jpg"
        const val FORMAT_PNG = "png"

        const val KEY_PROGRESS = "progress"
        const val KEY_COUNT = "count"
        const val KEY_URIS = "uris"
        const val KEY_NAMES = "names"
        const val KEY_PATHS = "paths"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4218

        /** Photo-grade JPEG quality for full-size frame grabs. */
        private const val JPEG_QUALITY = 90
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val displayName = inputData.getString(KEY_NAME) ?: "video"
        val requested = inputData.getLongArray(KEY_TIMESTAMPS_MS)?.toList()
            ?: emptyList()
        val fallbackDurationMs = inputData.getLong(KEY_DURATION_MS, 0L)
        val format = if (inputData.getString(KEY_FORMAT) == FORMAT_PNG) {
            FrameExtractPlanner.StillFormat.PNG
        } else {
            FrameExtractPlanner.StillFormat.JPEG
        }
        if (uriString.isNullOrBlank() || requested.isEmpty()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No frames were selected")
            )
        }

        val tempDir = File(applicationContext.cacheDir, "frames_export_$id")
        var retriever: MediaMetadataRetriever? = null
        var pfd: android.os.ParcelFileDescriptor? = null

        try {
            val probed = probeSource(uriString, fallbackDurationMs)
                ?: return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to "That video couldn't be read — pick another one"
                    )
                )
            // Defensive re-clamp against the worker-probed duration.
            val timestamps = requested
                .map { FrameExtractPlanner.clampMs(it, probed.durationMs) }
                .take(FrameExtractPlanner.MAX_FRAMES)
            if (timestamps.isEmpty()) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "No frames could be planned for that video")
                )
            }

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
                        applicationContext, "Extracting frames…", 0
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

            val baseName = SplitPlanner.sanitizeBaseName(displayName)
            var saved = 0
            var firstUri = ""
            var folderPath = ""
            val savedLocations = mutableListOf<Pair<String?, String>>()
            var lastAnnounced = -1

            for ((index, timestampMs) in timestamps.withIndex()) {
                if (isStopped) {
                    return@withContext Result.success() // cancelled — temps cleaned in finally
                }
                val frameNumber = index + 1
                val permille = (frameNumber - 1) * 1000 / timestamps.size
                if (permille - lastAnnounced >= 10 || frameNumber == timestamps.size) {
                    lastAnnounced = permille
                    setProgress(workDataOf(KEY_PROGRESS to permille))
                    setForeground(
                        ForegroundInfo(
                            NOTIFICATION_ID,
                            ClipExportSupport.progressNotification(
                                applicationContext, "Extracting frames…", permille
                            )
                        )
                    )
                }

                val grabbed = grabFrame(source, timestampMs * 1000L, primaryOption)
                    ?: grabFrame(source, timestampMs * 1000L, fallbackOption)
                    ?: continue // no frame near this timestamp — skip honestly
                val working = uprightBitmap(
                    grabbed, probed.codedWidth, probed.codedHeight, probed.rotationDegrees
                )
                try {
                    val tempFile = File(
                        tempDir,
                        FrameExtractPlanner.frameFileName(displayName, frameNumber, format)
                    )
                    val formatEnum = if (format == FrameExtractPlanner.StillFormat.PNG) {
                        Bitmap.CompressFormat.PNG
                    } else {
                        Bitmap.CompressFormat.JPEG
                    }
                    val quality = if (format == FrameExtractPlanner.StillFormat.PNG) {
                        100
                    } else {
                        JPEG_QUALITY
                    }
                    val written = FileOutputStream(tempFile).use { out ->
                        working.compress(formatEnum, quality, out)
                    }
                    if (!written) continue

                    val (contentUri, path) = ClipExportSupport.publishImage(
                        applicationContext, tempFile, tempFile.name, baseName, format.mimeType
                    )
                    savedLocations += (contentUri to path)
                    tempFile.delete()
                    saved++
                    if (firstUri.isEmpty() && contentUri != null) {
                        firstUri = contentUri
                    }
                    if (folderPath.isEmpty()) {
                        folderPath = path.substringBeforeLast('/', "")
                    }
                } finally {
                    working.recycle()
                }
            }

            if (saved == 0) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "No frames could be extracted from that video")
                )
            }
            setProgress(workDataOf(KEY_PROGRESS to 1000))
            return@withContext Result.success(
                workDataOf(
                    KEY_COUNT to saved,
                    KEY_FIRST_URI to firstUri,
                    KEY_SAVE_PATH to folderPath,
                    KEY_URIS to savedLocations.map { it.first ?: "" }.toTypedArray(),
                    KEY_NAMES to savedLocations.map { it.second.substringAfterLast('/') }.toTypedArray(),
                    KEY_PATHS to savedLocations.map { it.second }.toTypedArray(),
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

    /**
     * Rotates [bitmap] to display orientation **only when needed**: some
     * retrievers already apply the track rotation (AOSP does), others
     * return raw stored pixels. For 90°/270° sources the portrait/landscape
     * class of the bitmap vs. the probed display dims tells them apart —
     * a mismatch means the platform did not rotate. 0°/180° and square
     * sources are left alone (class check cannot see them; platform trusted).
     * The source bitmap is recycled here only when a rotated copy is made;
     * the caller always recycles the returned bitmap.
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
