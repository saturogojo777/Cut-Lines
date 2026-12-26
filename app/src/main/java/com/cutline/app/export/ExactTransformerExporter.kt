package com.cutline.app.export

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.HandlerThread
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Crop
import androidx.media3.effect.Presentation
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.Codec
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.cutline.core.trim.TrimPlanner.TrimRange
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.CoroutineContext

/**
 * Media3 Transformer (1.11.1) Exact exporter — frame-accurate re-encode.
 *
 * Threading (see research/trimmer-oss-audit.md §1): Transformer is bound to a
 * Looper via `Builder.setLooper(...)`; building it on a WorkManager thread
 * would silently fall back to the **main** Looper. We therefore run every
 * Transformer call (build/start/getProgress/cancel) on a dedicated
 * [HandlerThread] Looper and bridge its listener callbacks back into
 * coroutines. Progress is polled on that Looper every [POLL_MS]; a stall
 * watchdog cancels exports that stop making progress (androidx/media #3357
 * class of VFR stalls) instead of hanging forever.
 *
 * Trim mode: `experimentalSetTrimOptimizationEnabled(true)` (auto-fallback to
 * full re-encode when stitching fails). MP4 edit-list trimming stays OFF —
 * it throws IllegalStateException when its preconditions aren't met.
 */
// Lint's UnsafeOptInUsageError detector needs the suppression on each
// declaration that touches unstable APIs (class-level @OptIn alone is
// flagged) — same pattern as SplitterScreen's PlayerView usage.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalApi::class, UnstableApi::class)
class ExactTransformerExporter(private val context: Context) {

    /**
     * Exports each range in [ranges] to the matching file in [outputFiles]
     * (single-item compositions, sequential). Returns false when [isCancelled]
     * stopped the run. Throws [ExactExportException] on failure/stall.
     * [onProgress] receives overall permille 0..1000 across all ranges.
     */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(ExperimentalApi::class, UnstableApi::class)
    suspend fun exportRanges(
        uri: Uri,
        ranges: List<TrimRange>,
        outputFiles: List<File>,
        onProgress: suspend (permille: Int) -> Unit,
        isCancelled: () -> Boolean
    ): Boolean {
        require(ranges.size == outputFiles.size) { "ranges/outputFiles size mismatch" }
        if (ranges.isEmpty()) return true
        val items = ranges.map { range ->
            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(range.startMs)
                        .setEndPositionMs(range.endMs)
                        .build()
                )
                .build()
            EditedMediaItem.Builder(mediaItem).build() to range.durationMs
        }
        return runItems(items, outputFiles, onProgress, isCancelled)
    }

    /**
     * Phase 3 Rotate & Flip export: single full-length item with a
     * [ScaleAndRotateTransformation] effect (flip scale first, then rotate —
     * the same order the preview uses). [durationMs] weights progress.
     * Returns false when [isCancelled] stopped the run; throws
     * [ExactExportException] on failure/stall.
     */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(ExperimentalApi::class, UnstableApi::class)
    suspend fun exportTransformed(
        uri: Uri,
        rotationDegrees: Float,
        scaleX: Float,
        scaleY: Float,
        durationMs: Long,
        outputFile: File,
        onProgress: suspend (permille: Int) -> Unit,
        isCancelled: () -> Boolean
    ): Boolean {
        val effect = ScaleAndRotateTransformation.Builder()
            .setScale(scaleX, scaleY)
            .setRotationDegrees(rotationDegrees)
            .build()
        val effects = Effects(emptyList(), listOf(effect))
        val mediaItem = MediaItem.Builder().setUri(uri).build()
        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(effects)
            .build()
        return runItems(
            listOf(editedItem to durationMs.coerceAtLeast(1L)),
            listOf(outputFile),
            onProgress,
            isCancelled
        )
    }

    /**
     * Phase 4 Crop & Resize export: single full-length item with a `Crop`
     * effect (source-frame NDC, constructor order left/right/bottom/top)
     * followed by a `Presentation` pinned to exactly
     * [outputWidth]×[outputHeight] — so coded output dims always equal the
     * planned dims. [presentationLayout] is a `Presentation.LAYOUT_*`
     * constant. [durationMs] weights progress. Returns false when
     * [isCancelled] stopped the run; throws [ExactExportException] on
     * failure/stall.
     */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(ExperimentalApi::class, UnstableApi::class)
    suspend fun exportCropped(
        uri: Uri,
        ndcLeft: Float,
        ndcRight: Float,
        ndcBottom: Float,
        ndcTop: Float,
        outputWidth: Int,
        outputHeight: Int,
        presentationLayout: Int,
        durationMs: Long,
        outputFile: File,
        onProgress: suspend (permille: Int) -> Unit,
        isCancelled: () -> Boolean
    ): Boolean {
        val crop = Crop(ndcLeft, ndcRight, ndcBottom, ndcTop)
        val presentation =
            Presentation.createForWidthAndHeight(outputWidth, outputHeight, presentationLayout)
        val effects = Effects(emptyList(), listOf<Effect>(crop, presentation))
        val mediaItem = MediaItem.Builder().setUri(uri).build()
        val editedItem = EditedMediaItem.Builder(mediaItem)
            .setEffects(effects)
            .build()
        return runItems(
            listOf(editedItem to durationMs.coerceAtLeast(1L)),
            listOf(outputFile),
            onProgress,
            isCancelled
        )
    }

    /**
     * Phase 6 Merger export: ONE composition concatenating [items] back to
     * back into a single file. The sequence declares its track types
     * explicitly ([includeAudio] iff any source clip has sound) so
     * audio-less items become silent segments instead of shape-shifters.
     * Same dedicated-Looper threading + 180 s stall watchdog as [runItems];
     * progress maps the single export's percent onto [totalDurationMs].
     * Returns false when [isCancelled] stopped the run.
     */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(ExperimentalApi::class, UnstableApi::class)
    suspend fun exportMerged(
        items: List<EditedMediaItem>,
        includeAudio: Boolean,
        totalDurationMs: Long,
        outputFile: File,
        onProgress: suspend (permille: Int) -> Unit,
        isCancelled: () -> Boolean,
        errorMessage: String = "Merge failed — a clip may use an unsupported codec",
        stallMessage: String = "Merge stalled — a clip may use variable frame rate. " +
            "Try removing that clip.",
        encoderFactory: Codec.EncoderFactory? = null,
        // Compressor passes false: trim optimization (and the muxed-item
        // shortcut for effect-free items) can bypass encoding entirely,
        // which silently ignores the requested bitrate. Every other caller
        // keeps the optimisation for speed.
        trimOptimizationEnabled: Boolean = true
    ): Boolean {
        if (items.isEmpty()) return true
        val trackTypes = if (includeAudio) {
            setOf(C.TRACK_TYPE_AUDIO, C.TRACK_TYPE_VIDEO)
        } else {
            setOf(C.TRACK_TYPE_VIDEO)
        }
        val sequence = EditedMediaItemSequence.Builder(trackTypes)
            .addItems(items)
            .build()
        val composition = Composition.Builder(sequence).build()

        val thread = HandlerThread(THREAD_NAME).apply { start() }
        val looper = thread.looper
        val handler = Handler(looper)
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                handler.post(block)
            }
        }
        try {
            val done = CompletableDeferred<Unit>()
            val listener = object : Transformer.Listener {
                override fun onCompleted(
                    composition: Composition,
                    exportResult: ExportResult
                ) {
                    done.complete(Unit)
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    done.completeExceptionally(
                        ExactExportException(exportException.message ?: errorMessage)
                    )
                }
            }

            val transformer = withContext(dispatcher) {
                val builder = Transformer.Builder(context)
                    .setLooper(looper)
                    .addListener(listener)
                    .experimentalSetTrimOptimizationEnabled(trimOptimizationEnabled)
                if (encoderFactory != null) builder.setEncoderFactory(encoderFactory)
                builder.build()
            }
            withContext(dispatcher) {
                transformer.start(composition, outputFile.absolutePath)
            }

            val holder = ProgressHolder()
            var lastPercent = -1
            var lastChangeAt = System.currentTimeMillis()
            while (!done.isCompleted) {
                if (isCancelled()) {
                    withContext(dispatcher) {
                        runCatching { transformer.cancel() }
                    }
                    return false
                }
                val percent = withContext(dispatcher) {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        holder.progress
                    } else {
                        lastPercent.coerceAtLeast(0)
                    }
                }
                val now = System.currentTimeMillis()
                if (percent != lastPercent) {
                    lastPercent = percent
                    lastChangeAt = now
                } else if (now - lastChangeAt > STALL_TIMEOUT_MS) {
                    withContext(dispatcher) {
                        runCatching { transformer.cancel() }
                    }
                    throw ExactExportException(stallMessage)
                }
                val overall = (totalDurationMs * percent.coerceIn(0, 100) / 100 * 1000L /
                    totalDurationMs.coerceAtLeast(1L)).toInt().coerceIn(0, 1000)
                onProgress(overall)
                delay(POLL_MS)
            }
            done.await() // rethrows ExactExportException from onError
            onProgress(1000)
            return true
        } finally {
            runCatching { looper.quitSafely() }
        }
    }

    /** Shared Transformer run loop: one sequential export per item. */
    @SuppressLint("UnsafeOptInUsageError")
    @OptIn(ExperimentalApi::class, UnstableApi::class)
    private suspend fun runItems(
        items: List<Pair<EditedMediaItem, Long>>,
        outputFiles: List<File>,
        onProgress: suspend (permille: Int) -> Unit,
        isCancelled: () -> Boolean
    ): Boolean {
        require(items.size == outputFiles.size) { "items/outputFiles size mismatch" }
        if (items.isEmpty()) return true

        val thread = HandlerThread(THREAD_NAME).apply { start() }
        val looper = thread.looper
        val handler = Handler(looper)
        val dispatcher = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                handler.post(block)
            }
        }
        try {
            val totalMs = items.sumOf { it.second }.coerceAtLeast(1L)
            var completedMs = 0L
            for (index in items.indices) {
                if (isCancelled()) return false
                val (editedItem, durationMs) = items[index]
                val output = outputFiles[index]

                val done = CompletableDeferred<Unit>()
                val listener = object : Transformer.Listener {
                    override fun onCompleted(
                        composition: Composition,
                        exportResult: ExportResult
                    ) {
                        done.complete(Unit)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        done.completeExceptionally(
                            ExactExportException(
                                exportException.message
                                    ?: "Exact export failed — the video may use an unsupported codec"
                            )
                        )
                    }
                }

                val transformer = withContext(dispatcher) {
                    Transformer.Builder(context)
                        .setLooper(looper)
                        .addListener(listener)
                        .experimentalSetTrimOptimizationEnabled(true)
                        .build()
                }
                withContext(dispatcher) {
                    transformer.start(editedItem, output.absolutePath)
                }

                val holder = ProgressHolder()
                var lastPercent = -1
                var lastChangeAt = System.currentTimeMillis()
                while (!done.isCompleted) {
                    if (isCancelled()) {
                        withContext(dispatcher) {
                            runCatching { transformer.cancel() }
                        }
                        return false
                    }
                    val percent = withContext(dispatcher) {
                        val state = transformer.getProgress(holder)
                        if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                            holder.progress
                        } else {
                            lastPercent.coerceAtLeast(0)
                        }
                    }
                    val now = System.currentTimeMillis()
                    if (percent != lastPercent) {
                        lastPercent = percent
                        lastChangeAt = now
                    } else if (now - lastChangeAt > STALL_TIMEOUT_MS) {
                        withContext(dispatcher) {
                            runCatching { transformer.cancel() }
                        }
                        throw ExactExportException(
                            "Exact export stalled — this video may use variable frame rate. " +
                                "Try Fast mode for this file."
                        )
                    }
                    val inRangeMs = durationMs * percent.coerceIn(0, 100) / 100
                    val overall = (((completedMs + inRangeMs) * 1000L) / totalMs)
                        .toInt().coerceIn(0, 1000)
                    onProgress(overall)
                    delay(POLL_MS)
                }
                done.await() // rethrows ExactExportException from onError

                completedMs += durationMs
                val overall = ((completedMs * 1000L) / totalMs).toInt().coerceIn(0, 1000)
                onProgress(overall)
            }
            return true
        } finally {
            runCatching { looper.quitSafely() }
        }
    }

    private companion object {
        const val THREAD_NAME = "cutline-exact-export"
        const val POLL_MS = 300L
        const val STALL_TIMEOUT_MS = 180_000L
    }
}
