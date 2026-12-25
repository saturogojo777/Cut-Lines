package com.cutline.app.export

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.rotate.RotatePlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Rotate & Flip export worker (Phase 3). One source video in → one
 * orientation-corrected copy in `Movies/Cutline/<base>/<base>_rotated.mp4`.
 * The original is never touched.
 *
 * Always a Media3 Transformer re-encode via [ExactTransformerExporter]
 * (shared HandlerThread Looper, stall watchdog, Cancel). Rotate/Flip cannot
 * be stream-copied; the only lossless case is Transformer's own internal
 * metadata shortcut for pure rotations on already-even sources, which the
 * shared closed-file validation tolerates by accepting either candidate
 * coded size (see `ClipExportSupport.probeClip` + `RotatePlanner`).
 *
 * Transform order (flip first, rotate second) matches
 * `ScaleAndRotateTransformation`'s internal composition and the preview.
 */
class RotateExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_BASE_NAME = "base_name"
        const val KEY_QUARTERS = "quarters"
        const val KEY_FLIP_H = "flip_h"
        const val KEY_FLIP_V = "flip_v"
        const val KEY_DURATION_MS = "duration_ms"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4213
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val state = RotatePlanner.TransformState(
            quarterTurns = inputData.getInt(KEY_QUARTERS, 0),
            flipHorizontal = inputData.getBoolean(KEY_FLIP_H, false),
            flipVertical = inputData.getBoolean(KEY_FLIP_V, false)
        )
        val reportedDuration = inputData.getLong(KEY_DURATION_MS, 0L)
        if (uriString == null) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "No video selected"))
        }
        // same sanitization rule as Splitter/Trimmer outputs
        val baseName = com.cutline.core.split.SplitPlanner.sanitizeBaseName(
            inputData.getString(KEY_BASE_NAME) ?: "video"
        )

        val tempDir = File(applicationContext.cacheDir, "rotate_export_$id")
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

            var codedWidth = 0
            var codedHeight = 0
            var rotationDegrees = 0
            var videoDurationMs = 0L
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("video/")) continue
                codedWidth = if (format.containsKey(MediaFormat.KEY_WIDTH)) {
                    format.getInteger(MediaFormat.KEY_WIDTH)
                } else {
                    0
                }
                codedHeight = if (format.containsKey(MediaFormat.KEY_HEIGHT)) {
                    format.getInteger(MediaFormat.KEY_HEIGHT)
                } else {
                    0
                }
                rotationDegrees = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                    format.getInteger(MediaFormat.KEY_ROTATION)
                } else {
                    0
                }
                videoDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    format.getLong(MediaFormat.KEY_DURATION) / 1000
                } else {
                    0L
                }
                break
            }
            if (!RotatePlanner.isUsableSize(codedWidth, codedHeight)) {
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to "Can't read this video's dimensions — it may be unsupported"
                    )
                )
            }

            val display = RotatePlanner.displaySize(codedWidth, codedHeight, rotationDegrees)
            val factors = RotatePlanner.scaleFactors(display.width, display.height, state)
            val rotationCcW = RotatePlanner.sartRotationDegrees(state)
            val durationMs = when {
                videoDurationMs > 0L -> videoDurationMs
                reportedDuration > 0L -> reportedDuration
                else -> 1L
            }

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(
                        applicationContext, "Correcting orientation…", 0
                    )
                )
            )

            tempDir.mkdirs()
            val displayName = RotatePlanner.outputFileName(baseName)
            val tempFile = File(tempDir, displayName)

            val exporter = ExactTransformerExporter(applicationContext)
            var lastAnnounced = -1
            val completed = exporter.exportTransformed(
                uri = Uri.parse(uriString),
                rotationDegrees = rotationCcW,
                scaleX = factors.scaleX,
                scaleY = factors.scaleY,
                durationMs = durationMs,
                outputFile = tempFile,
                onProgress = { permille ->
                    if (permille - lastAnnounced >= 10 || permille >= 1000) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(
                            ForegroundInfo(
                                NOTIFICATION_ID,
                                ClipExportSupport.progressNotification(
                                    applicationContext, "Correcting orientation…", permille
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

            val expectedCoded = RotatePlanner.expectedCodedSizes(
                codedWidth, codedHeight, rotationDegrees, state
            ).map { it.width to it.height }
            if (!ClipExportSupport.probeClip(tempFile, durationMs, expectedCoded)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Validation failed — nothing was published")
                )
            }
            val (contentUri, path) = ClipExportSupport.publish(
                applicationContext, tempFile, displayName, baseName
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
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Orientation export failed")))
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
}
