package com.cutline.app.export

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import android.media.metrics.LogSessionId
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.AudioEncoderSettings
import androidx.media3.transformer.Codec
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.VideoEncoderSettings
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.cutline.core.compress.CompressPlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Compressor export worker (Phase 9). Re-encodes one video at a planned
 * bitrate/resolution into `<base>_compressed.mp4` in
 * `Movies/Cutline/<base>/` via the shared Exact pipeline
 * ([ExactTransformerExporter.exportMerged]) with a requested-bitrate
 * [DefaultEncoderFactory] (VBR) — see `research/compressor-oss-audit.md`.
 *
 * The worker re-probes and re-plans from the same [CompressPlanner] the
 * screen uses, so the estimate the user saw and the request handed to the
 * hardware encoder agree. The encoder factory may still clamp or spend
 * differently (that is documented Media3/Qualcomm behaviour), so the
 * result reports the honest before → after byte delta and the screen
 * warns when the output is not smaller. The original is never touched.
 */
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class)
class CompressExportWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    companion object {
        const val KEY_URI = "uri"
        const val KEY_NAME = "name"
        const val KEY_DURATION_MS = "duration_ms"
        const val KEY_MODE = "mode"
        const val KEY_QUALITY = "quality"
        const val KEY_TARGET_MB = "target_mb"
        const val KEY_CAP = "cap"

        const val MODE_QUALITY = "quality"
        const val MODE_TARGET_SIZE = "target_size"

        const val KEY_PROGRESS = "progress"
        const val KEY_FIRST_URI = "first_uri"
        const val KEY_SAVE_PATH = "save_path"
        const val KEY_BEFORE_BYTES = "before_bytes"
        const val KEY_AFTER_BYTES = "after_bytes"
        const val KEY_OUT_W = "out_w"
        const val KEY_OUT_H = "out_h"
        const val KEY_ENCODER_NAME = "encoder_name"
        const val KEY_REQUESTED_KBPS = "requested_kbps"
        const val KEY_ACTUAL_KBPS = "actual_kbps"
        const val KEY_DIAGNOSTIC = "diagnostic"

        private const val TAG = "CompressExportWorker"
        const val KEY_ERROR = "error"

        const val NOTIFICATION_ID = 4219
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val uriString = inputData.getString(KEY_URI)
        val displayName = inputData.getString(KEY_NAME) ?: "video"
        val fallbackDurationMs = inputData.getLong(KEY_DURATION_MS, 0L)
        val mode = if (inputData.getString(KEY_MODE) == MODE_TARGET_SIZE) {
            CompressPlanner.Mode.TARGET_SIZE
        } else {
            CompressPlanner.Mode.QUALITY
        }
        val quality = when (inputData.getString(KEY_QUALITY)) {
            "small" -> CompressPlanner.QualityPreset.SMALL
            "high" -> CompressPlanner.QualityPreset.HIGH
            else -> CompressPlanner.QualityPreset.BALANCED
        }
        val targetMb = inputData.getFloat(KEY_TARGET_MB, 25f).toDouble()
        val cap = when (inputData.getString(KEY_CAP)) {
            "p1080" -> CompressPlanner.ResolutionCap.P1080
            "p720" -> CompressPlanner.ResolutionCap.P720
            "p480" -> CompressPlanner.ResolutionCap.P480
            else -> CompressPlanner.ResolutionCap.ORIGINAL
        }
        if (uriString.isNullOrBlank()) {
            return@withContext Result.failure(
                workDataOf(KEY_ERROR to "No video was selected")
            )
        }
        val uri = Uri.parse(uriString)

        val tempDir = File(applicationContext.cacheDir, "compress_export_$id")

        try {
            val probed = probeSource(uri, fallbackDurationMs)
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "That video couldn't be read — pick another one")
                )

            val facts = CompressPlanner.SourceFacts(
                durationMs = probed.durationMs,
                fileSizeBytes = probed.fileSizeBytes,
                displayWidth = probed.displayWidth,
                displayHeight = probed.displayHeight,
                hasAudio = probed.hasAudio
            )
            val problems = CompressPlanner.validate(mode, facts)
            if (problems.isNotEmpty()) {
                return@withContext Result.failure(workDataOf(KEY_ERROR to problems.first()))
            }
            val plan = CompressPlanner.plan(mode, quality, targetMb, cap, facts)
                ?: return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Could not plan this compression — try Target Size mode")
                )
            if (plan.alreadySmaller && !plan.resolutionCapped) {
                // Re-encoding a file that already fits the target can only
                // make it bigger (encoder overhead) — refuse cleanly.
                val targetLabel = if (targetMb % 1.0 == 0.0) {
                    "${targetMb.toInt()} MB"
                } else {
                    "$targetMb MB"
                }
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to "This video (${CompressPlanner.formatBytes(probed.fileSizeBytes)}) " +
                            "is already smaller than your $targetLabel target — nothing to save. " +
                            "Lower the target size or add a resolution cap."
                    )
                )
            }

            val itemBuilder = EditedMediaItem.Builder(
                MediaItem.Builder().setUri(uri).build()
            )
            // ALWAYS pin the planned size via Presentation — even when it
            // equals the source size. The earlier same-size shortcut (no
            // effect at all) made the item eligible for Media3's
            // mux/transmux optimisation, which never consults the encoder
            // factory: the requested bitrate was silently ignored and two
            // different settings produced byte-identical outputs on the
            // Oppo A96. The GL pass is the price of a guaranteed re-encode.
            val presentation = Presentation.createForWidthAndHeight(
                plan.outputWidth,
                plan.outputHeight,
                Presentation.LAYOUT_SCALE_TO_FIT
            )
            itemBuilder.setEffects(Effects(emptyList(), listOf(presentation)))
            val item = itemBuilder.build()

            // Target-size mode requests CBR: a size target is a hard
            // budget, and VBR overshoot on Qualcomm encoders breaks it
            // (LightCompressor uses CBR for the same reason). Quality
            // presets keep VBR so easy scenes spend fewer bits.
            val bitrateMode = if (mode == CompressPlanner.Mode.TARGET_SIZE) {
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
            } else {
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
            }
            var diagnostics = EncoderDiagnostics()
            var attemptVideoBps = plan.videoBitrateBps
            fun buildFactory(videoBps: Int, capture: EncoderDiagnostics): Codec.EncoderFactory {
                val delegateFactory = DefaultEncoderFactory.Builder(applicationContext)
                    .setRequestedVideoEncoderSettings(
                        VideoEncoderSettings.Builder()
                            .setBitrate(videoBps)
                            .setBitrateMode(bitrateMode)
                            .build()
                    )
                    .setRequestedAudioEncoderSettings(
                        AudioEncoderSettings.Builder()
                            .setBitrate(plan.audioBitrateBps)
                            .build()
                    )
                    .build()
                return DiagnosticEncoderFactory(delegateFactory, capture)
            }
            var factory = buildFactory(attemptVideoBps, diagnostics)

            setForeground(
                ForegroundInfo(
                    NOTIFICATION_ID,
                    ClipExportSupport.progressNotification(
                        applicationContext, "Compressing…", 0
                    )
                )
            )

            tempDir.mkdirs()
            val baseName = SplitPlanner.sanitizeBaseName(displayName)
            val outputName = CompressPlanner.outputFileName(displayName)
            var tempFile = File(tempDir, outputName)

            var lastAnnounced = -1
            val completed = ExactTransformerExporter(applicationContext).exportMerged(
                items = listOf(item),
                includeAudio = probed.hasAudio,
                totalDurationMs = probed.durationMs,
                outputFile = tempFile,
                onProgress = { permille ->
                    if (permille - lastAnnounced >= 10 || permille >= 1000) {
                        lastAnnounced = permille
                        setProgress(workDataOf(KEY_PROGRESS to permille))
                        setForeground(
                            ForegroundInfo(
                                NOTIFICATION_ID,
                                ClipExportSupport.progressNotification(
                                    applicationContext, "Compressing…", permille
                                )
                            )
                        )
                    }
                },
                isCancelled = { isStopped },
                errorMessage = "Compression failed — the video may use an unsupported codec",
                stallMessage = "Compression stalled — the video may use variable frame rate.",
                encoderFactory = factory,
                trimOptimizationEnabled = false
            )
            if (!completed || isStopped) {
                return@withContext Result.success() // cancelled — temps cleaned in finally
            }

            // Overshoot retry (one): some hardware encoders spend well above
            // the requested bitrate even in CBR (observed on Snapdragon 680:
            // ~680 kbps actual for a 459 kbps request). When the first
            // attempt misses the size budget, scale the request by the
            // measured overshoot and encode once more instead of failing
            // or publishing an oversized "compressed" file.
            val firstBytes = tempFile.length()
            val targetBytes = if (mode == CompressPlanner.Mode.TARGET_SIZE) {
                (targetMb * 1_000_000.0).toLong()
            } else {
                0L
            }
            val overshootsTarget = targetBytes > 0L && firstBytes > targetBytes * 102 / 100
            val notSmaller = probed.fileSizeBytes > 0L && firstBytes >= probed.fileSizeBytes
            if (firstBytes > 0L && (overshootsTarget || notSmaller) && !isStopped) {
                val desiredBytes = when {
                    targetBytes > 0L -> targetBytes
                    probed.fileSizeBytes > 0L -> probed.fileSizeBytes * 9 / 10
                    else -> firstBytes * 4 / 5
                }
                val scale = (desiredBytes.toDouble() / firstBytes.toDouble())
                    .coerceIn(0.10, 0.95)
                val correctedBps = (attemptVideoBps * scale).toInt()
                    .coerceIn(CompressPlanner.MIN_VIDEO_BITRATE_BPS, attemptVideoBps)
                val retryBps = if (correctedBps < attemptVideoBps) {
                    correctedBps
                } else {
                    maxOf(CompressPlanner.MIN_VIDEO_BITRATE_BPS, attemptVideoBps / 2)
                }
                Log.i(
                    TAG,
                    "compress overshoot: first=$firstBytes bytes, retrying at " +
                        "$retryBps bps (was $attemptVideoBps)"
                )
                val retryDiagnostics = EncoderDiagnostics()
                val retryFile = File(tempDir, "retry_$outputName")
                val retryCompleted = try {
                    ExactTransformerExporter(applicationContext).exportMerged(
                        items = listOf(item),
                        includeAudio = probed.hasAudio,
                        totalDurationMs = probed.durationMs,
                        outputFile = retryFile,
                        onProgress = { permille ->
                            if (permille - lastAnnounced >= 10 || permille >= 1000) {
                                lastAnnounced = permille
                                setProgress(workDataOf(KEY_PROGRESS to permille))
                            }
                        },
                        isCancelled = { isStopped },
                        errorMessage = "Compression failed — the video may use an unsupported codec",
                        stallMessage = "Compression stalled — the video may use variable frame rate.",
                        encoderFactory = buildFactory(retryBps, retryDiagnostics),
                        trimOptimizationEnabled = false
                    )
                } catch (_: Exception) {
                    false // keep the first attempt's file + diagnostics
                }
                if (retryCompleted && !isStopped && retryFile.length() > 0L) {
                    attemptVideoBps = retryBps
                    diagnostics = retryDiagnostics
                    tempFile = retryFile
                }
            }
            if (isStopped) {
                return@withContext Result.success() // cancelled during retry
            }

            if (!ClipExportSupport.probeClip(tempFile, probed.durationMs)) {
                return@withContext Result.failure(
                    workDataOf(KEY_ERROR to "Validation failed — nothing was published")
                )
            }
            val afterBytes = tempFile.length()
            // Beta diagnostics: which encoder actually ran, what we asked
            // for, and what the finished file really carries. Media3 may
            // clamp/ignore requested settings per-encoder, so the request
            // is verified here instead of being assumed (Oppo A96 check).
            val requestedKbps = attemptVideoBps / 1000
            val actualTotalBps = if (probed.durationMs > 0L) {
                afterBytes * 8000L / probed.durationMs
            } else {
                0L
            }
            val actualVideoBps = (actualTotalBps - plan.audioBitrateBps).coerceAtLeast(0L)
            val actualKbps = actualVideoBps / 1000L
            val encoderName = diagnostics.videoCodecName ?: "unknown"
            val diagnostic = "Encoder $encoderName \u00b7 requested ~$requestedKbps kbps " +
                "\u00b7 actual ~$actualKbps kbps"
            Log.i(
                TAG,
                "compress done: $diagnostic (mode=$mode, formatBitrate=" +
                    "${diagnostics.videoFormatBitrateBps}bps, " +
                    "${probed.fileSizeBytes} -> $afterBytes bytes)"
            )
            if (probed.fileSizeBytes > 0L && afterBytes >= probed.fileSizeBytes) {
                // Honesty gate: a "compressed" file that is not smaller is
                // never published as a success.
                return@withContext Result.failure(
                    workDataOf(
                        KEY_ERROR to "Result (${CompressPlanner.formatBytes(afterBytes)}) " +
                            "is not smaller than your original " +
                            "(${CompressPlanner.formatBytes(probed.fileSizeBytes)}) — " +
                            "nothing was saved. Try Small quality or a lower target size. " +
                            "$diagnostic.",
                        KEY_BEFORE_BYTES to probed.fileSizeBytes,
                        KEY_AFTER_BYTES to afterBytes,
                        KEY_ENCODER_NAME to encoderName,
                        KEY_REQUESTED_KBPS to requestedKbps,
                        KEY_ACTUAL_KBPS to actualKbps,
                        KEY_DIAGNOSTIC to diagnostic
                    )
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
                    KEY_BEFORE_BYTES to probed.fileSizeBytes,
                    KEY_AFTER_BYTES to afterBytes,
                    KEY_OUT_W to plan.outputWidth,
                    KEY_OUT_H to plan.outputHeight,
                    KEY_ENCODER_NAME to encoderName,
                    KEY_REQUESTED_KBPS to requestedKbps,
                    KEY_ACTUAL_KBPS to actualKbps,
                    KEY_DIAGNOSTIC to diagnostic,
                    KEY_PROGRESS to 1000
                )
            )
        } catch (e: ExactExportException) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: "Compression failed")))
        } catch (e: Exception) {
            if (isStopped) return@withContext Result.success()
            Result.failure(workDataOf(KEY_ERROR to (e.message ?: e.javaClass.simpleName)))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    private data class ProbedSource(
        val durationMs: Long,
        val displayWidth: Int,
        val displayHeight: Int,
        val hasAudio: Boolean,
        val fileSizeBytes: Long
    )

    /**
     * Probes the source: effective duration (shortest A/V track, falling
     * back to the UI-reported duration), display dims (coded dims swapped
     * by a 90/270° rotation), audio presence, and the container size.
     * Null when unreadable or video-less.
     */
    private fun probeSource(uri: Uri, fallbackDurationMs: Long): ProbedSource? {
        var extractor: MediaExtractor? = null
        var pfd: android.os.ParcelFileDescriptor? = null
        return try {
            pfd = applicationContext.contentResolver.openFileDescriptor(uri, "r") ?: return null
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
                val swapped = rotation == 90 || rotation == 270
                ProbedSource(
                    durationMs = SplitPlanner.shortestTrackMs(videoMs, audioDurationMs),
                    displayWidth = if (swapped) codedHeight else codedWidth,
                    displayHeight = if (swapped) codedWidth else codedHeight,
                    hasAudio = hasAudio,
                    fileSizeBytes = querySizeBytes(uri)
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

    /** Container size via the SIZE column, then the asset descriptor; -1 when unknown. */
    private fun querySizeBytes(uri: Uri): Long {
        try {
            applicationContext.contentResolver.query(
                uri, arrayOf(OpenableColumns.SIZE), null, null, null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) return cursor.getLong(idx)
                }
            }
        } catch (_: Exception) {
        }
        return try {
            applicationContext.contentResolver.openAssetFileDescriptor(uri, "r")
                ?.use { it.length } ?: -1L
        } catch (_: Exception) {
            -1L
        }
    }

    private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
        if (containsKey(key)) getInteger(key) else default

    private fun MediaFormat.getLongOrNull(key: String): Long? =
        if (containsKey(key)) getLong(key) else null
}

/** Captured encoder facts for the beta diagnostic line (see worker). */
private class EncoderDiagnostics {
    @Volatile var videoCodecName: String? = null
    @Volatile var audioCodecName: String? = null
    @Volatile var videoFormatBitrateBps: Int = 0
    @Volatile var audioFormatBitrateBps: Int = 0
}

/**
 * Observation-only [Codec.EncoderFactory] wrapper: delegates every call to
 * Media3's [DefaultEncoderFactory] (which owns encoder selection, bitrate
 * clamping and fallback) and records which codec was actually picked and
 * which format bitrate it was configured with. The wrapper changes no
 * behaviour — it exists so the requested-settings contract can be verified
 * on real hardware instead of assumed.
 */
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class, ExperimentalApi::class)
private class DiagnosticEncoderFactory(
    private val delegate: Codec.EncoderFactory,
    private val diagnostics: EncoderDiagnostics
) : Codec.EncoderFactory {

    override fun createForVideoEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec {
        val codec = delegate.createForVideoEncoding(format, logSessionId)
        diagnostics.videoCodecName = runCatching { codec.name }.getOrNull()
        diagnostics.videoFormatBitrateBps = format.averageBitrate
        return codec
    }

    override fun createForAudioEncoding(
        format: Format,
        logSessionId: LogSessionId?
    ): Codec {
        val codec = delegate.createForAudioEncoding(format, logSessionId)
        diagnostics.audioCodecName = runCatching { codec.name }.getOrNull()
        diagnostics.audioFormatBitrateBps = format.bitrate
        return codec
    }

    // CRITICAL delegation (on-device regression, Oppo A96): the interface
    // defaults for these three methods return "no encoding needed" /
    // "supported", which makes Transformer take a mux/transmux shortcut
    // and NEVER call createForVideoEncoding — requested bitrate ignored,
    // codec name stays "unknown", output ≈ original size. The delegate's
    // answers (needs encoding when settings are non-default) must be
    // forwarded verbatim.
    override fun videoNeedsEncoding(): Boolean = delegate.videoNeedsEncoding()

    override fun audioNeedsEncoding(): Boolean = delegate.audioNeedsEncoding()

    override fun isVideoFormatSupported(format: Format): Boolean =
        delegate.isVideoFormatSupported(format)
}
