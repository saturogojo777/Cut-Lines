package com.cutline.app.export

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import com.cutline.core.crop.CropPlanner
import com.cutline.core.rotate.RotatePlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Crop & Resize export worker (Phase 4). One source video in → one cropped /
 * resized copy in `Movies/Cutline/<base>/<base>_cropped.mp4`. The original is
 * never touched and the re-encode is disclosed in the UI.
 *
 * Always a Media3 Transformer re-encode via [ExactTransformerExporter]:
 * `Crop` (NDC in the source frame) then `Presentation` pinned to the planned
 * output frame, so coded dims == planned dims exactly and the shared
 * closed-file validation is strict single-candidate (no metadata shortcut
 * is possible — neither effect is a `Rotation` effect).
 *
 * The worker re-derives the plan from the probed rotation-applied display
 * dims and the normalized UI rect; the screen and worker share
 * [CropPlanner] so preview geometry == export geometry.
 */
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class)
class CropExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_BASE_NAME = "base_name"
        const val KEY_LEFT = "left"
        const val KEY_TOP = "top"
        const val KEY_RIGHT = "right"
        const val KEY_BOTTOM = "bottom"
        const val KEY_LAYOUT = "layout"
        const val KEY_RESOLUTION = "resolution"
        const val KEY_DURATION_MS = "duration_ms"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4214
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        if (uriString == null) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "No video selected"))
        }
        val rect = CropPlanner.CropRect(
            left = inputData.getFloat(KEY_LEFT, 0f),
            top = inputData.getFloat(KEY_TOP, 0f),
            right = inputData.getFloat(KEY_RIGHT, 1f),
            bottom = inputData.getFloat(KEY_BOTTOM, 1f)
        )
        val layout = CropPlanner.LayoutMode.entries
            .firstOrNull { it.ordinal == inputData.getInt(KEY_LAYOUT, 0) }
            ?: CropPlanner.LayoutMode.FIT
        val resolution = CropPlanner.ResolutionPreset.entries
            .firstOrNull { it.ordinal == inputData.getInt(KEY_RESOLUTION, 0) }
            ?: CropPlanner.ResolutionPreset.ORIGINAL
        val reportedDuration = inputData.getLong(KEY_DURATION_MS, 0L)
        // same sanitization rule as Splitter/Trimmer/Rotate outputs
        val baseName = com.cutline.core.split.SplitPlanner.sanitizeBaseName(
            inputData.getString(KEY_BASE_NAME) ?: "video"
        )

        val tempDir = File(applicationContext.cacheDir, "crop_export_$id")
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
            if (!CropPlanner.isUsableSize(codedWidth, codedHeight)) {
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to "Can't read this video's dimensions — it may be unsupported"
                    )
                )
            }

            val display = RotatePlanner.displaySize(codedWidth, codedHeight, rotationDegrees)
            val plan = when (val result = CropPlanner.plan(rect, display.width, display.height, resolution, layout)) {
                is CropPlanner.CropResult.Invalid -> return@withContext Result.failure(
                    workDataOf(KEY_ERROR to result.reason)
                )
                is CropPlanner.CropResult.Ok -> result.plan
            }
            val durationMs = when {
                videoDurationMs > 0L -> videoDurationMs
                reportedDuration > 0L -> reportedDuration
                else -> 1L
            }
            val presentationLayout = when (plan.layout) {
                CropPlanner.LayoutMode.FIT -> Presentation.LAYOUT_SCALE_TO_FIT
                CropPlanner.LayoutMode.FILL -> Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                CropPlanner.LayoutMode.STRETCH -> Presentation.LAYOUT_STRETCH_TO_FIT
            }

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(
                        applicationContext, "Cropping…", 0
                    )
                )
            )

            tempDir.mkdirs()
            val displayName = CropPlanner.outputFileName(baseName)
            val tempFile = File(tempDir, displayName)

            val exporter = ExactTransformerExporter(applicationContext)
            var lastAnnounced = -1
            val completed = exporter.exportCropped(
                uri = Uri.parse(uriString),
                ndcLeft = plan.ndc.left,
                ndcRight = plan.ndc.right,
                ndcBottom = plan.ndc.bottom,
                ndcTop = plan.ndc.top,
                outputWidth = plan.output.width,
                outputHeight = plan.output.height,
                presentationLayout = presentationLayout,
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
                                    applicationContext, "Cropping…", permille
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

            val expectedCoded = listOf(plan.output.width to plan.output.height)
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
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Crop export failed")))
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
