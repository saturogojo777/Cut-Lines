package com.cutline.app.ui.frames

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
import com.cutline.app.export.FrameExtractWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.frames.FrameExtractPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface FrameExportUi {
    data object Idle : FrameExportUi
    data class Running(val permille: Int) : FrameExportUi
    data class Success(
        val count: Int,
        val firstUri: String,
        val folderPath: String,
        val uris: List<String> = emptyList(),
        val names: List<String> = emptyList(),
        val paths: List<String> = emptyList()
    ) : FrameExportUi
    data class Failed(val message: String) : FrameExportUi
}

/**
 * Locked Cutline B&W Video to Images screen (Phase 8). Player preview with
 * a synced scrubber (the Single-mode capture point follows it live), mode
 * pills (Single / Every N Sec / Equal Count) with steppers, JPEG/PNG pills,
 * and a foreground extraction export. The video itself is never modified.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun VideoToImagesScreen(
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

    // ---- probe: duration (planner input) ----
    var durationMs by remember { mutableStateOf(0L) }
    var probing by remember { mutableStateOf(true) }
    LaunchedEffect(uri) {
        durationMs = withContext(Dispatchers.IO) { probeDurationMs(context, uri) }
        probing = false
    }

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
    var mode by remember { mutableStateOf(FrameExtractPlanner.Mode.SINGLE) }
    var intervalSec by remember { mutableStateOf(5) }
    var frameCountChoice by remember { mutableStateOf(10) }
    var format by remember { mutableStateOf(FrameExtractPlanner.StillFormat.JPEG) }

    val plan = remember(mode, durationMs, positionMs, intervalSec, frameCountChoice) {
        FrameExtractPlanner.plan(
            mode = mode,
            durationMs = durationMs,
            singleMs = positionMs,
            intervalSec = intervalSec,
            count = frameCountChoice
        )
    }
    val canExport = !probing && durationMs > 0L &&
        FrameExtractPlanner.validate(durationMs, plan) is FrameExtractPlanner.Validation.Ok

    // ---- export state ----
    var exportUi by remember { mutableStateOf<FrameExportUi>(FrameExportUi.Idle) }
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
                    val savedUris = info.outputData.getStringArray(FrameExtractWorker.KEY_URIS)?.toList()
                        ?: emptyList()
                    val savedNames = info.outputData.getStringArray(FrameExtractWorker.KEY_NAMES)?.toList()
                        ?: emptyList()
                    val savedPaths = info.outputData.getStringArray(FrameExtractWorker.KEY_PATHS)?.toList()
                        ?: emptyList()
                    withContext(Dispatchers.IO) {
                        ExportHistory.record(
                            context,
                            "Video to Images",
                            savedNames.firstOrNull() ?: displayName,
                            info.outputData.getString(FrameExtractWorker.KEY_FIRST_URI) ?: "",
                            savedPaths.firstOrNull()
                                ?: (info.outputData.getString(FrameExtractWorker.KEY_SAVE_PATH) ?: ""),
                            0L,
                            "image"
                        )
                    }
                    exportUi = FrameExportUi.Success(
                        count = info.outputData.getInt(FrameExtractWorker.KEY_COUNT, 0),
                        firstUri = info.outputData.getString(FrameExtractWorker.KEY_FIRST_URI) ?: "",
                        folderPath = info.outputData.getString(FrameExtractWorker.KEY_SAVE_PATH) ?: "",
                        uris = savedUris,
                        names = savedNames,
                        paths = savedPaths
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = FrameExportUi.Failed(
                        info.outputData.getString(FrameExtractWorker.KEY_ERROR)
                            ?: "Extraction failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = FrameExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(FrameExtractWorker.KEY_PROGRESS, -1)
                    exportUi = FrameExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val request = OneTimeWorkRequestBuilder<FrameExtractWorker>()
            .setInputData(
                workDataOf(
                    FrameExtractWorker.KEY_URI to uri.toString(),
                    FrameExtractWorker.KEY_NAME to displayName,
                    FrameExtractWorker.KEY_TIMESTAMPS_MS to plan.timestampsMs.toLongArray(),
                    FrameExtractWorker.KEY_DURATION_MS to durationMs,
                    FrameExtractWorker.KEY_FORMAT to
                        if (format == FrameExtractPlanner.StillFormat.PNG) {
                            FrameExtractWorker.FORMAT_PNG
                        } else {
                            FrameExtractWorker.FORMAT_JPEG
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
        exportUi = FrameExportUi.Running(0)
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
                        "Video to Images",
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

            if (probedFailed(probing, durationMs)) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Couldn't read that video"
                )
            }

            Spacer(Modifier.height(10.dp))

            // ---- mode pills ----
            Text(
                "Frames",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrameExtractPlanner.Mode.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = mode == option,
                        onClick = { mode = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- mode params ----
            when (mode) {
                FrameExtractPlanner.Mode.SINGLE -> StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    text = "Frame at ${TimeFormat.timecode(positionMs)} — scrub to pick the moment"
                )
                FrameExtractPlanner.Mode.EVERY_N_SEC -> StepperRow(
                    label = "Every",
                    valueText = "$intervalSec sec",
                    canDecrease = intervalSec > 1,
                    canIncrease = intervalSec < 60,
                    onDecrease = { intervalSec = (intervalSec - 1).coerceAtLeast(1) },
                    onIncrease = { intervalSec = (intervalSec + 1).coerceAtMost(60) }
                )
                FrameExtractPlanner.Mode.EQUAL_COUNT -> StepperRow(
                    label = "Total frames",
                    valueText = "$frameCountChoice",
                    canDecrease = frameCountChoice > 1,
                    canIncrease = frameCountChoice < FrameExtractPlanner.MAX_FRAMES,
                    onDecrease = { frameCountChoice = (frameCountChoice - 1).coerceAtLeast(1) },
                    onIncrease = {
                        frameCountChoice =
                            (frameCountChoice + 1).coerceAtMost(FrameExtractPlanner.MAX_FRAMES)
                    }
                )
            }

            // ---- format pills ----
            Spacer(Modifier.height(12.dp))
            Text(
                "Format",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FrameExtractPlanner.StillFormat.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = format == option,
                        onClick = { format = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- readout + disclosures ----
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                text = when {
                    probing -> "Reading video…"
                    plan.frameCount == 0 -> "No frames planned yet"
                    else -> "${plan.frameCount} frame${if (plan.frameCount == 1) "" else "s"}" +
                        " · ${format.label}"
                }
            )
            if (plan.capped) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Capped at ${FrameExtractPlanner.MAX_FRAMES} frames"
                )
            }
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                text = "Frames are saved as still images — the video stays untouched."
            )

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
                is FrameExportUi.Idle -> Button(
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
                        when {
                            probing -> "Reading video…"
                            plan.frameCount == 1 -> "Extract 1 photo"
                            else -> "Extract ${plan.frameCount} photos"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is FrameExportUi.Running -> Column(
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
                            "Extracting… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is FrameExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ ${state.count} frame${if (state.count == 1) "" else "s"} saved → ${state.folderPath}"
                    )
                    ExportResultActions(
                        onShare = {
                            val items = if (state.paths.size == state.uris.size) {
                                state.uris.zip(state.paths)
                            } else {
                                state.uris.map { it to "" }
                            }
                            ExportShare.shareMany(context, items, state.names)
                        },
                        onOpenFolder = {
                            OpenFolder.open(
                                context, state.firstUri, state.folderPath, format.mimeType
                            )
                        },
                        onDone = { exportUi = FrameExportUi.Idle }
                    )
                }

                is FrameExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = FrameExportUi.Idle }) {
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

private fun probedFailed(probing: Boolean, durationMs: Long): Boolean =
    !probing && durationMs <= 0L

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
            fontSize = 13.sp,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onDecrease, enabled = canDecrease) {
            Text("−", fontSize = 16.sp)
        }
        Text(
            valueText,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(72.dp)
        )
        TextButton(onClick = onIncrease, enabled = canIncrease) {
            Text("+", fontSize = 16.sp)
        }
    }
}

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

/** Probes the first video track's duration (retriever fallback). 0 = unreadable. */
private fun probeDurationMs(context: Context, uri: Uri): Long {
    var extractor: MediaExtractor? = null
    var pfd: android.os.ParcelFileDescriptor? = null
    var probed = 0L
    try {
        pfd = context.contentResolver.openFileDescriptor(uri, "r")
        if (pfd != null) {
            val source = MediaExtractor()
            extractor = source
            source.setDataSource(pfd.fileDescriptor)
            for (i in 0 until source.trackCount) {
                val format = source.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("video/")) continue
                if (format.containsKey(MediaFormat.KEY_DURATION)) {
                    probed = format.getLong(MediaFormat.KEY_DURATION) / 1000
                }
                break
            }
        }
    } catch (_: Exception) {
        probed = 0L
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
    if (probed <= 0L) {
        probed = retrieverDurationMs(context, uri)
    }
    return probed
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
