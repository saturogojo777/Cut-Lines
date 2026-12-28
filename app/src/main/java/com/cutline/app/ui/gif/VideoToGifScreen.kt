package com.cutline.app.ui.gif

import com.cutline.app.ui.screens.PlayerAndroidView
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.GifExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.compress.CompressPlanner
import com.cutline.core.gif.GifPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface GifExportUi {
    data object Idle : GifExportUi
    data class Running(val permille: Int) : GifExportUi
    data class Success(
        val frames: Int,
        val bytes: Long,
        val firstUri: String,
        val savePath: String,
        val skippedFrames: Int = 0
    ) : GifExportUi
    data class Failed(val message: String) : GifExportUi
}

private data class GifProbeUi(
    val durationMs: Long,
    val displayWidth: Int,
    val displayHeight: Int
)

/**
 * Locked Cutline B&W Video to GIF screen (Phase 10). Player preview with a
 * synced scrubber, Set Start/Set End range capture (max 20 s), FPS/Width/
 * Loop pills, and a live frame-count readout from [GifPlanner]. Export
 * streams frames through our own GIF89a encoder on a foreground worker.
 * The original video is never modified.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun VideoToGifScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // ---- player ----
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var videoAspect by remember { mutableStateOf(16f / 9f) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = "Can't play this video (${error.errorCodeName})"
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoAspect = if (videoSize.unappliedRotationDegrees % 180 != 0) {
                        videoSize.height.toFloat() / videoSize.width
                    } else {
                        videoSize.width.toFloat() / videoSize.height
                    }
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // ---- probe: duration + display dims ----
    var probed by remember { mutableStateOf<GifProbeUi?>(null) }
    var probing by remember { mutableStateOf(true) }
    LaunchedEffect(uri) {
        probed = withContext(Dispatchers.IO) { probeGifUi(context, uri) }
        probing = false
    }
    val durationMs = probed?.durationMs ?: 0L

    // ---- scrubber sync ----
    var positionMs by remember { mutableStateOf(0L) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(player, durationMs) {
        while (true) {
            if (!scrubbing && durationMs > 0L) {
                positionMs = player.currentPosition.coerceIn(0L, durationMs)
            }
            delay(150)
        }
    }

    // ---- choices ----
    var startMs by remember { mutableStateOf(0L) }
    var endMsOverride by remember { mutableStateOf<Long?>(null) }
    var fps by remember { mutableStateOf(GifPlanner.Fps.FPS10) }
    var preset by remember { mutableStateOf(GifPlanner.WidthPreset.W480) }
    var loop by remember { mutableStateOf(GifPlanner.Loop.INFINITE) }
    val endMs = endMsOverride ?: durationMs

    val plan = remember(startMs, endMs, fps, preset, loop, probed) {
        val p = probed
        if (p == null || p.durationMs <= 0L) {
            null
        } else {
            GifPlanner.plan(startMs, endMs, fps, preset, loop, p.displayWidth, p.displayHeight)
        }
    }
    val problems = remember(startMs, endMs, durationMs) {
        if (durationMs > 0L) GifPlanner.validate(startMs, endMs, durationMs) else emptyList()
    }
    val canExport = !probing && probed != null && problems.isEmpty() && plan != null

    // ---- export state ----
    var exportUi by remember { mutableStateOf<GifExportUi>(GifExportUi.Idle) }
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
                            "Video to GIF",
                            info.outputData.getString(GifExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(GifExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(GifExportWorker.KEY_SAVE_PATH) ?: "",
                            info.outputData.getLong(GifExportWorker.KEY_BYTES, 0L),
                            "gif"
                        )
                    }
                    exportUi = GifExportUi.Success(
                        frames = info.outputData.getInt(GifExportWorker.KEY_FRAMES, 0),
                        skippedFrames = info.outputData.getInt(GifExportWorker.KEY_SKIPPED_FRAMES, 0),
                        bytes = info.outputData.getLong(GifExportWorker.KEY_BYTES, -1L),
                        firstUri = info.outputData.getString(GifExportWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(GifExportWorker.KEY_SAVE_PATH) ?: ""
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = GifExportUi.Failed(
                        info.outputData.getString(GifExportWorker.KEY_ERROR)
                            ?: "GIF creation failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = GifExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(GifExportWorker.KEY_PROGRESS, -1)
                    exportUi = GifExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val current = plan ?: return
        val request = OneTimeWorkRequestBuilder<GifExportWorker>()
            .setInputData(
                workDataOf(
                    GifExportWorker.KEY_URI to uri.toString(),
                    GifExportWorker.KEY_NAME to displayName,
                    GifExportWorker.KEY_DURATION_MS to durationMs,
                    GifExportWorker.KEY_START_MS to current.startMs,
                    GifExportWorker.KEY_END_MS to current.endMs,
                    GifExportWorker.KEY_FPS to current.fps,
                    GifExportWorker.KEY_WIDTH to preset.width,
                    GifExportWorker.KEY_LOOP to
                        if (loop == GifPlanner.Loop.ONCE) {
                            GifExportWorker.LOOP_ONCE
                        } else {
                            GifExportWorker.LOOP_INFINITE
                        }
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = GifExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    // ---- UI ----
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Video to GIF",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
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
            Spacer(Modifier.height(16.dp))

            // ---- preview ----
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .aspectRatio(videoAspect.coerceIn(0.3f, 3f))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black)
                    .clickable {
                        if (player.isPlaying) player.pause() else player.play()
                    }
            ) {
                PlayerAndroidView(player = player)
            }
            playerError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }

            // ---- transport: play/pause + scrubber + times ----
            Row(
                Modifier
                    .padding(horizontal = 12.dp)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (player.isPlaying) player.pause() else player.play()
                    }
                ) {
                    Text(
                        if (isPlaying) "Pause" else "Play",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                if (durationMs > 0L) {
                    Slider(
                        value = positionMs.toFloat(),
                        onValueChange = { value ->
                            scrubbing = true
                            positionMs = value.toLong()
                        },
                        onValueChangeFinished = {
                            player.seekTo(positionMs)
                            scrubbing = false
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Text(
                    "${TimeFormat.timecode(positionMs)} / ${TimeFormat.timecode(durationMs)}",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    fontSize = 11.sp
                )
            }

            if (probed == null && !probing) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Couldn't read that video"
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- range capture ----
            Text(
                "Range",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { if (durationMs > 0L) startMs = positionMs },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Set Start", fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { if (durationMs > 0L) endMsOverride = positionMs },
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Set End", fontSize = 13.sp)
                }
            }
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                text = if (probing) {
                    "Reading video…"
                } else {
                    val spanSec = (endMs - startMs).coerceAtLeast(0L) / 1000.0
                    val spanText = String.format(java.util.Locale.US, "%.1f", spanSec)
                        .removeSuffix(".0")
                    val frameText = plan?.let { " · ${it.frameTimesMs.size} frames" } ?: ""
                    "${TimeFormat.timecode(startMs)} → ${TimeFormat.timecode(endMs)} " +
                        "($spanText sec$frameText)"
                }
            )
            problems.forEach { problem ->
                StatusRow(color = CutlineColors.StatusRed, text = problem)
            }

            Spacer(Modifier.height(14.dp))

            // ---- fps pills ----
            Text(
                "Frame rate",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GifPlanner.Fps.entries.forEach { option ->
                    ModePill(
                        text = "${option.label} fps",
                        selected = fps == option,
                        onClick = { fps = option }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- width pills ----
            Text(
                "Width",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GifPlanner.WidthPreset.entries.forEach { option ->
                    ModePill(
                        text = "${option.label}px",
                        selected = preset == option,
                        onClick = { preset = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- loop pills ----
            Text(
                "Loop",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GifPlanner.Loop.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = loop == option,
                        onClick = { loop = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- honest size warning ----
            if (probed != null) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "GIFs can be much larger than videos — a long, wide, " +
                        "smooth GIF can reach many megabytes."
                )
            }

            Spacer(Modifier.height(18.dp))

            // ---- CTA / progress / result ----
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
            when (val state = exportUi) {
                is GifExportUi.Idle -> Button(
                    onClick = { startExport() },
                    enabled = canExport,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text(
                        if (probing) "Reading video…" else "Make GIF",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is GifExportUi.Running -> Column(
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
                            "Making GIF… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is GifExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ Saved → ${state.savePath}"
                    )
                    val sizeText = if (state.bytes > 0L) {
                        " · ${CompressPlanner.formatBytes(state.bytes)}"
                    } else {
                        ""
                    }
                    StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        text = "${state.frames} frames$sizeText" +
                            if (state.skippedFrames > 0) {
                                " \u00b7 ${state.skippedFrames} skipped (frozen in time)"
                            } else {
                                ""
                            }
                    )
                    ExportResultActions(
                        onShare = {
                            ExportShare.shareOne(
                                context, state.firstUri, state.savePath,
                                state.savePath.substringAfterLast('/').ifBlank { displayName }
                            )
                        },
                        onOpenFolder = {
                            OpenFolder.open(
                                context, state.firstUri,
                                state.savePath.substringBeforeLast('/', ""),
                                "image/gif"
                            )
                        },
                        onDone = { exportUi = GifExportUi.Idle }
                    )
                }

                is GifExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = GifExportUi.Idle }) {
                        Text("Try again", fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// --------------------------------------------------------------- helpers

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
            .padding(horizontal = 16.dp, vertical = 10.dp),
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
        Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(text, color = color, fontSize = 12.sp)
    }
}

/** Probes duration (extractor, retriever fallback) and display dims. */
private fun probeGifUi(context: Context, uri: Uri): GifProbeUi? {
    var extractor: MediaExtractor? = null
    var pfd: android.os.ParcelFileDescriptor? = null
    return try {
        pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        val source = MediaExtractor()
        extractor = source
        source.setDataSource(pfd.fileDescriptor)

        var hasVideo = false
        var codedWidth = 0
        var codedHeight = 0
        var rotation = 0
        var videoDurationMs = 0L
        for (i in 0 until source.trackCount) {
            val format = source.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            if (!mime.startsWith("video/") || hasVideo) continue
            hasVideo = true
            codedWidth = format.getIntOrDefault(MediaFormat.KEY_WIDTH, 0)
            codedHeight = format.getIntOrDefault(MediaFormat.KEY_HEIGHT, 0)
            rotation = format.getIntOrDefault(MediaFormat.KEY_ROTATION, 0)
            videoDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION) / 1000
            } else {
                0L
            }
        }
        if (!hasVideo) {
            null
        } else {
            var duration = videoDurationMs
            if (duration <= 0L) duration = retrieverDurationMs(context, uri)
            if (duration <= 0L) {
                null
            } else {
                val swapped = rotation == 90 || rotation == 270
                GifProbeUi(
                    durationMs = duration,
                    displayWidth = if (swapped) codedHeight else codedWidth,
                    displayHeight = if (swapped) codedWidth else codedHeight
                )
            }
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

private fun retrieverDurationMs(context: Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
    } catch (_: Exception) {
        0L
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}

private fun MediaFormat.getIntOrDefault(key: String, default: Int): Int =
    if (containsKey(key)) getInteger(key) else default
