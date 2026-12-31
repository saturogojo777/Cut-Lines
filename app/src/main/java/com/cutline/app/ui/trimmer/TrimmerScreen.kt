package com.cutline.app.ui.trimmer

import com.cutline.app.ui.screens.PlayerAndroidView
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.TrimExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.compress.CompressPlanner
import com.cutline.core.split.SplitPlanner
import com.cutline.core.trim.TrimPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

private sealed interface TrimExportUi {
    data object Idle : TrimExportUi
    data class Running(val permille: Int) : TrimExportUi
    data class Success(val savePath: String, val firstUri: String = "", val bytes: Long = 0L) : TrimExportUi
    data class Failed(val message: String) : TrimExportUi
}

/**
 * Phase 2 Trimmer — preview, draggable Start/End handles (minimum 0.5s gap),
 * typed `MM:SS.mmm` inputs, ±1-frame stepping, honest Fast (stream copy) /
 * Exact (re-encode) toggle. Export runs in a foreground WorkManager worker
 * and lands in `Movies/Cutline/`; the original is never touched.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun TrimmerScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val baseName = remember(displayName) { SplitPlanner.sanitizeBaseName(displayName) }

    // ---- player ----
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = "Can't play this video (${error.errorCodeName})"
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // ---- probe: bounds, fps, thumbnails ----
    var boundsMs by remember { mutableStateOf(0L) }
    var fps by remember { mutableStateOf(TrimPlanner.DEFAULT_FPS) }
    var thumbnails by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    LaunchedEffect(uri) {
        val probe = withContext(Dispatchers.IO) { probeBounds(context, uri) }
        boundsMs = probe
        fps = withContext(Dispatchers.IO) { probeFps(context, uri) }
        thumbnails = withContext(Dispatchers.IO) { extractThumbnails(context, uri, probe) }
    }

    // ---- range state (initialized to the whole video once probed) ----
    var startMs by remember { mutableStateOf(0L) }
    var endMs by remember { mutableStateOf(0L) }
    var rangeInitialized by remember { mutableStateOf(false) }
    var startText by remember { mutableStateOf("00:00.000") }
    var endText by remember { mutableStateOf("00:00.000") }
    var timeError by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(boundsMs) {
        if (boundsMs > 0 && !rangeInitialized) {
            endMs = boundsMs
            endText = TrimPlanner.formatTimecode(boundsMs)
            rangeInitialized = true
        }
    }
    var exactMode by remember { mutableStateOf(false) }

    val plan = remember(boundsMs, startMs, endMs) {
        TrimPlanner.planTrim(boundsMs, startMs, endMs)
    }
    val planOk = plan as? TrimPlanner.TrimResult.Ok
    val frameMs = TrimPlanner.frameDurationMs(fps)

    fun seekTo(ms: Long) {
        player.seekTo(ms.coerceIn(0L, boundsMs.coerceAtLeast(0L)))
    }

    fun applyStart(newStart: Long, seek: Boolean) {
        startMs = TrimPlanner.moveStart(endMs, newStart)
        startText = TrimPlanner.formatTimecode(startMs)
        timeError = null
        if (seek) seekTo(startMs)
    }

    fun applyEnd(newEnd: Long, seek: Boolean) {
        endMs = TrimPlanner.moveEnd(startMs, boundsMs, newEnd)
        endText = TrimPlanner.formatTimecode(endMs)
        timeError = null
        if (seek) seekTo(endMs)
    }

    fun commitTypedStart() {
        when (val parsed = TrimPlanner.parseTimecode(startText)) {
            is TrimPlanner.ParseResult.Ok -> applyStart(parsed.ms, seek = true)
            is TrimPlanner.ParseResult.Error -> {
                timeError = "Start: ${parsed.reason}"
                startText = TrimPlanner.formatTimecode(startMs)
            }
        }
    }

    fun commitTypedEnd() {
        when (val parsed = TrimPlanner.parseTimecode(endText)) {
            is TrimPlanner.ParseResult.Ok -> applyEnd(parsed.ms, seek = true)
            is TrimPlanner.ParseResult.Error -> {
                timeError = "End: ${parsed.reason}"
                endText = TrimPlanner.formatTimecode(endMs)
            }
        }
    }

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
    var exportUi by remember { mutableStateOf<TrimExportUi>(TrimExportUi.Idle) }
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
                            "Trimmer",
                            info.outputData.getString(TrimExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(TrimExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(TrimExportWorker.KEY_SAVE_PATH) ?: "",
                            info.outputData.getLong(TrimExportWorker.KEY_BYTES, 0L),
                            "video"
                        )
                    }
                    exportUi = TrimExportUi.Success(
                        savePath = info.outputData.getString(TrimExportWorker.KEY_SAVE_PATH) ?: "",
                        firstUri = info.outputData.getString(TrimExportWorker.KEY_FIRST_URI) ?: "",
                        bytes = info.outputData.getLong(TrimExportWorker.KEY_BYTES, 0L)
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = TrimExportUi.Failed(
                        info.outputData.getString(TrimExportWorker.KEY_ERROR) ?: "Trim failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = TrimExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(TrimExportWorker.KEY_PROGRESS, -1)
                    exportUi = TrimExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val ok = planOk ?: return
        val request = OneTimeWorkRequestBuilder<TrimExportWorker>()
            .setInputData(
                workDataOf(
                    TrimExportWorker.KEY_URI to uri.toString(),
                    TrimExportWorker.KEY_START_MS to ok.range.startMs,
                    TrimExportWorker.KEY_END_MS to ok.range.endMs,
                    TrimExportWorker.KEY_DURATION_MS to boundsMs,
                    TrimExportWorker.KEY_BASE_NAME to baseName,
                    TrimExportWorker.KEY_MODE to
                        if (exactMode) TrimExportWorker.MODE_EXACT else TrimExportWorker.MODE_FAST
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = TrimExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    val exporting = exportUi is TrimExportUi.Running

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Trimmer", fontWeight = FontWeight.Bold) },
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
            // Preview + settings share ONE scroll column so a swipe starting
            // on the preview scrolls too (same fix as CompressorScreen);
            // CTA stays pinned below the scroll.
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            if (boundsMs <= 0L) {
                Text(
                    "Reading video…",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // ---- preview ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                PlayerAndroidView(player = player)
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                )
            }
            playerError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }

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
                        PauseGlyph(tint = MaterialTheme.colorScheme.onBackground)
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
                    if (boundsMs > 0L) {
                        "Clip ${TrimPlanner.formatTimecode(planOk?.range?.durationMs ?: 0L)} " +
                            "of ${TrimPlanner.formatTimecode(boundsMs)}"
                    } else {
                        ""
                    },
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- range bar: thumbnails + draggable handles ----
            TrimRangeBar(
                thumbnails = thumbnails,
                boundsMs = boundsMs,
                startMs = startMs,
                endMs = endMs,
                positionMs = positionMs,
                enabled = !exporting,
                onStartDrag = { applyStart(it, seek = false) },
                onStartDragEnd = { seekTo(startMs) },
                onEndDrag = { applyEnd(it, seek = false) },
                onEndDragEnd = { seekTo(endMs) },
                onBarTap = { seekTo(it) }
            )

            Spacer(Modifier.height(14.dp))

            // ---- typed timecodes ----
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { startText = it },
                    label = { Text("Start") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { endText = it },
                    label = { Text("End") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row {
                TextButton(onClick = ::commitTypedStart) { Text("Set start") }
                TextButton(onClick = ::commitTypedEnd) { Text("Set end") }
                Spacer(Modifier.weight(1f))
                Text(
                    "Format MM:SS.mmm · ${TrimPlanner.formatTimecode(frameMs)} / frame",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
            timeError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }

            // ---- frame stepping ----
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Start",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    modifier = Modifier.width(44.dp)
                )
                OutlinedButton(
                    onClick = { applyStart(startMs - frameMs, seek = true) },
                    modifier = Modifier.weight(1f)
                ) { Text("−1 frame") }
                OutlinedButton(
                    onClick = { applyStart(startMs + frameMs, seek = true) },
                    modifier = Modifier.weight(1f)
                ) { Text("+1 frame") }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "End",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 13.sp,
                    modifier = Modifier.width(44.dp)
                )
                OutlinedButton(
                    onClick = { applyEnd(endMs - frameMs, seek = true) },
                    modifier = Modifier.weight(1f)
                ) { Text("−1 frame") }
                OutlinedButton(
                    onClick = { applyEnd(endMs + frameMs, seek = true) },
                    modifier = Modifier.weight(1f)
                ) { Text("+1 frame") }
            }

            Spacer(Modifier.height(16.dp))

            // ---- Fast / Exact toggle (honest labels) ----
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModePill(
                    text = "Fast — same quality",
                    selected = !exactMode,
                    onClick = { exactMode = false },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    text = "Exact point — slower",
                    selected = exactMode,
                    onClick = { exactMode = true },
                    modifier = Modifier.weight(1f)
                )
            }
            if (exactMode) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "This method re-encodes the clip — slower, but the cut lands on the exact frame you picked."
                )
            } else if (planOk != null && planOk.range.startMs > 0L) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "This method is fast and keeps the same quality — but the start can shift slightly earlier."
                )
            }
            when (plan) {
                is TrimPlanner.TrimResult.TooShort -> StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Selection is only ${plan.durationMs}ms — minimum is " +
                        "${TrimPlanner.MIN_CLIP_MS}ms. Widen the range."
                )
                is TrimPlanner.TrimResult.Invalid -> StatusRow(
                    color = CutlineColors.StatusRed,
                    text = plan.reason
                )
                is TrimPlanner.TrimResult.Ok -> Unit
            }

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
                is TrimExportUi.Idle -> Button(
                    onClick = ::startExport,
                    enabled = planOk != null && boundsMs > 0L,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(
                        if (exactMode) "Trim at exact point" else "Trim quickly",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is TrimExportUi.Running -> Column(Modifier.fillMaxWidth()) {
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
                            "Trimming… ${ui.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }
                is TrimExportUi.Success -> Column(Modifier.fillMaxWidth()) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "Saved to ${ui.savePath}"
                    )
                    if (ui.bytes > 0L) {
                        StatusRow(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            text = CompressPlanner.formatBytes(ui.bytes)
                        )
                        Spacer(Modifier.height(8.dp))
                    }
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
                        onDone = { exportUi = TrimExportUi.Idle }
                    )
                }
                is TrimExportUi.Failed -> Column(Modifier.fillMaxWidth()) {
                    StatusRow(color = CutlineColors.StatusRed, text = ui.message)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { exportUi = TrimExportUi.Idle },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Try again") }
                }
            }

            Spacer(Modifier.height(28.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- range bar

@Composable
private fun TrimRangeBar(
    thumbnails: List<Bitmap>,
    boundsMs: Long,
    startMs: Long,
    endMs: Long,
    positionMs: Long,
    enabled: Boolean,
    onStartDrag: (Long) -> Unit,
    onStartDragEnd: () -> Unit,
    onEndDrag: (Long) -> Unit,
    onEndDragEnd: () -> Unit,
    onBarTap: (Long) -> Unit
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val dimColor = Color.Black.copy(alpha = 0.55f)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .pointerInput(boundsMs, enabled) {
                if (!enabled || boundsMs <= 0L) return@pointerInput
                detectTapGestures { offset ->
                    onBarTap((offset.x / size.width * boundsMs).toLong())
                }
            }
    ) {
        val totalWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val safeBounds = boundsMs.coerceAtLeast(1L)
        fun msToFraction(ms: Long): Float =
            (ms.toFloat() / safeBounds.toFloat()).coerceIn(0f, 1f)
        fun fractionToMs(fraction: Float): Long =
            (fraction.coerceIn(0f, 1f) * safeBounds.toFloat()).roundToInt().toLong()
        val density = LocalDensity.current
        val handleWidthPx = with(density) { 30.dp.toPx() }

        // thumbnails strip (placeholder surface while probed)
        if (thumbnails.isEmpty()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
        } else {
            Row(Modifier.fillMaxSize()) {
                thumbnails.forEach { bitmap ->
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // dimmed regions outside the selection
        val startFraction = msToFraction(startMs)
        val endFraction = msToFraction(endMs)
        if (startFraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(startFraction)
                    .background(dimColor)
            )
        }
        if (endFraction < 1f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(1f - endFraction)
                    .offset {
                        IntOffset((endFraction * totalWidthPx).roundToInt(), 0)
                    }
                    .background(dimColor)
            )
        }

        // playhead
        val playheadFraction = msToFraction(positionMs)
        if (playheadFraction > 0f) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .offset {
                        IntOffset(
                            (playheadFraction * totalWidthPx).roundToInt() - 1, 0
                        )
                    }
                    .background(Color.White.copy(alpha = 0.8f))
            )
        }

        // start handle
        TrimHandle(
            fraction = startFraction,
            totalWidthPx = totalWidthPx,
            handleWidthPx = handleWidthPx,
            color = ink,
            enabled = enabled && boundsMs > 0L,
            onDrag = { dxPx ->
                val currentFraction = startFraction
                onStartDrag(fractionToMs(currentFraction + dxPx / totalWidthPx))
            },
            onDragEnd = onStartDragEnd
        )
        // end handle
        TrimHandle(
            fraction = endFraction,
            totalWidthPx = totalWidthPx,
            handleWidthPx = handleWidthPx,
            color = ink,
            enabled = enabled && boundsMs > 0L,
            onDrag = { dxPx ->
                val currentFraction = endFraction
                onEndDrag(fractionToMs(currentFraction + dxPx / totalWidthPx))
            },
            onDragEnd = onEndDragEnd
        )
    }
}

@Composable
private fun TrimHandle(
    fraction: Float,
    totalWidthPx: Float,
    handleWidthPx: Float,
    color: Color,
    enabled: Boolean,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    // Gesture callbacks must always see the latest fraction/callbacks without
    // restarting the detector mid-drag (restart would cancel the drag).
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val centerPx = fraction * totalWidthPx
    val leftPx = (centerPx - handleWidthPx / 2f)
        .coerceIn(0f, (totalWidthPx - handleWidthPx).coerceAtLeast(0f))
    Box(
        Modifier
            .fillMaxHeight()
            .width(with(LocalDensity.current) { handleWidthPx.toDp() })
            .offset { IntOffset(leftPx.roundToInt(), 0) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() }
                ) { change, dragAmount ->
                    change.consume()
                    currentOnDrag(dragAmount.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(3.dp)
                .background(color)
        )
        Box(
            Modifier
                .size(14.dp)
                .background(Color.White, CircleShape)
                .border(2.dp, color, CircleShape)
        )
    }
}

/** Pause glyph drawn with Canvas (Icons.Filled.Pause is extended-set only). */
@Composable
private fun PauseGlyph(tint: Color) {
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

// ---------------------------------------------------------------- shared bits

@Composable
private fun ModePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary
    else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f)
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(
                1.dp,
                if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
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

private fun probeBounds(context: Context, uri: Uri): Long {
    var videoMs = 0L
    var audioMs: Long? = null
    try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return 0L
        pfd.use { fd ->
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(fd.fileDescriptor)
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    when {
                        mime.startsWith("video/") && videoMs <= 0L -> {
                            videoMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                                format.getLong(MediaFormat.KEY_DURATION) / 1000
                            } else {
                                0L
                            }
                        }
                        mime.startsWith("audio/") && audioMs == null -> {
                            audioMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                                format.getLong(MediaFormat.KEY_DURATION) / 1000
                            } else {
                                null
                            }
                        }
                    }
                }
            } finally {
                extractor.release()
            }
        }
    } catch (_: Exception) {
        return 0L
    }
    return SplitPlanner.shortestTrackMs(videoMs, audioMs)
}

@Suppress("DEPRECATION")
private fun frameRateString(retriever: MediaMetadataRetriever): String? =
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)

private fun probeFps(context: Context, uri: Uri): Double {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            frameRateString(retriever)
        } else {
            null
        }
        TrimPlanner.parseFps(raw)
    } catch (_: Exception) {
        TrimPlanner.DEFAULT_FPS
    } finally {
        runCatching { retriever.release() }
    }
}

private fun extractThumbnails(context: Context, uri: Uri, durationMs: Long): List<Bitmap> {
    if (durationMs <= 0) return emptyList()
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        (0 until 12).mapNotNull { i ->
            val timeUs = (durationMs * 1000L) * i / 12
            val frame = retriever.getFrameAtTime(
                timeUs,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC
            ) ?: return@mapNotNull null
            Bitmap.createScaledBitmap(frame, 160, 90, true)
        }
    } catch (_: Exception) {
        emptyList()
    } finally {
        runCatching { retriever.release() }
    }
}
