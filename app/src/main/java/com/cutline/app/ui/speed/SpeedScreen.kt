package com.cutline.app.ui.speed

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
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.export.SpeedExportWorker
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.speed.SpeedPlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface SpeedExportUi {
    data object Idle : SpeedExportUi
    data class Running(val permille: Int) : SpeedExportUi
    data class Success(val firstUri: String, val savePath: String) : SpeedExportUi
    data class Failed(val message: String) : SpeedExportUi
}

private data class SpeedProbeUi(
    val durationMs: Long,
    val frameRate: Float?,
    val hasAudio: Boolean
)

/**
 * Locked Cutline B&W Speed Changer screen (Phase 7). The preview plays at
 * the chosen speed/pitch/volume (autoplay + loop) so what you hear is what
 * the export does: Keep Pitch → `PlaybackParameters(speed)` (pitch 1x),
 * Natural → `PlaybackParameters(speed, speed)`, Mute → volume 0.
 * Export re-encodes via the shared Exact pipeline. Original untouched.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun SpeedScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // ---- player (preview at synced speed; loop so the effect is audible) ----
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
            prepare()
        }
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    var videoAspect by remember { mutableStateOf(16f / 9f) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = "Can't play this video (${error.errorCodeName})"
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

    // ---- probe: effective duration + fps + audio presence ----
    var probed by remember { mutableStateOf<SpeedProbeUi?>(null) }
    var probing by remember { mutableStateOf(true) }
    LaunchedEffect(uri) {
        probed = withContext(Dispatchers.IO) { probeSpeedUi(context, uri) }
        probing = false
    }

    // ---- choices ----
    var speed by remember { mutableStateOf(2f) }
    var audioMode by remember { mutableStateOf(SpeedPlanner.AudioMode.KEEP_PITCH) }

    // Preview sync: speed + pitch + mute follow the choices live.
    LaunchedEffect(player, speed, audioMode) {
        player.playbackParameters = when (audioMode) {
            SpeedPlanner.AudioMode.NATURAL -> PlaybackParameters(speed, speed)
            else -> PlaybackParameters(speed)
        }
        player.volume = if (audioMode == SpeedPlanner.AudioMode.MUTE) 0f else 1f
    }

    val inputMs = probed?.durationMs ?: 0L
    val outputMs = SpeedPlanner.outputDurationMs(inputMs, speed)
    val fpsCap = SpeedPlanner.frameRateCap(probed?.frameRate, speed)
    val canExport = !probing && probed != null &&
        SpeedPlanner.validate(inputMs, speed) is SpeedPlanner.Validation.Ok

    // ---- export state ----
    var exportUi by remember { mutableStateOf<SpeedExportUi>(SpeedExportUi.Idle) }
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
                            "Speed Changer",
                            info.outputData.getString(SpeedExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(SpeedExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(SpeedExportWorker.KEY_SAVE_PATH) ?: "",
                            0L,
                            "video"
                        )
                    }
                    exportUi = SpeedExportUi.Success(
                        firstUri = info.outputData.getString(SpeedExportWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(SpeedExportWorker.KEY_SAVE_PATH) ?: ""
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = SpeedExportUi.Failed(
                        info.outputData.getString(SpeedExportWorker.KEY_ERROR)
                            ?: "Speed change failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = SpeedExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(SpeedExportWorker.KEY_PROGRESS, -1)
                    exportUi = SpeedExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val modeKey = when (audioMode) {
            SpeedPlanner.AudioMode.KEEP_PITCH -> SpeedExportWorker.MODE_KEEP_PITCH
            SpeedPlanner.AudioMode.NATURAL -> SpeedExportWorker.MODE_NATURAL
            SpeedPlanner.AudioMode.MUTE -> SpeedExportWorker.MODE_MUTE
        }
        val request = OneTimeWorkRequestBuilder<SpeedExportWorker>()
            .setInputData(
                workDataOf(
                    SpeedExportWorker.KEY_URI to uri.toString(),
                    SpeedExportWorker.KEY_NAME to displayName,
                    SpeedExportWorker.KEY_DURATION_MS to inputMs,
                    SpeedExportWorker.KEY_SPEED to speed,
                    SpeedExportWorker.KEY_AUDIO_MODE to modeKey
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = SpeedExportUi.Running(0)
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
                        "Speed Changer",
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

            Spacer(Modifier.height(16.dp))

            // ---- speed presets ----
            Text(
                "Speed",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedPlanner.PRESETS.forEach { option ->
                    ModePill(
                        text = "${SpeedPlanner.speedLabel(option)}×",
                        selected = speed == option,
                        onClick = { speed = option }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- audio mode ----
            Text(
                "Sound",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SpeedPlanner.AudioMode.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = audioMode == option,
                        onClick = { audioMode = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // ---- before → after readout ----
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                text = if (probing) {
                    "Reading video…"
                } else {
                    "${TimeFormat.timecode(inputMs)} → ${TimeFormat.timecode(outputMs)}" +
                        " at ${SpeedPlanner.speedLabel(speed)}×"
                }
            )
            if (fpsCap != null && !probing) {
                StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    text = "Output frame rate capped at $fpsCap fps"
                )
            }

            Spacer(Modifier.height(8.dp))
            StatusRow(
                color = CutlineColors.StatusAmber,
                text = "Changing speed re-encodes the video — originals stay untouched."
            )
            if (speed < 1f && audioMode == SpeedPlanner.AudioMode.KEEP_PITCH) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Pitch-kept slow motion can sound stretched."
                )
            }
            if (probed != null && probed?.hasAudio == false) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "This video has no sound — the result will be silent."
                )
            }
            if (probed == null && !probing) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Couldn't read that video"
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
                is SpeedExportUi.Idle -> Button(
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
                        if (probing) "Reading video…" else "Change speed",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is SpeedExportUi.Running -> Column(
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
                            "Changing speed… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is SpeedExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ Saved → ${state.savePath}"
                    )
                    if (inputMs > 0L) {
                        val fpsText = fpsCap?.let { " · capped at $it fps" } ?: ""
                        StatusRow(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            text = "${TimeFormat.timecode(inputMs)} \u2192 ${TimeFormat.timecode(outputMs)}" +
                                " \u00b7 ${SpeedPlanner.speedLabel(speed)}\u00d7$fpsText"
                        )
                    }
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
                                "video/mp4"
                            )
                        },
                        onDone = { exportUi = SpeedExportUi.Idle }
                    )
                }

                is SpeedExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = SpeedExportUi.Idle }) {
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

/** Probes duration (shortest-track effective, retriever fallback), fps, audio. */
private fun probeSpeedUi(context: Context, uri: Uri): SpeedProbeUi? {
    var extractor: MediaExtractor? = null
    var pfd: android.os.ParcelFileDescriptor? = null
    return try {
        pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return null
        val source = MediaExtractor()
        extractor = source
        source.setDataSource(pfd.fileDescriptor)

        var hasVideo = false
        var videoDurationMs = 0L
        var frameRate: Float? = null
        var hasAudio = false
        var audioDurationMs: Long? = null
        for (i in 0 until source.trackCount) {
            val format = source.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
            when {
                mime.startsWith("video/") && !hasVideo -> {
                    hasVideo = true
                    videoDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION) / 1000
                    } else {
                        0L
                    }
                    if (format.containsKey("frame-rate")) {
                        frameRate = format.getFloat("frame-rate")
                    }
                }
                mime.startsWith("audio/") && !hasAudio -> {
                    hasAudio = true
                    audioDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION) / 1000
                    } else {
                        null
                    }
                }
            }
        }
        if (!hasVideo) {
            null
        } else {
            var effective = SplitPlanner.shortestTrackMs(
                videoDurationMs.takeIf { it > 0 } ?: 0L,
                audioDurationMs
            )
            if (effective <= 0L) {
                effective = retrieverDurationMs(context, uri)
            }
            if (effective <= 0L) null else SpeedProbeUi(effective, frameRate, hasAudio)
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

