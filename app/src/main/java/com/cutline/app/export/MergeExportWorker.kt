package com.cutline.app.export

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.media3.effect.Presentation
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.common.util.UnstableApi
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.merge.MergePlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Merger export worker (Phase 6). Concatenates 2–10 clips into one
 * re-encoded `<first>_merged.mp4` in `Movies/Cutline/<first>_merged/`
 * via a single Media3 `Composition` on the shared Exact pipeline
 * ([ExactTransformerExporter.exportMerged]).
 *
 * Every clip is probed here (tracks, effective shortest-track duration,
 * coded dims + rotation) and validated by [MergePlanner] before any
 * export starts. A `Presentation` effect pins every item to the planned
 * canvas (letterbox), which also forces decode/re-encode — the transmux
 * path behind androidx/media #3501 (Opus pre-roll duplication) is never
 * taken. The originals are never touched.
 */
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class)
class MergeExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URIS = "uris"
        const val KEY_NAMES = "names"
        const val KEY_DURATIONS_MS = "durations_ms"
        const val KEY_PRESET = "preset"

        const val PRESET_MATCH_FIRST = "match_first"
        const val PRESET_P1080 = "p1080"
        const val PRESET_P720 = "p720"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4216
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uris = inputData.getStringArray(KEY_URIS)?.toList() ?: emptyList()
        val names = inputData.getStringArray(KEY_NAMES)?.toList() ?: emptyList()
        val fallbackDurations = inputData.getLongArray(KEY_DURATIONS_MS)?.toList()
            ?: emptyList()
        val preset = when (inputData.getString(KEY_PRESET)) {
            PRESET_P1080 -> MergePlanner.ResolutionPreset.P1080
            PRESET_P720 -> MergePlanner.ResolutionPreset.P720
            else -> MergePlanner.ResolutionPreset.MATCH_FIRST
        }
        if (uris.isEmpty()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "Add at least 2 videos to merge")
            )
        }

        val tempDir = File(applicationContext.cacheDir, "merge_export_$id")

        try {
            // ---- probe every clip into planner facts ----
            val clips = mutableListOf<MergePlanner.ClipSpec>()
            for ((index, uriString) in uris.withIndex()) {
                val spec = probeClipSpec(
                    uriString = uriString,
                    displayName = names.getOrElse(index) { "video" },
                    fallbackDurationMs = fallbackDurations.getOrElse(index) { 0L }
                )
                if (spec == null) {
                    return@withContext Result.failure(
                        workDataOf(
                            KEY_ERROR to "Clip ${index + 1} couldn't be read — " +
                                "remove it and try again"
                        )
                    )
                }
                clips += spec
            }
            when (val validation = MergePlanner.validate(clips)) {
                is MergePlanner.Validation.Invalid -> {
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to validation.reason)
                    )
                }
                MergePlanner.Validation.Ok -> Unit
            }

            val totalMs = MergePlanner.totalDurationMs(clips)
            val canvas = MergePlanner.resolveOutputSize(clips, preset)
            val includeAudio = MergePlanner.anyAudio(clips)
            val presentation = Presentation.createForWidthAndHeight(
                canvas.width,
                canvas.height,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
            val effects = Effects(emptyList(), listOf(presentation))
            val items = uris.map { uriString ->
                val mediaItem = androidx.media3.common.MediaItem.Builder()
                    .setUri(Uri.parse(uriString))
                    .build()
                EditedMediaItem.Builder(mediaItem)
                    .setEffects(effects)
                    .build()
            }

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(applicationContext, "Merging videos…", 0)
                )
            )

            tempDir.mkdirs()
            val baseName = MergePlanner.mergedBaseName(names.firstOrNull() ?: "video")
            val displayName = MergePlanner.outputFileName(names.firstOrNull() ?: "video")
            val tempFile = File(tempDir, displayName)

            var lastAnnounced = -1
            val completed = ExactTransformerExporter(applicationContext).exportMerged(
                items = items,
                includeAudio = includeAudio,
                totalDurationMs = totalMs,
                outputFile = tempFile,
                onProgress = { permille ->
                    if (permille - lastAnnounced >= 10 || permille >= 1000) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(
                            ForegroundInfo(
                                NOTIFICATION_ID,
                                ClipExportSupport.progressNotification(
                                    applicationContext, "Merging videos…", permille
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

            if (!ClipExportSupport.probeClip(tempFile, totalMs)) {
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
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Merge failed")))
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    /**
     * Probes one clip: video track dims/rotation/duration + audio presence.
     * Effective duration = shortest A/V track (Splitter's rule), falling
     * back to the UI-reported duration when the container omits track
     * durations. Null when unreadable or video-less.
     */
    private fun probeClipSpec(
        uriString: String,
        displayName: String,
        fallbackDurationMs: Long
    ): MergePlanner.ClipSpec? {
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
            var hasAudio = false
            var audioDurationMs: Long? = null
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                when {
                    mime.startsWith("video/") && !hasVideo -> {
                        hasVideo = true
                        codedWidth = format.getIntOrDefault(MediaFormat.KEY_WIDTH, 0)
                        codedHeight = format.getIntOrDefault(MediaFormat.KEY_HEIGHT, 0)
                        rotation = format.getIntOrDefault(MediaFormat.KEY_ROTATION, 0)
                        videoDurationMs = format.getLongOrNull(MediaFormat.KEY_DURATION)
                            ?.div(1000) ?: 0L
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
                MergePlanner.ClipSpec(
                    baseName = displayName,
                    durationMs = SplitPlanner.shortestTrackMs(videoMs, audioDurationMs),
                    codedWidth = codedWidth,
                    codedHeight = codedHeight,
                    rotationDegrees = rotation,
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

    private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default
}
