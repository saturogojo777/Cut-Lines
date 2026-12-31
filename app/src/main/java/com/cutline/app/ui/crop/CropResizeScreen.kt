package com.cutline.app.ui.crop

import com.cutline.app.ui.screens.PlayerAndroidView
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.CropExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.crop.CropPlanner
import com.cutline.core.rotate.RotatePlanner
import com.cutline.core.split.SplitPlanner
import com.cutline.core.trim.TrimPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed interface CropExportUi {
    data object Idle : CropExportUi
    data class Running(val permille: Int) : CropExportUi
    data class Success(val savePath: String, val firstUri: String = "") : CropExportUi
    data class Failed(val message: String) : CropExportUi
}

private data class ProbedVideo(
    val codedWidth: Int,
    val codedHeight: Int,
    val rotationDegrees: Int,
    val durationMs: Long
)

/**
 * Phase 4 Crop & Resize — source preview with an interactive crop overlay
 * (drag to move, edges/corners to resize, rule-of-thirds guides), aspect
 * chips, Fit/Fill/Stretch, resolution presets, Reset, and a live
 * input→output readout. `Save Cropped Copy` re-encodes via a foreground
 * WorkManager worker into `Movies/Cutline/<name>/`; the original is never
 * touched and the re-encode is disclosed plainly.
 *
 * The preview intentionally has **no** video effects: the PlayerView shows
 * the source frame at the exact display aspect, so overlay fractions are
 * the planner's normalized rect by construction (preview == export
 * geometry; see research/crop-resize-oss-audit.md on Media3 issue #2842).
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun CropResizeScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val baseName = remember(displayName) { SplitPlanner.sanitizeBaseName(displayName) }

    // ---- player (no video effects — source frame, exact display aspect) ----
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    var playerRotation by remember { mutableStateOf(0) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = "Can't play this video (${error.errorCodeName})"
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                playerRotation = videoSize.unappliedRotationDegrees
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // ---- probe: coded dims + rotation metadata + duration ----
    var probed by remember { mutableStateOf<ProbedVideo?>(null) }
    LaunchedEffect(uri) {
        probed = withContext(Dispatchers.IO) { probeVideo(context, uri) }
    }
    // MediaExtractor rotation wins; ExoPlayer's unapplied rotation is the fallback.
    val rotationDegrees = probed?.rotationDegrees ?: playerRotation
    val displaySize = probed?.let { p ->
        if (RotatePlanner.isUsableSize(p.codedWidth, p.codedHeight)) {
            RotatePlanner.displaySize(p.codedWidth, p.codedHeight, rotationDegrees)
        } else {
            null
        }
    }
    val dimsUsable = displaySize != null

    // ---- crop state ----
    var rect by remember(uri) { mutableStateOf(CropPlanner.CropRect.FULL) }
    var aspectPreset by remember(uri) { mutableStateOf(CropPlanner.AspectPreset.FREE) }
    var layout by remember(uri) { mutableStateOf(CropPlanner.LayoutMode.FIT) }
    var resolution by remember(uri) { mutableStateOf(CropPlanner.ResolutionPreset.ORIGINAL) }

    fun applyAspectLock(raw: CropPlanner.CropRect): CropPlanner.CropRect {
        val size = displaySize ?: return CropPlanner.clampRect(raw)
        val target = CropPlanner.aspectFor(aspectPreset, size.width, size.height)
            ?: return CropPlanner.clampRect(raw)
        return CropPlanner.clampRect(
            CropPlanner.fitRectToAspect(raw, target, size.width, size.height)
        )
    }

    val planResult = displaySize?.let {
        CropPlanner.plan(rect, it.width, it.height, resolution, layout)
    }
    val planned = (planResult as? CropPlanner.CropResult.Ok)?.plan
    val planError = (planResult as? CropPlanner.CropResult.Invalid)?.reason

    // ---- transport state ----
    var positionMs by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    LaunchedEffect(player) {
        while (true) {
            delay(50)
            isPlaying = player.isPlaying
            positionMs = player.currentPosition
        }
    }

    // ---- export state ----
    var exportUi by remember { mutableStateOf<CropExportUi>(CropExportUi.Idle) }
    var pendingWorkId by remember { mutableStateOf<UUID?>(null) }
    LaunchedEffect(pendingWorkId) {
        val id = pendingWorkId ?: return@LaunchedEffect
        val workManager = WorkManager.getInstance(context)
        while (true) {
            val info = withContext(Dispatchers.IO) {
                workManager.getWorkInfoById(id).get()
            } ?: break
            when (info.state) {
                WorkInfo.State.SUCCEEDED -> {
                    withContext(Dispatchers.IO) {
                        ExportHistory.record(
                            context,
                            "Crop & Resize",
                            info.outputData.getString(CropExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(CropExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(CropExportWorker.KEY_SAVE_PATH) ?: "",
                            0L,
                            "video"
                        )
                    }
                    exportUi = CropExportUi.Success(
                        savePath = info.outputData.getString(CropExportWorker.KEY_SAVE_PATH) ?: "",
                        firstUri = info.outputData.getString(CropExportWorker.KEY_FIRST_URI) ?: ""
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = CropExportUi.Failed(
                        info.outputData.getString(CropExportWorker.KEY_ERROR)
                            ?: "Crop & resize failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = CropExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(CropExportWorker.KEY_PROGRESS, -1)
                    exportUi = CropExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val plan = planned ?: return
        val request = OneTimeWorkRequestBuilder<CropExportWorker>()
            .setInputData(
                workDataOf(
                    CropExportWorker.KEY_URI to uri.toString(),
                    CropExportWorker.KEY_BASE_NAME to baseName,
                    CropExportWorker.KEY_LEFT to plan.rect.left,
                    CropExportWorker.KEY_TOP to plan.rect.top,
                    CropExportWorker.KEY_RIGHT to plan.rect.right,
                    CropExportWorker.KEY_BOTTOM to plan.rect.bottom,
                    CropExportWorker.KEY_LAYOUT to plan.layout.ordinal,
                    CropExportWorker.KEY_RESOLUTION to plan.resolution.ordinal,
                    CropExportWorker.KEY_DURATION_MS to (probed?.durationMs ?: 0L)
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = CropExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    fun resetAll() {
        rect = CropPlanner.CropRect.FULL
        aspectPreset = CropPlanner.AspectPreset.FREE
        layout = CropPlanner.LayoutMode.FIT
        resolution = CropPlanner.ResolutionPreset.ORIGINAL
    }

    val exporting = exportUi is CropExportUi.Running
    val previewRatio = displaySize?.let {
        (it.width.toFloat() / it.height.toFloat()).coerceIn(0.2f, 5f)
    } ?: (16f / 9f)
    val isDefault = CropPlanner.isDefaultState(rect, aspectPreset, layout, resolution)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Crop & Resize", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            if (probed == null) {
                Text(
                    "Reading video…",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // ---- preview + crop overlay ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(previewRatio)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                PlayerAndroidView(player = player)
                val visibleFractions = if (displaySize != null && planned != null) {
                    CropPlanner.visibleFractions(
                        cropWidthPx = ((rect.right - rect.left) * displaySize.width)
                            .roundToInt(),
                        cropHeightPx = ((rect.bottom - rect.top) * displaySize.height)
                            .roundToInt(),
                        outputWidth = planned.output.width,
                        outputHeight = planned.output.height,
                        layout = layout
                    )
                } else {
                    1f to 1f
                }
                CropOverlay(
                    rect = rect,
                    enabled = dimsUsable && !exporting,
                    onRectChange = { raw -> rect = applyAspectLock(raw) },
                    visibleWidthFraction = visibleFractions.first,
                    visibleHeightFraction = visibleFractions.second,
                    modifier = Modifier.fillMaxSize()
                )
            }
            playerError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }
            if (probed != null && !dimsUsable) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Can't read this video's dimensions — it may be unsupported."
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            // ---- transport ----
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (player.isPlaying) player.pause() else player.play()
                }) {
                    // Icons.Filled.Pause is extended-set only; draw the glyph.
                    if (isPlaying) {
                        CropPauseGlyph(tint = MaterialTheme.colorScheme.onBackground)
                    } else {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = "Play",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Text(
                    TrimPlanner.formatTimecode(positionMs),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp
                )
                Spacer(Modifier.weight(1f))
                Text(
                    probed?.durationMs?.takeIf { it > 0L }?.let {
                        TrimPlanner.formatTimecode(it)
                    } ?: "",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- aspect presets ----
            SectionLabel("Aspect")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val presets = listOf(
                    CropPlanner.AspectPreset.FREE,
                    CropPlanner.AspectPreset.PORTRAIT_9_16,
                    CropPlanner.AspectPreset.LANDSCAPE_16_9,
                    CropPlanner.AspectPreset.SQUARE_1_1,
                    CropPlanner.AspectPreset.STANDARD_4_3
                )
                for (preset in presets) {
                    SegmentPill(
                        text = CropPlanner.aspectLabel(preset),
                        selected = aspectPreset == preset,
                        enabled = !exporting,
                        onClick = {
                            aspectPreset = preset
                            if (preset != CropPlanner.AspectPreset.FREE && displaySize != null) {
                                val target = CropPlanner.aspectFor(
                                    preset, displaySize.width, displaySize.height
                                )
                                if (target != null) {
                                    rect = CropPlanner.fitRectToAspect(
                                        rect, target, displaySize.width, displaySize.height
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- layout mode ----
            SectionLabel("Fit inside frame")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (mode in CropPlanner.LayoutMode.entries) {
                    SegmentPill(
                        text = CropPlanner.layoutLabel(mode),
                        selected = layout == mode,
                        enabled = !exporting,
                        onClick = { layout = mode },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                text = CropPlanner.layoutHint(layout)
            )

            Spacer(Modifier.height(12.dp))

            // ---- resolution ----
            SectionLabel("Resolution")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (preset in CropPlanner.ResolutionPreset.entries) {
                    SegmentPill(
                        text = CropPlanner.resolutionLabel(preset),
                        selected = resolution == preset,
                        enabled = !exporting,
                        onClick = { resolution = preset },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- readout / plan error ----
            if (displaySize != null && planned != null) {
                Text(
                    "Input ${displaySize.width}×${displaySize.height} → " +
                        "Output ${planned.output.width}×${planned.output.height} · " +
                        "${CropPlanner.aspectLabel(aspectPreset)} · " +
                        "${CropPlanner.layoutLabel(layout)} · " +
                        CropPlanner.resolutionLabel(resolution),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            planError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }

            // ---- reset ----
            Row(Modifier.fillMaxWidth()) {
                Spacer(Modifier.weight(1f))
                OutlinedButton(
                    onClick = ::resetAll,
                    enabled = !exporting && !isDefault
                ) { Text("Reset", fontSize = 13.sp) }
            }

            // ---- honest disclosure ----
            StatusRow(
                color = CutlineColors.StatusAmber,
                text = "Crop/Resize re-encodes the video — the copy may differ " +
                    "slightly in size. Your original is untouched."
            )

            Spacer(Modifier.height(16.dp))

            // ---- export controls ----
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
            when (val ui = exportUi) {
                is CropExportUi.Idle -> Button(
                    onClick = ::startExport,
                    enabled = dimsUsable && planned != null && !exporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(
                        "Save cropped copy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is CropExportUi.Running -> Column(Modifier.fillMaxWidth()) {
                    LinearProgressIndicator(
                        progress = { (ui.permille / 1000f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Cropping… ${ui.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }
                is CropExportUi.Success -> Column(Modifier.fillMaxWidth()) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "Saved to ${ui.savePath}"
                    )
                    Spacer(Modifier.height(8.dp))
                    ExportResultActions(
                        onShare = {
                            ExportShare.shareOne(
                                context, ui.firstUri, ui.savePath,
                                ui.savePath.substringAfterLast('/').ifBlank { displayName }
                            )
                        },
                        onOpenFolder = {
                            OpenFolder.open(
                                context, ui.firstUri,
                                ui.savePath.substringBeforeLast('/', ""),
                                "video/mp4"
                            )
                        },
                        onDone = { exportUi = CropExportUi.Idle }
                    )
                }
                is CropExportUi.Failed -> Column(Modifier.fillMaxWidth()) {
                    StatusRow(color = CutlineColors.StatusRed, text = ui.message)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { exportUi = CropExportUi.Idle },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Try again") }
                }
            }

            Spacer(Modifier.height(28.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- overlay

private enum class DragMode { NONE, MOVE, LEFT, RIGHT, TOP, BOTTOM, TL, TR, BL, BR }

/**
 * Dimmed-outside crop overlay with rule-of-thirds guides and corner ticks.
 * Drag inside to move; drag edges/corners to resize. All math is in
 * normalized fractions via [CropPlanner.clampRect]'s min fraction; the
 * 16px guard is enforced by the planner at plan/export time.
 */
@Composable
private fun CropOverlay(
    rect: CropPlanner.CropRect,
    enabled: Boolean,
    onRectChange: (CropPlanner.CropRect) -> Unit,
    modifier: Modifier = Modifier,
    visibleWidthFraction: Float = 1f,
    visibleHeightFraction: Float = 1f
) {
    val accent = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val cornerTouchPx = with(density) { 30.dp.toPx() }
    val edgeTouchPx = with(density) { 18.dp.toPx() }
    val currentRect by rememberUpdatedState(rect)
    val currentOnChange by rememberUpdatedState(onRectChange)

    Box(
        modifier.pointerInput(enabled) {
            if (!enabled) return@pointerInput
            var mode = DragMode.NONE
            var startOffset = Offset.Zero
            var startRect = currentRect
            detectDragGestures(
                onDragStart = { offset ->
                    startOffset = offset
                    startRect = currentRect
                    mode = hitTest(offset, size.width.toFloat(), size.height.toFloat(), startRect, cornerTouchPx, edgeTouchPx)
                },
                onDrag = { change, _ ->
                    change.consume()
                    if (mode == DragMode.NONE) return@detectDragGestures
                    val dx = (change.position.x - startOffset.x) / size.width.coerceAtLeast(1)
                    val dy = (change.position.y - startOffset.y) / size.height.coerceAtLeast(1)
                    currentOnChange(applyDrag(startRect, mode, dx, dy))
                }
            )
        }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val l = rect.left * size.width
            val t = rect.top * size.height
            val r = rect.right * size.width
            val b = rect.bottom * size.height
            val dim = Color.Black.copy(alpha = 0.55f)
            drawRect(dim, Offset(0f, 0f), Size(size.width, t))
            drawRect(dim, Offset(0f, b), Size(size.width, size.height - b))
            drawRect(dim, Offset(0f, t), Size(l, b - t))
            drawRect(dim, Offset(r, t), Size(size.width - r, b - t))

            val guide = Color.White.copy(alpha = 0.45f)
            val guideWidth = 1.dp.toPx()
            for (i in 1..2) {
                val gx = l + (r - l) * i / 3f
                drawLine(guide, Offset(gx, t), Offset(gx, b), guideWidth)
                val gy = t + (b - t) * i / 3f
                drawLine(guide, Offset(l, gy), Offset(r, gy), guideWidth)
            }

            // FILL honesty: shade the parts of the crop that the output
            // frame will cut away, and outline the part that survives.
            if (visibleWidthFraction < 1f || visibleHeightFraction < 1f) {
                val vw = (r - l) * visibleWidthFraction
                val vh = (b - t) * visibleHeightFraction
                val vl = l + ((r - l) - vw) / 2f
                val vt = t + ((b - t) - vh) / 2f
                val trimDim = Color.Black.copy(alpha = 0.35f)
                if (vl > l) {
                    drawRect(trimDim, Offset(l, t), Size(vl - l, b - t))
                    drawRect(trimDim, Offset(vl + vw, t), Size(r - vl - vw, b - t))
                }
                if (vt > t) {
                    drawRect(trimDim, Offset(vl, t), Size(vw, vt - t))
                    drawRect(trimDim, Offset(vl, vt + vh), Size(vw, b - vt - vh))
                }
                drawRect(
                    accent,
                    Offset(vl, vt),
                    Size(vw, vh),
                    style = Stroke(2.dp.toPx())
                )
            }

            drawRect(
                Color.White,
                Offset(l, t),
                Size(r - l, b - t),
                style = Stroke(2.dp.toPx())
            )

            val tick = 18.dp.toPx()
            val sw = 3.dp.toPx()
            // top-left
            drawLine(Color.White, Offset(l, t), Offset(l + tick, t), sw)
            drawLine(Color.White, Offset(l, t), Offset(l, t + tick), sw)
            // top-right
            drawLine(Color.White, Offset(r, t), Offset(r - tick, t), sw)
            drawLine(Color.White, Offset(r, t), Offset(r, t + tick), sw)
            // bottom-left
            drawLine(Color.White, Offset(l, b), Offset(l + tick, b), sw)
            drawLine(Color.White, Offset(l, b), Offset(l, b - tick), sw)
            // bottom-right
            drawLine(Color.White, Offset(r, b), Offset(r - tick, b), sw)
            drawLine(Color.White, Offset(r, b), Offset(r, b - tick), sw)
        }
    }
}

private fun hitTest(
    offset: Offset,
    widthPx: Float,
    heightPx: Float,
    rect: CropPlanner.CropRect,
    cornerPx: Float,
    edgePx: Float
): DragMode {
    if (widthPx <= 0f || heightPx <= 0f) return DragMode.NONE
    val x = offset.x
    val y = offset.y
    val l = rect.left * widthPx
    val t = rect.top * heightPx
    val r = rect.right * widthPx
    val b = rect.bottom * heightPx
    val nearLeft = abs(x - l) <= edgePx
    val nearRight = abs(x - r) <= edgePx
    val nearTop = abs(y - t) <= edgePx
    val nearBottom = abs(y - b) <= edgePx
    val atCornerX = nearLeft || nearRight
    val atCornerY = nearTop || nearBottom
    if (atCornerX && atCornerY &&
        abs(x - l) <= cornerPx && abs(y - t) <= cornerPx
    ) return DragMode.TL
    if (atCornerX && atCornerY &&
        abs(x - r) <= cornerPx && abs(y - t) <= cornerPx
    ) return DragMode.TR
    if (atCornerX && atCornerY &&
        abs(x - l) <= cornerPx && abs(y - b) <= cornerPx
    ) return DragMode.BL
    if (atCornerX && atCornerY &&
        abs(x - r) <= cornerPx && abs(y - b) <= cornerPx
    ) return DragMode.BR
    if (nearLeft && y in (t - edgePx)..(b + edgePx)) return DragMode.LEFT
    if (nearRight && y in (t - edgePx)..(b + edgePx)) return DragMode.RIGHT
    if (nearTop && x in (l - edgePx)..(r + edgePx)) return DragMode.TOP
    if (nearBottom && x in (l - edgePx)..(r + edgePx)) return DragMode.BOTTOM
    if (x in l..r && y in t..b) return DragMode.MOVE
    return DragMode.NONE
}

private fun applyDrag(
    start: CropPlanner.CropRect,
    mode: DragMode,
    dx: Float,
    dy: Float
): CropPlanner.CropRect = when (mode) {
    DragMode.NONE -> start
    DragMode.MOVE -> {
        val sx = dx.coerceIn(-start.left, 1f - start.right)
        val sy = dy.coerceIn(-start.top, 1f - start.bottom)
        CropPlanner.CropRect(start.left + sx, start.top + sy, start.right + sx, start.bottom + sy)
    }
    DragMode.LEFT -> start.copy(left = start.left + dx)
    DragMode.RIGHT -> start.copy(right = start.right + dx)
    DragMode.TOP -> start.copy(top = start.top + dy)
    DragMode.BOTTOM -> start.copy(bottom = start.bottom + dy)
    DragMode.TL -> start.copy(left = start.left + dx, top = start.top + dy)
    DragMode.TR -> start.copy(right = start.right + dx, top = start.top + dy)
    DragMode.BL -> start.copy(left = start.left + dx, bottom = start.bottom + dy)
    DragMode.BR -> start.copy(right = start.right + dx, bottom = start.bottom + dy)
}

// ---------------------------------------------------------------- shared bits

/** Pause glyph drawn with Canvas (Icons.Filled.Pause is extended-set only). */
@Composable
private fun CropPauseGlyph(tint: Color) {
    Canvas(Modifier.size(24.dp)) {
        val barWidth = size.width * 0.26f
        val gap = size.width * 0.17f
        val left = (size.width - (barWidth * 2f + gap)) / 2f
        val top = size.height * 0.18f
        val barHeight = size.height * 0.64f
        drawRect(tint, Offset(left, top), Size(barWidth, barHeight))
        drawRect(tint, Offset(left + barWidth + gap, top), Size(barWidth, barHeight))
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 6.dp)
    )
}

@Composable
private fun SegmentPill(
    text: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
    val borderColor = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, borderColor, RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = fg,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun StatusRow(color: Color, text: String) {
    Row(
        Modifier
            .padding(vertical = 6.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .padding(top = 5.dp)
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

// ---------------------------------------------------------------- probing

private fun probeVideo(context: Context, uri: Uri): ProbedVideo? {
    return try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        pfd.use { fd ->
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(fd.fileDescriptor)
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (!mime.startsWith("video/")) continue
                    return ProbedVideo(
                        codedWidth = if (format.containsKey(MediaFormat.KEY_WIDTH)) {
                            format.getInteger(MediaFormat.KEY_WIDTH)
                        } else {
                            0
                        },
                        codedHeight = if (format.containsKey(MediaFormat.KEY_HEIGHT)) {
                            format.getInteger(MediaFormat.KEY_HEIGHT)
                        } else {
                            0
                        },
                        rotationDegrees = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                            format.getInteger(MediaFormat.KEY_ROTATION)
                        } else {
                            0
                        },
                        durationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                            format.getLong(MediaFormat.KEY_DURATION) / 1000
                        } else {
                            0L
                        }
                    )
                }
                null
            } finally {
                extractor.release()
            }
        }
    } catch (_: Exception) {
        null
    }
}
