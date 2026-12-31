package com.cutline.app.ui.splitter

import com.cutline.app.ui.screens.PlayerAndroidView
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.util.UnstableApi
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.export.SplitExportWorker
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.split.SplitPlanner
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private sealed interface ExportUi {
    data object Idle : ExportUi
    data class Running(val permille: Int) : ExportUi
    data class Success(
        val clipCount: Int,
        val firstUri: String,
        val savePath: String,
        val oversized: Int = 0,
        val droppedSamples: Int = 0,
        val names: List<String> = emptyList(),
        val uris: List<String> = emptyList(),
        val folders: List<String> = emptyList()
    ) : ExportUi
    data class Failed(val message: String) : ExportUi
}

/**
 * Locked Cutline B&W Splitter screen — Fast stream-copy path (Phase 1).
 * Photo Picker uri in → preview, marks, presets → foreground WorkManager export.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun SplitterScreen(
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

    // ---- media probe: shortest A/V bounds, resolution, thumbnails ----
    var boundsMs by remember { mutableStateOf(0L) }
    var videoBadge by remember { mutableStateOf<String?>(null) }
    var thumbnails by remember { mutableStateOf<List<Bitmap>>(emptyList()) }
    LaunchedEffect(uri) {
        val probe = withContext(Dispatchers.IO) { probeBounds(context, uri) }
        boundsMs = probe.boundsMs
        videoBadge = formatResolutionBadge(probe.width, probe.height)
        thumbnails = withContext(Dispatchers.IO) { extractThumbnails(context, uri, probe.boundsMs) }
    }

    // ---- marks + planning (pure core logic) ----
    val marks = remember { mutableStateListOf<Long>() }
    val plan = remember(boundsMs, marks.toList()) { SplitPlanner.plan(boundsMs, marks) }
    val planOk = plan as? SplitPlanner.PlanResult.Ok

    // ---- keyframe snap warnings (recomputed per mark change) ----
    var keyframeSnaps by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    LaunchedEffect(uri, marks.toList()) {
        if (marks.isEmpty()) {
            keyframeSnaps = emptyMap()
            return@LaunchedEffect
        }
        delay(250)
        keyframeSnaps = withContext(Dispatchers.IO) { computeSnaps(context, uri, marks.toList()) }
    }
    val snapWarning = planOk != null && planOk.clips.any { clip ->
        SplitPlanner.needsKeyframeWarning(
            markMs = clip.startMs,
            snappedMs = keyframeSnaps[clip.startMs] ?: clip.startMs
        )
    }

    // ---- transport state ----
    var positionMs by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(player, boundsMs) {
        while (true) {
            delay(50)
            isPlaying = player.isPlaying
            if (!scrubbing) {
                positionMs = player.currentPosition
                    .coerceIn(0L, boundsMs.takeIf { it > 0 } ?: Long.MAX_VALUE)
            }
        }
    }

    // ---- export state ----
    var exportUi by remember { mutableStateOf<ExportUi>(ExportUi.Idle) }
    var pendingWorkId by remember { mutableStateOf<UUID?>(null) }
    var exactMode by remember { mutableStateOf(false) }

    // ---- split mode: By Marks / By Size (Phase 5) ----
    var sizeMode by remember { mutableStateOf(false) }
    var sizePreset by remember { mutableStateOf(SplitPlanner.SizePreset.MB_25) }
    var customMb by remember { mutableStateOf(25) }
    var sizeDialog by remember { mutableStateOf(false) }
    var sizeParts by remember { mutableStateOf<List<SplitPlanner.SizePart>>(emptyList()) }
    var sizePartsReady by remember { mutableStateOf(false) }
    val effectiveMb = if (sizePreset == SplitPlanner.SizePreset.CUSTOM) customMb else sizePreset.mb
    LaunchedEffect(uri, boundsMs, sizeMode, effectiveMb) {
        if (!sizeMode || boundsMs <= 0L) {
            sizeParts = emptyList()
            sizePartsReady = false
            return@LaunchedEffect
        }
        sizePartsReady = false
        sizeParts = emptyList()
        val parts = withContext(Dispatchers.IO) {
            val samples = enumerateVideoSamples(context, uri, boundsMs)
            SplitPlanner.planBySize(samples, SplitPlanner.budgetBytes(effectiveMb), boundsMs * 1000L)
        }
        sizeParts = parts
        sizePartsReady = true
    }
    LaunchedEffect(pendingWorkId) {
        val id = pendingWorkId ?: return@LaunchedEffect
        val workManager = WorkManager.getInstance(context)
        while (true) {
            // getWorkInfoById returns a ListenableFuture<WorkInfo> — unwrap to the WorkInfo snapshot.
            val info = withContext(Dispatchers.IO) {
                workManager.getWorkInfoById(id).get()
            } ?: break
            when (info.state) {
                WorkInfo.State.SUCCEEDED -> {
                    val savedNames = info.outputData.getStringArray(SplitExportWorker.KEY_NAMES)?.toList()
                        ?: emptyList()
                    val savedUris = info.outputData.getStringArray(SplitExportWorker.KEY_URIS)?.toList()
                        ?: emptyList()
                    val savedFolders = info.outputData.getStringArray(SplitExportWorker.KEY_FOLDERS)?.toList()
                        ?: emptyList()
                    withContext(Dispatchers.IO) {
                        if (savedNames.isEmpty()) {
                            ExportHistory.record(
                                context,
                                "Splitter",
                                info.outputData.getString(SplitExportWorker.KEY_SAVE_PATH)
                                    ?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: displayName,
                                info.outputData.getString(SplitExportWorker.KEY_FIRST_URI) ?: "",
                                info.outputData.getString(SplitExportWorker.KEY_SAVE_PATH) ?: "",
                                0L,
                                "video"
                            )
                        } else {
                            savedNames.forEachIndexed { idx, fileName ->
                                ExportHistory.record(
                                    context,
                                    "Splitter",
                                    fileName,
                                    savedUris.getOrElse(idx) { "" },
                                    if (idx < savedFolders.size) "${savedFolders[idx]}/$fileName" else "",
                                    0L,
                                    "video"
                                )
                            }
                        }
                    }
                    exportUi = ExportUi.Success(
                        clipCount = info.outputData.getInt(SplitExportWorker.KEY_PART_COUNT, 0)
                            .takeIf { it > 0 } ?: (planOk?.clips?.size ?: 0),
                        firstUri = info.outputData.getString(SplitExportWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(SplitExportWorker.KEY_SAVE_PATH) ?: "",
                        oversized = info.outputData.getInt(SplitExportWorker.KEY_OVERSIZED, 0),
                        droppedSamples = info.outputData.getInt(SplitExportWorker.KEY_DROPPED_SAMPLES, 0),
                        names = savedNames,
                        uris = savedUris,
                        folders = savedFolders
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = ExportUi.Failed(
                        info.outputData.getString(SplitExportWorker.KEY_ERROR) ?: "Export failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = ExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(SplitExportWorker.KEY_PROGRESS, -1)
                    exportUi = ExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val request = OneTimeWorkRequestBuilder<SplitExportWorker>()
            .setInputData(
                if (sizeMode) {
                    workDataOf(
                        SplitExportWorker.KEY_URI to uri.toString(),
                        SplitExportWorker.KEY_SPLIT_MODE to SplitExportWorker.SPLIT_SIZE,
                        SplitExportWorker.KEY_BUDGET_MB to effectiveMb.toFloat(),
                        SplitExportWorker.KEY_DURATION_MS to boundsMs,
                        SplitExportWorker.KEY_BASE_NAME to baseName,
                        SplitExportWorker.KEY_MODE to SplitExportWorker.MODE_FAST
                    )
                } else {
                    val ok = planOk ?: return
                    workDataOf(
                        SplitExportWorker.KEY_URI to uri.toString(),
                        SplitExportWorker.KEY_MARKS to
                            ok.clips.drop(1).map { it.startMs }.toLongArray(),
                        SplitExportWorker.KEY_DURATION_MS to boundsMs,
                        SplitExportWorker.KEY_BASE_NAME to baseName,
                        SplitExportWorker.KEY_SPLIT_MODE to SplitExportWorker.SPLIT_MARKS,
                        SplitExportWorker.KEY_MODE to
                            if (exactMode) SplitExportWorker.MODE_EXACT else SplitExportWorker.MODE_FAST
                    )
                }
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = ExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    // ---- quick marks ----
    var hint by remember { mutableStateOf<String?>(null) }
    var customDialog by remember { mutableStateOf(false) }
    var partsDialog by remember { mutableStateOf(false) }

    fun applyMarks(newMarks: List<Long>) {
        marks.clear()
        if (newMarks.isEmpty()) {
            hint = "No valid marks — the video is too short for that preset"
        } else {
            marks.addAll(newMarks)
            hint = null
        }
    }

    fun addSplit() {
        if (boundsMs <= 0) return
        if (marks.size >= SplitPlanner.MAX_MARKS) {
            hint = "Maximum is ${SplitPlanner.MAX_CLIPS} clips"
            return
        }
        val at = positionMs
        if (at <= 0L || at >= boundsMs) {
            hint = "Move the playhead inside the video first"
            return
        }
        if (marks.any { kotlin.math.abs(it - at) < SplitPlanner.MIN_CLIP_MS }) {
            hint = "Too close to an existing mark — minimum gap is 0.5s"
            return
        }
        marks.add(at)
        marks.sort()
        hint = null
    }

    // ---- UI ----
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Splitter & Trimmer",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    var menuOpen by remember { mutableStateOf(false) }
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "About this screen")
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Fast stream-copy path — no re-encode") },
                            onClick = {
                                exactMode = false
                                menuOpen = false
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Exact frame cuts — re-encode") },
                            onClick = {
                                exactMode = true
                                menuOpen = false
                            }
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            // Preview + settings share ONE scroll column so a swipe starting
            // on the preview scrolls too (same fix as CompressorScreen);
            // CTA stays pinned below the scroll.
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            // ---- preview ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black)
            ) {
                PlayerAndroidView(player = player, showBuffering = false)
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable {
                            if (player.isPlaying) player.pause() else player.play()
                        }
                )
                videoBadge?.let { label ->
                    Box(
                        Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .border(
                                1.dp,
                                Color.White.copy(alpha = 0.6f),
                                RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(label, color = Color.White, fontSize = 11.sp)
                    }
                }
            }

            playerError?.let { error ->
                Row(
                    Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(CutlineColors.StatusRed, CircleShape)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(error, color = CutlineColors.StatusRed, fontSize = 12.sp)
                }
            }

            // ---- transport ----
            Slider(
                value = positionMs.toFloat(),
                onValueChange = {
                    scrubbing = true
                    positionMs = it.toLong()
                },
                onValueChangeFinished = {
                    player.seekTo(positionMs)
                    scrubbing = false
                },
                valueRange = 0f..(boundsMs.takeIf { it > 0 } ?: 1L).toFloat(),
                colors = SliderDefaults.colors(
                    activeTrackColor = MaterialTheme.colorScheme.onBackground,
                    inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    thumbColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayPauseButton(isPlaying = isPlaying) {
                    if (player.isPlaying) player.pause() else player.play()
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "${TimeFormat.timecode(positionMs)} / ${TimeFormat.timecode(boundsMs)}",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            // ---- big time readout + selected info ----
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val infinite = rememberInfiniteTransition(label = "rec-dot")
                    val dotAlpha by infinite.animateFloat(
                        initialValue = 0.35f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                        label = "rec-dot-alpha"
                    )
                    Box(
                        Modifier
                            .size(11.dp)
                            .background(
                                CutlineColors.StatusRed.copy(
                                    alpha = if (isPlaying) dotAlpha else 0.85f
                                ),
                                CircleShape
                            )
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        TimeFormat.timecode(positionMs),
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (sizeMode) {
                        if (sizePartsReady && sizeParts.isNotEmpty()) {
                            "≈${sizeParts.size} parts · ≤$effectiveMb MB each"
                        } else if (sizePartsReady) {
                            "Couldn't read this video for size splitting"
                        } else {
                            "Calculating parts…"
                        }
                    } else {
                        val clipCount = planOk?.clips?.size ?: 0
                        "Selected: ${TimeFormat.timecode(planOk?.totalMs ?: 0L)} · " +
                            "$clipCount ${if (clipCount == 1) "Clip" else "Clips"}"
                    },
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(14.dp))

            // ---- split mode: By Marks / By Size (Phase 5) ----
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModePill(
                    text = "Split by marks",
                    selected = !sizeMode,
                    onClick = {
                        sizeMode = false
                        hint = null
                    },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    text = "Split by size (MB)",
                    selected = sizeMode,
                    onClick = {
                        sizeMode = true
                        exactMode = false
                        hint = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- Fast / Exact toggle ----
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModePill(
                    text = "Fast — same quality",
                    selected = !exactMode,
                    onClick = {
                        exactMode = false
                        hint = null
                    },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    text = "Exact point — slower",
                    selected = exactMode,
                    onClick = {
                        if (sizeMode) {
                            hint = "The size method is always the fast one"
                        } else {
                            exactMode = true
                            hint = null
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (exactMode) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Exact re-encodes every clip — slower, but cuts land on the exact frame."
                )
            } else if (snapWarning && !sizeMode) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Snapped to keyframe — Fast cuts start at the previous keyframe. " +
                        "Exact cuts frame-accurately."
                )
            }
            hint?.let { message ->
                StatusRow(color = CutlineColors.StatusAmber, text = message)
            }
            if (sizeMode) {
                val oversizedParts = sizeParts.count { it.oversizedGop }
                when {
                    !sizePartsReady -> StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        text = "Reading video samples…"
                    )
                    sizeParts.isEmpty() -> StatusRow(
                        color = CutlineColors.StatusRed,
                        text = "Couldn't read this video track for size splitting"
                    )
                    oversizedParts > 0 -> StatusRow(
                        color = CutlineColors.StatusAmber,
                        text = "≈${sizeParts.size} parts · ≤$effectiveMb MB target — " +
                            "$oversizedParts segment(s) exceed it (cuts only at keyframes)"
                    )
                    else -> StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                        text = "≈${sizeParts.size} parts of ≤$effectiveMb MB each — " +
                            "cuts land on keyframes, no re-encode"
                    )
                }
            }
            if (plan is SplitPlanner.PlanResult.TooShort) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Clip ${plan.clipIndex + 1} is only ${plan.durationMs}ms — " +
                        "minimum is ${SplitPlanner.MIN_CLIP_MS}ms. Move the marks apart."
                )
            }

            Spacer(Modifier.height(12.dp))

            if (!sizeMode) {
                // ---- quick marks: duration presets + equal parts ----
                Text(
                    "Quick marks",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15L, 30L, 60L, 90L).forEach { seconds ->
                        QuickPill("${seconds}s") {
                            if (boundsMs > 0) {
                                applyMarks(SplitPlanner.intervalMarks(boundsMs, seconds * 1000L))
                            }
                        }
                    }
                    QuickPill("Custom…") { customDialog = true }
                    QuickPill("Equal Parts…") { partsDialog = true }
                }
            } else {
                // ---- part-size presets (Phase 5) ----
                Text(
                    "Part size",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SplitPlanner.SizePreset.entries
                        .filter { it != SplitPlanner.SizePreset.CUSTOM }
                        .forEach { preset ->
                            ModePill(
                                text = preset.label,
                                selected = sizePreset == preset,
                                onClick = {
                                    sizePreset = preset
                                    // Invalidate the previous count immediately —
                                    // the effect recalculates, never flash stale parts.
                                    sizeParts = emptyList()
                                    sizePartsReady = false
                                    hint = null
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    ModePill(
                        text = "Custom",
                        selected = sizePreset == SplitPlanner.SizePreset.CUSTOM,
                        onClick = { sizeDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (sizePreset == SplitPlanner.SizePreset.CUSTOM) {
                    StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                        text = "Parts of about $customMb MB each (decimal MB)"
                    )
                }
                if (effectiveMb == 16) {
                    StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        text = "16 MB parts fit WhatsApp's limit — actual sizes vary slightly by container."
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            if (!sizeMode) {
            // ---- filmstrip with draggable scissor marks ----
            Filmstrip(
                thumbnails = thumbnails,
                boundsMs = boundsMs,
                marks = marks,
                onSeek = { ms ->
                    player.seekTo(ms)
                    positionMs = ms
                },
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(76.dp)
            )
            Row(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val ticks =
                    if (boundsMs > 0) listOf(0L, boundsMs / 3, (boundsMs * 2) / 3, boundsMs)
                    else listOf(0L, 0L, 0L, 0L)
                ticks.forEach { tick ->
                    Text(
                        TimeFormat.timecode(tick),
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- Add Split / Clear Marks ----
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { addSplit() },
                    enabled = marks.size < SplitPlanner.MAX_MARKS && exportUi is ExportUi.Idle,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add mark", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = {
                        marks.clear()
                        hint = null
                    },
                    enabled = exportUi is ExportUi.Idle,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear marks", fontSize = 13.sp)
                }
            }

            }

            Spacer(Modifier.height(16.dp))

            // ---- CTA / progress / result ----
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
            when (val state = exportUi) {
                is ExportUi.Idle -> Button(
                    onClick = { startExport() },
                    enabled = if (sizeMode) {
                        sizePartsReady && sizeParts.isNotEmpty() && boundsMs > 0
                    } else {
                        planOk != null && boundsMs > 0 && playerError == null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    val count = planOk?.clips?.size ?: 0
                    Text(
                        when {
                            boundsMs <= 0L -> "Reading video…"
                            sizeMode && !sizePartsReady -> "Working out the parts…"
                            sizeMode && sizeParts.isEmpty() -> "Split video"
                            sizeMode -> "${sizeParts.size} parts (each ≤$effectiveMb MB)"
                            count == 1 -> "1 part"
                            else -> "$count parts"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is ExportUi.Running -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    LinearProgressIndicator(
                        progress = { state.permille / 1000f },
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
                            "Exporting… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is ExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    val location = state.savePath.substringBeforeLast('/', "")
                        .ifBlank { "Movies/Cutline/$baseName/" }
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ ${state.clipCount} clips saved → $location"
                    )
                    if (state.oversized > 0) {
                        StatusRow(
                            color = CutlineColors.StatusAmber,
                            text = "${state.oversized} segment(s) larger than the size limit — " +
                                "cuts only happen at keyframes"
                        )
                    }
                    if (state.droppedSamples > 0) {
                        StatusRow(
                            color = CutlineColors.StatusAmber,
                            text = "${state.droppedSamples} damaged sample(s) in this video were " +
                                "skipped — a brief glitch may appear at those spots"
                        )
                    }
                    ExportResultActions(
                        onShare = {
                            val items = state.names.mapIndexed { idx, fileName ->
                                val folder = state.folders.getOrElse(idx) { "" }
                                val reconstructed = if (folder.isNotBlank()) {
                                    "$folder/$fileName"
                                } else {
                                    state.savePath
                                }
                                state.uris.getOrElse(idx) { "" } to reconstructed
                            }.ifEmpty { listOf(state.firstUri to state.savePath) }
                            ExportShare.shareMany(
                                context,
                                items,
                                state.names.ifEmpty {
                                    listOf(state.savePath.substringAfterLast('/'))
                                }
                            )
                        },
                        onOpenFolder = {
                            OpenFolder.open(
                                context, state.firstUri,
                                state.folders.firstOrNull()
                                    ?: "Movies/Cutline/$baseName", "video/mp4"
                            )
                        },
                        onOpenFile = if (state.firstUri.isNotEmpty()) {
                            {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(state.firstUri), "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        } else {
                            null
                        },
                        onDone = { exportUi = ExportUi.Idle }
                    )
                }

                is ExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = ExportUi.Idle }) {
                        Text("Dismiss", fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (customDialog) {
        NumberDialog(
            title = "Custom interval",
            label = "Seconds between marks",
            initialValue = "30",
            confirmText = "Apply",
            onDismiss = { customDialog = false },
            onConfirm = { seconds ->
                customDialog = false
                if (boundsMs > 0 && seconds > 0) {
                    applyMarks(SplitPlanner.intervalMarks(boundsMs, seconds * 1000L))
                }
            }
        )
    }
    if (partsDialog) {
        NumberDialog(
            title = "Equal parts",
            label = "Number of clips",
            initialValue = "4",
            confirmText = "Split",
            onDismiss = { partsDialog = false },
            onConfirm = { parts ->
                partsDialog = false
                if (boundsMs > 0) {
                    applyMarks(SplitPlanner.equalPartsMarks(boundsMs, parts))
                }
            }
        )
    }
    if (sizeDialog) {
        NumberDialog(
            title = "Custom part size",
            label = "MB per part",
            initialValue = customMb.toString(),
            confirmText = "Apply",
            onDismiss = { sizeDialog = false },
            onConfirm = { mb ->
                sizeDialog = false
                if (mb > 0) {
                    customMb = mb
                    sizePreset = SplitPlanner.SizePreset.CUSTOM
                    sizeParts = emptyList()
                    sizePartsReady = false
                    hint = null
                }
            }
        )
    }
}

// ---------------------------------------------------------------- components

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
private fun QuickPill(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
        )
    }
}

@Composable
private fun StatusRow(color: Color, text: String) {
    Row(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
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

@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    val ink = MaterialTheme.colorScheme.onBackground
    Box(
        Modifier
            .size(42.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(18.dp)) {
            val u = size.width / 18f
            if (isPlaying) {
                drawRect(ink, topLeft = Offset(3.5f * u, 2f * u), size = Size(4f * u, 14f * u))
                drawRect(ink, topLeft = Offset(10.5f * u, 2f * u), size = Size(4f * u, 14f * u))
            } else {
                val path = Path().apply {
                    moveTo(4f * u, 2f * u)
                    lineTo(4f * u, 16f * u)
                    lineTo(16f * u, 9f * u)
                    close()
                }
                drawPath(path, ink)
            }
        }
    }
}

@Composable
private fun Filmstrip(
    thumbnails: List<Bitmap>,
    boundsMs: Long,
    marks: MutableList<Long>,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
    ) {
        val stripPx = constraints.maxWidth.toFloat()

        // thumbnails (fallback: solid cells until frames load)
        Row(Modifier.fillMaxSize()) {
            val cells: List<Bitmap?> =
                if (thumbnails.isNotEmpty()) thumbnails else List(10) { null }
            cells.forEach { bitmap ->
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    bitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // tap to seek
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(boundsMs) {
                    detectTapGestures { offset ->
                        if (boundsMs > 0) {
                            val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                            onSeek((fraction * boundsMs).toLong())
                        }
                    }
                }
        )

        // draggable scissor marks
        marks.forEachIndexed { index, markMs ->
            val fraction = if (boundsMs > 0) markMs.toFloat() / boundsMs else 0f
            val prev = marks.getOrNull(index - 1) ?: 0L
            val next = marks.getOrNull(index + 1) ?: boundsMs

            Box(
                Modifier
                    .fillMaxHeight()
                    .offset { IntOffset((fraction * stripPx).roundToInt() - 1, 0) }
                    .width(2.dp)
                    .background(Color.White)
            )
            Box(
                Modifier
                    .offset { IntOffset((fraction * stripPx).roundToInt() - 13, 4) }
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color.White)
                    .pointerInput(markMs, boundsMs, stripPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            if (boundsMs <= 0) return@detectDragGestures
                            val deltaMs = ((dragAmount.x / stripPx) * boundsMs).toLong()
                            val lower = prev + SplitPlanner.MIN_CLIP_MS
                            val upper = next - SplitPlanner.MIN_CLIP_MS
                            val target = if (lower <= upper) {
                                (markMs + deltaMs).coerceIn(lower, upper)
                            } else {
                                markMs
                            }
                            if (target != markMs && index < marks.size) {
                                marks[index] = target
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                ScissorGlyph(Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun ScissorGlyph(modifier: Modifier = Modifier) {
    val ink = Color(0xFF0A0A0A)
    Canvas(modifier) {
        val u = size.width / 16f
        drawCircle(
            ink,
            radius = 2.2f * u,
            center = Offset(4f * u, 12.5f * u),
            style = Stroke(1.2f * u)
        )
        drawCircle(
            ink,
            radius = 2.2f * u,
            center = Offset(12f * u, 12.5f * u),
            style = Stroke(1.2f * u)
        )
        drawLine(ink, Offset(5f * u, 10.5f * u), Offset(13f * u, 2.5f * u), 1.2f * u)
        drawLine(ink, Offset(11f * u, 10.5f * u), Offset(3f * u, 2.5f * u), 1.2f * u)
    }
}

@Composable
private fun NumberDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var text by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text(
                    label,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { input ->
                        text = input.filter { it.isDigit() }.take(5)
                    },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(text.toIntOrNull() ?: 0) }) {
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// ---------------------------------------------------------------- probing

private data class Probe(val boundsMs: Long, val width: Int, val height: Int)

private fun probeBounds(context: Context, uri: Uri): Probe {
    var videoMs = 0L
    var audioMs: Long? = null
    var width = -1
    var height = -1
    try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return Probe(0L, -1, -1)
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
                            width = if (format.containsKey("width")) {
                                format.getInteger("width")
                            } else {
                                -1
                            }
                            height = if (format.containsKey("height")) {
                                format.getInteger("height")
                            } else {
                                -1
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
        return Probe(0L, -1, -1)
    }
    return Probe(SplitPlanner.shortestTrackMs(videoMs, audioMs), width, height)
}

/**
 * Resolution badge: landscape reads as a Vertical-res label ("1080p");
 * portrait shows the full frame ("480×1072") instead of an awkward "1072p".
 */
private fun formatResolutionBadge(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    return if (width >= height) "${height}p" else "${width}×${height}"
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

/** Enumerates video samples (time/size/sync) for the By Size preview plan. */
private fun enumerateVideoSamples(
    context: Context,
    uri: Uri,
    boundsMs: Long
): List<SplitPlanner.SampleInfo> {
    val samples = mutableListOf<SplitPlanner.SampleInfo>()
    try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return samples
        pfd.use { fd ->
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(fd.fileDescriptor)
                var videoIdx = -1
                for (i in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        videoIdx = i
                        break
                    }
                }
                if (videoIdx < 0) return samples
                extractor.selectTrack(videoIdx)
                val limitUs = boundsMs * 1000L
                val scratch = java.nio.ByteBuffer.allocateDirect(4 * 1024 * 1024)
                while (true) {
                    val t = extractor.sampleTime
                    if (t < 0 || t >= limitUs) break
                    // getSampleSize() needs API 28; below that, measure by reading.
                    val size = if (Build.VERSION.SDK_INT >= 28) {
                        extractor.sampleSize.toInt()
                    } else {
                        extractor.readSampleData(scratch, 0).coerceAtLeast(0)
                    }
                    samples += SplitPlanner.SampleInfo(
                        timeUs = t,
                        sizeBytes = size,
                        isSync = extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                    )
                    if (!extractor.advance()) break
                }
            } finally {
                extractor.release()
            }
        }
    } catch (_: Exception) {
        // Partial data still plans honestly.
    }
    return samples
}

private fun computeSnaps(context: Context, uri: Uri, marks: List<Long>): Map<Long, Long> {
    if (marks.isEmpty()) return emptyMap()
    return try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return emptyMap()
        pfd.use { fd ->
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(fd.fileDescriptor)
                var videoIndex = -1
                for (i in 0 until extractor.trackCount) {
                    val mime =
                        extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME) ?: continue
                    if (mime.startsWith("video/")) {
                        videoIndex = i
                        break
                    }
                }
                if (videoIndex < 0) return@use emptyMap()
                extractor.selectTrack(videoIndex)
                marks.filter { it > 0 }.associate { mark ->
                    extractor.seekTo(mark, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
                    mark to (extractor.sampleTime / 1000).coerceAtLeast(0L)
                }
            } finally {
                extractor.release()
            }
        }
    } catch (_: Exception) {
        emptyMap()
    }
}
