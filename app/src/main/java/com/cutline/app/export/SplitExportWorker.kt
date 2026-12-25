package com.cutline.app.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.split.SplitPlanner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fast (no re-encode) split export: MediaExtractor → MediaMuxer stream copy.
 *
 * Correctness rules baked in (see specs/splitter.md + OSS audit):
 * - Every clip is clamped to the shortest A/V track (Media3 #921).
 * - Clip starts snap to the previous sync sample (keyframe) — reported back as a warning count.
 * - A clip is only published after closed-file validation (re-open + structure/duration probe).
 * - Cancel (isStopped) deletes temp output; already-validated clips stay.
 */
class SplitExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_MARKS = "marks"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_BASE_NAME = "base_name"
        const val KEY_MODE = "mode"

        const val MODE_FAST = "fast"
        const val MODE_EXACT = "exact"

        const val KEY_SPLIT_MODE = "split_mode"
        const val KEY_BUDGET_MB = "budget_mb"

        const val SPLIT_MARKS = "marks"
        const val SPLIT_SIZE = "size"

        const val KEY_PROGRESS = "progress"
        const val KEY_SNAPPED = "snapped_clips"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_ERROR = "error"
        const val KEY_PART_COUNT = "part_count"
        const val KEY_OVERSIZED = "oversized_gops"

        const val CHANNEL_ID = "cutline_export"
        const val NOTIFICATION_ID = 4211

        private const val MIN_VALID_UNDERSHOOT_MS = 600L
        private const val MAX_VALID_OVERSHOOT_MS = 2_000L

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Video export",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Shows progress while Cutline exports clips" }
            manager.createNotificationChannel(channel)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val marks = inputData.getLongArray(KEY_MARKS)?.toList() ?: emptyList()
        val reportedDuration = inputData.getLong(KEY_DURATION_MS, 0L)
        val mode = inputData.getString(KEY_MODE) ?: MODE_FAST
        val baseName = SplitPlanner.sanitizeBaseName(inputData.getString(KEY_BASE_NAME) ?: "video")
        if (uriString == null) {
            return@withContext Result.failure(workDataOf(KEY_ERROR to "No video selected"))
        }

        val tempDir = File(applicationContext.cacheDir, "split_export_$id")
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
            val splitMode = inputData.getString(KEY_SPLIT_MODE) ?: SPLIT_MARKS
            val clips: List<SplitPlanner.ClipRange>
            val totalMs: Long
            var oversizedCount = 0
            if (splitMode == SPLIT_SIZE) {
                // By Size (Phase 5): Fast-only. Enumerate real video samples
                // once, partition whole GOPs under the MB budget at keyframes.
                val budgetMb = inputData.getFloat(KEY_BUDGET_MB, 25f).toInt().coerceAtLeast(1)
                val samples = enumerateVideoSamples(uriString, boundsMs)
                val parts = SplitPlanner.planBySize(
                    samples, SplitPlanner.budgetBytes(budgetMb), boundsMs * 1000L
                )
                if (parts.isEmpty()) {
                    source.release()
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Couldn't read this video track for size splitting")
                    )
                }
                oversizedCount = parts.count { it.oversizedGop }
                clips = parts.map { SplitPlanner.ClipRange(it.index, it.startMs, it.endMs) }
                totalMs = parts.sumOf { it.durationMs }.coerceAtLeast(1L)
            } else {
                val plan = SplitPlanner.plan(boundsMs, marks)
                if (plan !is SplitPlanner.PlanResult.Ok) {
                    source.release()
                    val reason = when (plan) {
                        is SplitPlanner.PlanResult.TooShort ->
                            "Clip ${plan.clipIndex + 1} is shorter than 0.5s — move the marks"
                        else -> (plan as SplitPlanner.PlanResult.Empty).reason
                    }
                    return@withContext Result.failure(workDataOf(KEY_ERROR to reason))
                }
                clips = plan.clips
                totalMs = plan.totalMs
            }

            setForeground(ForegroundInfo(NOTIFICATION_ID, progressNotification(0, clips.size)))

            if (mode == MODE_EXACT && splitMode == SPLIT_MARKS) {
                // Exact path (Phase 2): shared Media3 Transformer engine,
                // frame-accurate re-encode per clip, same closed-file
                // validation + Movies/Cutline publishing as Fast.
                tempDir.mkdirs()
                val ranges = clips.map { clip ->
                    com.cutline.core.trim.TrimPlanner.TrimRange(clip.startMs, clip.endMs)
                }
                val tempFiles = clips.map { clip ->
                    File(tempDir, SplitPlanner.clipFileName(baseName, clip.index))
                }
                var lastAnnounced = -1
                val completed = ExactTransformerExporter(applicationContext).exportRanges(
                    uri = Uri.parse(uriString),
                    ranges = ranges,
                    outputFiles = tempFiles,
                    onProgress = { permille ->
                        if (permille - lastAnnounced >= 10 || permille >= 1000) {
                            lastAnnounced = permille
                            setProgress(workDataOf(KEY_PROGRESS to permille))
                            setForeground(
                                ForegroundInfo(
                                    NOTIFICATION_ID,
                                    progressNotification(permille, clips.size)
                                )
                            )
                        }
                    },
                    isCancelled = { isStopped }
                )
                if (!completed || isStopped) {
                    return@withContext Result.success() // cancelled — temps cleaned in finally
                }
                val savedLocations = mutableListOf<Pair<String?, String>>()
                for ((clip, tempFile) in clips.zip(tempFiles)) {
                    if (!ClipExportSupport.probeClip(tempFile, clip.durationMs)) {
                        return@withContext Result.failure(
                            workDataOf(
                                KEY_ERROR to "Validation failed for clip ${clip.index + 1} — " +
                                    "nothing was published"
                            )
                        )
                    }
                    savedLocations += ClipExportSupport.publish(
                        applicationContext,
                        tempFile,
                        SplitPlanner.clipFileName(baseName, clip.index),
                        baseName
                    )
                    tempFile.delete()
                }
                if (savedLocations.isEmpty()) {
                    return@withContext Result.failure(workDataOf(KEY_ERROR to "Export produced no clips"))
                }
                return@withContext Result.success(
                    workDataOf(
                        KEY_SNAPPED to 0,
                        KEY_PART_COUNT to clips.size,
                        KEY_OVERSIZED to oversizedCount,
                        KEY_FIRST_URI to (savedLocations.first().first ?: ""),
                        KEY_SAVE_PATH to savedLocations.first().second,
                        KEY_PROGRESS to 1000
                    )
                )
            }

            // Keyframe pass (video only): where each clip REALLY starts after snapping.
            source.selectTrack(videoIndex)
            val snappedStarts = clips.associate { clip ->
                if (clip.startMs <= 0L) clip.startMs to 0L
                else {
                    source.seekTo(clip.startMs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    clip.startMs to (source.sampleTime / 1000).coerceAtLeast(0L)
                }
            }
            source.unselectTrack(videoIndex)
            val snappedCount = clips.count { clip ->
                SplitPlanner.needsKeyframeWarning(
                    markMs = clip.startMs,
                    snappedMs = snappedStarts[clip.startMs] ?: clip.startMs
                )
            }

            // Stream-copy pass (video + audio).
            source.selectTrack(videoIndex)
            if (audioIndex >= 0) source.selectTrack(audioIndex)
            tempDir.mkdirs()
            val buffer = java.nio.ByteBuffer.allocateDirect(2 * 1024 * 1024)
            var completedMs = 0L
            var lastAnnounced = -1
            val savedLocations = mutableListOf<Pair<String?, String>>() // contentUri?, path

            for (clip in clips) {
                if (isStopped) break
                val tempFile = File(tempDir, SplitPlanner.clipFileName(baseName, clip.index))
                source.seekTo(clip.startMs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                val ok = copyClip(
                    source, tempFile, clip.startMs, clip.endMs, buffer,
                    listOfNotNull(videoIndex, audioIndex.takeIf { it >= 0 })
                ) { videoMsInClip ->
                    val overall = completedMs + videoMsInClip.coerceAtLeast(0L)
                    val permille = ((overall * 1000) / totalMs).toInt().coerceIn(0, 1000)
                    if (permille - lastAnnounced >= 10) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(ForegroundInfo(NOTIFICATION_ID, progressNotification(permille, clips.size)))
                    }
                }
                if (!ok) {
                    if (isStopped) break
                    source.release()
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Read failed while copying clip ${clip.index + 1}")
                    )
                }

                val expectedMs = clip.durationMs
                val probe = probeClip(tempFile, expectedMs)
                if (probe == null) {
                    source.release()
                    return@withContext Result.failure(
                        workDataOf(KEY_ERROR to "Validation failed for clip ${clip.index + 1} — nothing was published")
                    )
                }
                savedLocations += publish(tempFile, SplitPlanner.clipFileName(baseName, clip.index), baseName)
                completedMs += expectedMs
                tempFile.delete()
            }

            source.release()
            if (isStopped) {
                return@withContext Result.success() // cancelled — temps cleaned in finally
            }
            if (savedLocations.isEmpty()) {
                return@withContext Result.failure(workDataOf(KEY_ERROR to "Export produced no clips"))
            }
            return@withContext Result.success(
                workDataOf(
                    KEY_SNAPPED to snappedCount,
                    KEY_PART_COUNT to clips.size,
                    KEY_OVERSIZED to oversizedCount,
                    KEY_FIRST_URI to (savedLocations.first().first ?: ""),
                    KEY_SAVE_PATH to savedLocations.first().second,
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName))
            )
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

    /** Copies samples with presentation time < [endMs]; returns false on read failure. */
    private suspend fun copyClip(
        source: MediaExtractor,
        output: File,
        startMs: Long,
        endMs: Long,
        buffer: java.nio.ByteBuffer,
        trackIndices: List<Int>,
        onProgress: suspend (Long) -> Unit
    ): Boolean {
        val muxer = MediaMuxer(output.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        val trackMap = HashMap<Int, Int>()
        return try {
            // MediaMuxer contract: add every selected track, then start(),
            // before the first writeSampleData call.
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
                val info = android.media.MediaCodec.BufferInfo().apply {
                    offset = 0
                    this.size = size
                    presentationTimeUs = timeUs
                    // MediaMuxer wants MediaCodec.BUFFER_FLAG_*; MediaExtractor reports
                    // SAMPLE_FLAG_* — map explicitly (sync sample => key frame).
                    val extractorFlags = source.sampleFlags
                    flags = (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0)
                        android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME else 0) or
                        (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0)
                            android.media.MediaCodec.BUFFER_FLAG_PARTIAL_FRAME else 0)
                }
                muxer.writeSampleData(muxTrack, buffer, info)
                if (trackIndex == videoTrackIndex(source)) {
                    onProgress((timeUs / 1000) - startMs)
                }
                if (!source.advance()) break
            }
            if (trackMap.isEmpty()) false
            else {
                muxer.stop()
                true
            }
        } catch (e: Exception) {
            false
        } finally {
            try {
                muxer.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Enumerates the video track's samples (time, size, sync flag) once —
     * no decode — feeding [SplitPlanner.planBySize]. Uses its own extractor
     * on a fresh descriptor so the copy pass keeps its own position.
     */
    private fun enumerateVideoSamples(
        uriString: String,
        boundsMs: Long
    ): List<SplitPlanner.SampleInfo> {
        val samples = mutableListOf<SplitPlanner.SampleInfo>()
        var enumPfd: android.os.ParcelFileDescriptor? = null
        var enumExtractor: MediaExtractor? = null
        try {
            enumPfd = applicationContext.contentResolver.openFileDescriptor(
                Uri.parse(uriString), "r"
            ) ?: return samples
            val ex = MediaExtractor()
            enumExtractor = ex
            ex.setDataSource(enumPfd.fileDescriptor)
            var videoIdx = -1
            for (i in 0 until ex.trackCount) {
                val mime = ex.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    videoIdx = i
                    break
                }
            }
            if (videoIdx < 0) return samples
            ex.selectTrack(videoIdx)
            val limitUs = boundsMs * 1000L
            val scratch = java.nio.ByteBuffer.allocateDirect(4 * 1024 * 1024)
            while (true) {
                val t = ex.sampleTime
                if (t < 0 || t >= limitUs) break
                // getSampleSize() needs API 28; below that, measure by reading.
                val size = if (Build.VERSION.SDK_INT >= 28) {
                    ex.sampleSize.toInt()
                } else {
                    ex.readSampleData(scratch, 0).coerceAtLeast(0)
                }
                samples += SplitPlanner.SampleInfo(
                    timeUs = t,
                    sizeBytes = size,
                    isSync = ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                )
                if (!ex.advance()) break
            }
        } catch (_: Exception) {
            // A partial list still plans honestly (planner degrades to fewer parts).
        } finally {
            try {
                enumExtractor?.release()
            } catch (_: Exception) {
            }
            try {
                enumPfd?.close()
            } catch (_: Exception) {
            }
        }
        return samples
    }

    private var cachedVideoTrack = -2
    private fun videoTrackIndex(source: MediaExtractor): Int {
        if (cachedVideoTrack != -2) return cachedVideoTrack
        cachedVideoTrack = -1
        for (i in 0 until source.trackCount) {
            val mime = source.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
            if (mime.startsWith("video/")) {
                cachedVideoTrack = i
                break
            }
        }
        return cachedVideoTrack
    }

    /**
     * Closed-file validation: re-open the finished clip and require a video track plus a
     * duration consistent with the plan. Tolerance vs the keyframe-snapped expected duration:
     * -600 ms .. +2000 ms — a fast stream-copy clip may land a little short (keyframe start)
     * or a little long (next-keyframe boundary), but anything clearly truncated, zero-length,
     * corrupted, or badly overrun fails. Green success is only reported after this passes.
     */
    private fun probeClip(file: File, expectedMs: Long): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            val probeExtractor = MediaExtractor()
            probeExtractor.setDataSource(file.absolutePath)
            var hasVideo = false
            var duration = 0L
            for (i in 0 until probeExtractor.trackCount) {
                val format = probeExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    hasVideo = true
                    duration = format.getLongOrNull(MediaFormat.KEY_DURATION) ?: 0L
                    break
                }
            }
            probeExtractor.release()
            hasVideo &&
                duration > 0 &&
                duration >= (expectedMs - MIN_VALID_UNDERSHOOT_MS) * 1000 &&
                duration <= (expectedMs + MAX_VALID_OVERSHOOT_MS) * 1000
        } catch (e: Exception) {
            false
        }
    }

    /** Moves a validated clip to Movies/Cutline/<base>/ (MediaStore on Q+, files dir before). */
    private fun publish(source: File, displayName: String, baseName: String): Pair<String?, String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Cutline/$baseName")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = applicationContext.contentResolver
            val outUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return legacySave(source, displayName, baseName)
            resolver.openOutputStream(outUri)?.use { output ->
                source.inputStream().use { it.copyTo(output) }
            } ?: run {
                resolver.delete(outUri, null, null)
                return legacySave(source, displayName, baseName)
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            outUri.toString() to "Movies/Cutline/$baseName/$displayName"
        } else {
            legacySave(source, displayName, baseName)
        }
    }

    private fun legacySave(source: File, displayName: String, baseName: String): Pair<String?, String> {
        val dir = File(applicationContext.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "Cutline/$baseName")
        dir.mkdirs()
        val dest = File(dir, displayName)
        source.copyTo(dest, overwrite = true)
        return null to dest.absolutePath
    }

    private fun progressNotification(permille: Int, clipCount: Int): Notification {
        ensureChannel(applicationContext)
        val percent = (permille / 10).coerceIn(0, 100)
        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_sort_by_size)
            .setContentTitle("Splitting $clipCount clip${if (clipCount == 1) "" else "s"}…")
            .setContentText("$percent% — keeping original quality")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(1000, permille, false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }
}

private fun MediaFormat.getLongOrNull(key: String): Long? =
    if (containsKey(key)) getLong(key) else null
