package com.cutline.app.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.split.SampleBufferSizing
import com.cutline.core.split.TimestampRebaser
import com.cutline.core.split.SplitPlanner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fast (no re-encode) split export: MediaExtractor → MediaMuxer stream copy.
 *
 * Correctness rules baked in (see specs/splitter.md + OSS audit):
 * - Every clip is clamped to the shortest A/V track (Media3 #921).
 * - Fast mode reads the file ONCE sequentially; each clip rolls over at the
 *   first sync sample (keyframe) at/after its planned boundary — the
 *   distance from the mark to the previous keyframe is reported back as a
 *   warning count. Sub-GOP planned clips merge honestly (actual count wins).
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
        const val KEY_NAMES = "names"
        const val KEY_URIS = "uris"
        const val KEY_FOLDERS = "folders"
        const val KEY_ERROR = "error"
        const val KEY_PART_COUNT = "part_count"
        const val KEY_OVERSIZED = "oversized_gops"
        const val KEY_DROPPED_SAMPLES = "dropped_samples"

        // Unreadable samples are dropped (and counted) instead of aborting
        // the whole export; this ceiling keeps a truly broken file honest.
        private const val MAX_DROPPED_SAMPLES = 60

        const val CHANNEL_ID = "cutline_export"
        const val NOTIFICATION_ID = 4211

        private const val TAG = "SplitExportWorker"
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
            var largestSampleBytes = 0
            val clips: List<SplitPlanner.ClipRange>
            val totalMs: Long
            var oversizedCount = 0
            if (splitMode == SPLIT_SIZE) {
                // By Size (Phase 5): Fast-only. Enumerate real video samples
                // once, partition whole GOPs under the MB budget at keyframes.
                val budgetMb = inputData.getFloat(KEY_BUDGET_MB, 25f).toInt().coerceAtLeast(1)
                val samples = enumerateVideoSamples(uriString, boundsMs)
                largestSampleBytes = samples.maxOfOrNull { it.sizeBytes } ?: 0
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
                    File(tempDir, SplitPlanner.clipFileName(baseName, clip.index, total = clips.size))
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
                        SplitPlanner.clipFileName(baseName, clip.index, total = clips.size),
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
                        KEY_DROPPED_SAMPLES to 0,
                        KEY_FIRST_URI to (savedLocations.first().first ?: ""),
                        KEY_SAVE_PATH to savedLocations.first().second,
                        KEY_NAMES to savedLocations.map { it.second.substringAfterLast('/') }.toTypedArray(),
                        KEY_URIS to savedLocations.map { it.first ?: "" }.toTypedArray(),
                        KEY_FOLDERS to savedLocations.map { it.second.substringBeforeLast('/') }.toTypedArray(),
                        KEY_PROGRESS to 1000
                    )
                )
            }

            // Stream-copy pass (video + audio): ONE sequential read over the
            // whole file (PR1 speed fix). The muxer rolls over to the next
            // clip at the first video keyframe at/after each planned
            // boundary — no per-clip extractor seeks (the old flow re-seeked
            // for every clip: 31 seeks ≈ a minute on Snapdragon 680 for a
            // 31-part By Size split). Each finished clip still gets the same
            // closed-file probe + publish as before, immediately at rollover.
            source.selectTrack(videoIndex)
            if (audioIndex >= 0) source.selectTrack(audioIndex)
            tempDir.mkdirs()
            val trackIndices = listOfNotNull(videoIndex, audioIndex.takeIf { it >= 0 })
            val trackMaxInputSize = trackIndices.maxOfOrNull { trackIndex ->
                val format = source.getTrackFormat(trackIndex)
                if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                    format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                } else {
                    0
                }
            } ?: 0
            var buffer = java.nio.ByteBuffer.allocateDirect(
                SampleBufferSizing.initialCapacity(largestSampleBytes, trackMaxInputSize)
            )
            val savedLocations = mutableListOf<Pair<String?, String>>()
            var snappedCount = 0
            var lastAnnounced = -1

            var clipPos = 0
            var muxer: MediaMuxer? = null
            var trackMap: Map<Int, Int> = emptyMap()
            var clipFile: File? = null
            var clipStartUs = 0L
            var samplesInClip = 0
            var lastSyncUs = 0L
            var failedClip = -1 // 1-based clip number on failure, -1 = none
            var failedValidation = false
            var failureDetail: String? = null
            var droppedSamples = 0
            val rebaser = TimestampRebaser(0L)

            fun openClip(pos: Int, startUs: Long): Boolean {
                val clip = clips[pos]
                val file = File(tempDir, SplitPlanner.clipFileName(baseName, clip.index, total = clips.size))
                val newMuxer = MediaMuxer(
                    file.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
                )
                val map = HashMap<Int, Int>()
                return try {
                    // MediaMuxer contract: add every selected track, then
                    // start(), before the first writeSampleData call.
                    for (trackIndex in trackIndices) {
                        map[trackIndex] = addTrackSafe(newMuxer, source.getTrackFormat(trackIndex))
                    }
                    newMuxer.start()
                    muxer = newMuxer
                    trackMap = map
                    clipFile = file
                    clipStartUs = startUs
                    samplesInClip = 0
                    rebaser.reset(startUs)
                    true
                } catch (e: Exception) {
                    val mimes = trackIndices.joinToString(",") { idx ->
                        source.getTrackFormat(idx).getString(MediaFormat.KEY_MIME) ?: "?"
                    }
                    failureDetail = "openClip(${pos + 1}) ${e.javaClass.simpleName}: " +
                        "${e.message ?: "no message"} (tracks=$mimes)"
                    Log.e(TAG, "Splitter openClip failed: $failureDetail", e)
                    try {
                        newMuxer.release()
                    } catch (_: Exception) {
                    }
                    false
                }
            }

            fun closeClip(endUs: Long): Boolean {
                val active = muxer ?: return true
                val file = clipFile ?: return true
                val expectedMs = ((endUs - clipStartUs) / 1000).coerceAtLeast(1L)
                try {
                    active.stop()
                } catch (_: Exception) {
                    // Validation below still decides; an empty muxer fails there.
                }
                try {
                    active.release()
                } catch (_: Exception) {
                }
                muxer = null
                if (!probeClip(file, expectedMs)) {
                    failureDetail = "probe failed for ${file.name} " +
                        "(bytes=${file.length()}, expected~${expectedMs}ms)"
                    Log.e(TAG, "Splitter $failureDetail")
                    return false
                }
                // Name by ACTUAL published order (identical to the plan index
                // unless a sub-GOP boundary merged two planned clips — see
                // the rollover loop), so part numbers never skip.
                val actualIndex = savedLocations.size
                savedLocations += publish(
                    file, SplitPlanner.clipFileName(baseName, actualIndex, total = clips.size), baseName
                )
                file.delete()
                clipFile = null
                return true
            }

            if (!openClip(0, 0L)) {
                failedClip = 1
            }
            while (failedClip < 0) {
                if (isStopped) break
                val trackIndex = source.sampleTrackIndex
                if (trackIndex < 0) break
                val timeUs = source.sampleTime
                if (timeUs < 0) {
                    // AAC priming / edit-list samples can carry negative
                    // timestamps at the head of a track. Skipping them is
                    // safe; aborting here killed clip 1 on some devices.
                    if (!source.advance()) break
                    continue
                }
                val isVideoSample = trackIndex == videoIndex
                if (isVideoSample &&
                    source.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                ) {
                    while (clipPos < clips.lastIndex &&
                        timeUs >= clips[clipPos].endMs * 1000L
                    ) {
                        if (samplesInClip == 0) {
                            // Boundary falls inside the current GOP (two marks
                            // closer than one keyframe interval): a sequential
                            // pass cannot start a clip here, so this planned
                            // clip merges into the current file. The published
                            // part count reports the honest actual number.
                            clipPos++
                            continue
                        }
                        if (splitMode == SPLIT_MARKS &&
                            SplitPlanner.needsKeyframeWarning(
                                clips[clipPos + 1].startMs, lastSyncUs / 1000
                            )
                        ) {
                            snappedCount++
                        }
                        if (!closeClip(timeUs)) {
                            failedClip = clipPos + 1
                            failedValidation = true
                            break
                        }
                        clipPos++
                        if (!openClip(clipPos, timeUs)) {
                            failedClip = clipPos + 1
                            break
                        }
                    }
                    if (failedClip >= 0) break
                    lastSyncUs = timeUs
                }
                val muxTrack = trackMap[trackIndex]
                if (muxTrack != null) {
                    // Pre-grow to the exact sample size when the platform
                    // reports it (API 28+), so a large IDR/keyframe never
                    // hits a too-small buffer mid-clip.
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val required = runCatching { source.sampleSize }.getOrDefault(0).toInt()
                        if (SampleBufferSizing.isTooSmall(buffer.capacity(), required)) {
                            val grown = SampleBufferSizing.grownCapacity(buffer.capacity(), required)
                            if (grown > buffer.capacity()) {
                                buffer = java.nio.ByteBuffer.allocateDirect(grown)
                            }
                        }
                    }
                    // Read one sample. buffer.clear() before EVERY read —
                    // without it the position creeps forward and the
                    // effective capacity shrinks until a read fails
                    // mid-clip (the Oppo clip-1 bug). A too-small report
                    // grows the buffer and retries the SAME sample; EOS
                    // (-1 with no current sample) ends the track cleanly.
                    var size = -1
                    var growAttempts = 0
                    while (true) {
                        buffer.clear()
                        try {
                            size = source.readSampleData(buffer, 0)
                        } catch (e: IllegalArgumentException) {
                            growAttempts++
                            val grown = SampleBufferSizing.grownCapacity(
                                buffer.capacity(), buffer.capacity() + 1
                            )
                            if (grown <= buffer.capacity() || growAttempts > 8) {
                                failedClip = clipPos + 1
                                failureDetail = "readSampleData ${e.javaClass.simpleName}: " +
                                    "${e.message ?: "buffer too small"} " +
                                    "(clip=${clipPos + 1}, track=$trackIndex, ptsUs=$timeUs, cap=${buffer.capacity()})"
                                Log.e(TAG, "Splitter copy failed: $failureDetail", e)
                                break
                            }
                            buffer = java.nio.ByteBuffer.allocateDirect(grown)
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
                                buffer = java.nio.ByteBuffer.allocateDirect(grown)
                                growAttempts++
                                continue
                            }
                        }
                        break
                    }
                    if (failedClip >= 0) break
                    if (size < 0) {
                        // The platform still cannot hand us this sample
                        // (after growth retries above). If the extractor is
                        // truly at EOS, advance() below ends the loop and the
                        // current clip closes cleanly; otherwise drop just
                        // this sample and keep copying instead of failing
                        // every remaining clip.
                        droppedSamples++
                        if (droppedSamples > MAX_DROPPED_SAMPLES) {
                            failedClip = clipPos + 1
                            failureDetail = "too many unreadable samples " +
                                "($droppedSamples dropped; last track=$trackIndex, " +
                                "ptsUs=$timeUs, cap=${buffer.capacity()})"
                            Log.e(TAG, "Splitter copy failed: $failureDetail")
                            break
                        }
                        if (!source.advance()) break
                        continue
                    }
                    val info = android.media.MediaCodec.BufferInfo().apply {
                        offset = 0
                        this.size = size
                        presentationTimeUs = rebaser.map(trackIndex, timeUs)
                        // MediaMuxer wants MediaCodec.BUFFER_FLAG_*; MediaExtractor
                        // reports SAMPLE_FLAG_* — map explicitly (sync => key frame).
                        val extractorFlags = source.sampleFlags
                        flags = (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0)
                            android.media.MediaCodec.BUFFER_FLAG_KEY_FRAME else 0) or
                            (if (extractorFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME != 0)
                                android.media.MediaCodec.BUFFER_FLAG_PARTIAL_FRAME else 0)
                    }
                    try {
                        muxer?.writeSampleData(muxTrack, buffer, info)
                    } catch (e: Exception) {
                        failedClip = clipPos + 1
                        failureDetail = "writeSampleData ${e.javaClass.simpleName}: " +
                            "${e.message ?: "no message"} " +
                            "(clip=${clipPos + 1}, track=$trackIndex, ptsUs=$timeUs, size=$size, cap=${buffer.capacity()})"
                        Log.e(TAG, "Splitter copy failed: $failureDetail", e)
                        break
                    }
                    samplesInClip++
                    if (isVideoSample) {
                        val overallMs = (timeUs / 1000).coerceIn(0, totalMs)
                        val permille = ((overallMs * 1000) / totalMs).toInt().coerceIn(0, 1000)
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
                    }
                }
                if (!source.advance()) break
            }

            if (failedClip < 0 && !isStopped) {
                if (!closeClip(boundsMs * 1000L)) {
                    failedClip = clipPos + 1
                    failedValidation = true
                }
            } else {
                // Cancelled or failed mid-write: abandon the partial clip's
                // muxer (temp cleanup in finally deletes its file); clips
                // already published stay published.
                try {
                    muxer?.stop()
                } catch (_: Exception) {
                }
                try {
                    muxer?.release()
                } catch (_: Exception) {
                }
                muxer = null
            }
            if (failedClip >= 0) {
                source.release()
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to if (failedValidation) {
                            "Validation failed for clip $failedClip — ${failureDetail ?: "closed-file probe"}"
                        } else {
                            "Read failed while copying clip $failedClip — ${failureDetail ?: "unknown error"}"
                        }
                    )
                )
            }

            if (droppedSamples > 0) {
                Log.w(TAG, "Splitter dropped $droppedSamples unreadable sample(s) during copy")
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
                    KEY_PART_COUNT to savedLocations.size,
                    KEY_OVERSIZED to oversizedCount,
                    KEY_DROPPED_SAMPLES to droppedSamples,
                    KEY_FIRST_URI to (savedLocations.first().first ?: ""),
                    KEY_SAVE_PATH to savedLocations.first().second,
                    KEY_NAMES to savedLocations.map { it.second.substringAfterLast('/') }.toTypedArray(),
                    KEY_URIS to savedLocations.map { it.first ?: "" }.toTypedArray(),
                    KEY_FOLDERS to savedLocations.map { it.second.substringBeforeLast('/') }.toTypedArray(),
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Splitter export failed", e)
            if (isStopped) return@withContext Result.success()
            return@withContext Result.failure(
                workDataOf(
                    KEY_ERROR to "${e.javaClass.simpleName}: ${e.message ?: "unknown error"}"
                )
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

    /**
     * Adds [format] to [newMuxer], retrying once with a whitelisted copy when
     * the extractor's raw format carries vendor keys this muxer rejects.
     * MediaMuxer only needs the codec-defining keys; the copy keeps exactly
     * those (mime, dims, frame rate, bitrate, profile/level, codec-private
     * data, audio layout, rotation, colour).
     */
    private fun addTrackSafe(newMuxer: MediaMuxer, format: MediaFormat): Int {
        return try {
            newMuxer.addTrack(format)
        } catch (_: Exception) {
            newMuxer.addTrack(muxerSafeFormat(format))
        }
    }

    private fun muxerSafeFormat(sourceFormat: MediaFormat): MediaFormat {
        val out = MediaFormat()
        fun has(key: String): Boolean = sourceFormat.containsKey(key)
        fun putString(key: String) {
            if (has(key)) runCatching { sourceFormat.getString(key) }
                .getOrNull()?.let { out.setString(key, it) }
        }
        fun putInt(key: String) {
            if (has(key)) runCatching { sourceFormat.getInteger(key) }
                .getOrNull()?.let { out.setInteger(key, it) }
        }
        fun putFloat(key: String) {
            if (has(key)) runCatching { sourceFormat.getFloat(key) }
                .getOrNull()?.let { out.setFloat(key, it) }
        }
        fun putBuffer(key: String) {
            if (has(key)) runCatching { sourceFormat.getByteBuffer(key) }
                .getOrNull()?.let { out.setByteBuffer(key, it) }
        }
        putString(MediaFormat.KEY_MIME)
        putInt(MediaFormat.KEY_WIDTH)
        putInt(MediaFormat.KEY_HEIGHT)
        putFloat(MediaFormat.KEY_FRAME_RATE)
        putInt(MediaFormat.KEY_BIT_RATE)
        putInt(MediaFormat.KEY_PROFILE)
        putInt(MediaFormat.KEY_LEVEL)
        putInt(MediaFormat.KEY_CHANNEL_COUNT)
        putInt(MediaFormat.KEY_SAMPLE_RATE)
        putInt(MediaFormat.KEY_ROTATION)
        putInt(MediaFormat.KEY_COLOR_STANDARD)
        putInt(MediaFormat.KEY_COLOR_TRANSFER)
        putInt(MediaFormat.KEY_COLOR_RANGE)
        putInt("aac-profile")
        putBuffer("csd-0")
        putBuffer("csd-1")
        putBuffer("csd-2")
        return out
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
                    scratch.clear()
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
    // PR2: legacy duplicated MediaStore publish removed — Fast path now
    // routes through ClipExportSupport.publish (same SAF-first logic as
    // every other tool, including the exact path below).
    private fun publish(source: File, displayName: String, baseName: String): Pair<String?, String> =
        ClipExportSupport.publish(applicationContext, source, displayName, baseName)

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
