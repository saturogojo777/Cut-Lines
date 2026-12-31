package com.cutline.app.ui.audio

import com.cutline.app.ui.screens.PlayerAndroidView
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.AudioExtractWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.audio.AudioExtractPlanner
import com.cutline.core.audio.AudioExtractPlanner.OutputFormat
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface AudioExportUi {
    data object Idle : AudioExportUi
    data class Running(val permille: Int) : AudioExportUi
    data class Success(val firstUri: String, val savePath: String, val folderPath: String) :
        AudioExportUi
    data class Failed(val message: String) : AudioExportUi
}

/**
 * Locked Cutline B&W Audio Extractor screen (Phase 5). Photo Picker uri in →
 * source preview + audio facts → format choice (`.m4a` bit-exact copy for
 * AAC, `.wav` decode fallback, MP3 clearly planned) → foreground WorkManager
 * extraction. The original video is never touched.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression (same as Splitter).
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun AudioExtractorScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val baseName = remember(displayName) { SplitPlanner.sanitizeBaseName(displayName) }

    // ---- player (preview only; extraction never depends on playback) ----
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

    // ---- audio probe: track facts + stream bounds ----
    var probed by remember { mutableStateOf<AudioProbe?>(null) }
    LaunchedEffect(uri) {
        probed = withContext(Dispatchers.IO) { probeAudioTrack(context, uri) }
    }
    val audioInfo = probed?.info
    val boundsMs = probed?.boundsMs ?: 0L
    val audioDurationMs = audioInfo?.durationMs ?: 0L

    // ---- transport state ----
    var positionMs by remember { mutableStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    LaunchedEffect(player, boundsMs) {
        while (true) {
            delay(100)
            isPlaying = player.isPlaying
            if (!scrubbing) {
                positionMs = player.currentPosition
                    .coerceIn(0L, boundsMs.takeIf { it > 0 } ?: Long.MAX_VALUE)
            }
        }
    }

    // ---- format + range state ----
    var format by remember { mutableStateOf(OutputFormat.M4A) }
    var fullClip by remember { mutableStateOf(true) }
    var startText by remember { mutableStateOf("0:00") }
    var endText by remember { mutableStateOf("") }
    var hint by remember { mutableStateOf<String?>(null) }

    val m4aCopyable = audioInfo?.mime == AudioExtractPlanner.AAC_MIME
    // AAC sources default to the lossless copy; anything else lands on WAV.
    LaunchedEffect(audioInfo?.mime) {
        if (audioInfo != null && !m4aCopyable && format == OutputFormat.M4A) {
            format = OutputFormat.WAV
        }
    }
    val formatCheck = audioInfo?.let { AudioExtractPlanner.checkFormat(format, it.mime) }

    val startMs = parseClockMs(startText) ?: 0L
    val endMs = parseClockMs(endText) ?: audioDurationMs
    val rangeCheck = if (fullClip) {
        AudioExtractPlanner.CheckResult.Ok
    } else {
        AudioExtractPlanner.validateRange(audioDurationMs, startMs, endMs)
    }
    val rangeError = (rangeCheck as? AudioExtractPlanner.CheckResult.Invalid)?.reason

    // ---- export state ----
    var exportUi by remember { mutableStateOf<AudioExportUi>(AudioExportUi.Idle) }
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
                            "Audio Extractor",
                            info.outputData.getString(AudioExtractWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(AudioExtractWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(AudioExtractWorker.KEY_SAVE_PATH) ?: "",
                            0L,
                            "audio"
                        )
                    }
                    exportUi = AudioExportUi.Success(
                        firstUri = info.outputData.getString(AudioExtractWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(AudioExtractWorker.KEY_SAVE_PATH) ?: "",
                        folderPath = info.outputData.getString(AudioExtractWorker.KEY_FOLDER_PATH)
                            ?: "Music/Cutline/$baseName"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = AudioExportUi.Failed(
                        info.outputData.getString(AudioExtractWorker.KEY_ERROR) ?: "Extraction failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = AudioExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(AudioExtractWorker.KEY_PROGRESS, -1)
                    exportUi = AudioExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val durationArg = audioDurationMs.takeIf { it > 0 } ?: boundsMs
        val startArg = if (fullClip) 0L else startMs
        val endArg = if (fullClip) -1L else endMs
        val request = OneTimeWorkRequestBuilder<AudioExtractWorker>()
            .setInputData(
                workDataOf(
                    AudioExtractWorker.KEY_URI to uri.toString(),
                    AudioExtractWorker.KEY_BASE_NAME to baseName,
                    AudioExtractWorker.KEY_FORMAT to format.extension,
                    AudioExtractWorker.KEY_START_MS to startArg,
                    AudioExtractWorker.KEY_END_MS to endArg,
                    AudioExtractWorker.KEY_DURATION_MS to durationArg
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = AudioExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    val canExtract = probed != null && audioInfo != null &&
        formatCheck is AudioExtractPlanner.CheckResult.Ok &&
        rangeCheck is AudioExtractPlanner.CheckResult.Ok &&
        exportUi is AudioExportUi.Idle

    // ---- UI ----
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Audio Extractor",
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
                IconButton(onClick = { if (player.isPlaying) player.pause() else player.play() }) {
                    PlayPauseGlyph(isPlaying = isPlaying)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "${TimeFormat.timecode(positionMs)} / ${TimeFormat.timecode(boundsMs)}",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    fontSize = 13.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            // ---- audio facts ----
            Text(
                "Audio track",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            when {
                probed == null -> StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    text = "Reading audio track…"
                )
                audioInfo == null -> StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "This video has no audio track to extract"
                )
                else -> Column(Modifier.padding(horizontal = 20.dp)) {
                    InfoRow("Codec", AudioExtractPlanner.codecLabel(audioInfo.mime))
                    InfoRow("Channels", "${audioInfo.channels}")
                    InfoRow(
                        "Sample rate",
                        if (audioInfo.sampleRate > 0) "${audioInfo.sampleRate / 1000} kHz"
                        else "Unknown"
                    )
                    InfoRow("Duration", TimeFormat.timecode(audioInfo.durationMs))
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---- format choice ----
            Text(
                "Format",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FormatPill(
                    text = ".m4a",
                    selected = format == OutputFormat.M4A,
                    enabled = m4aCopyable || probed == null,
                    onClick = {
                        format = OutputFormat.M4A
                        hint = null
                    },
                    modifier = Modifier.weight(1f)
                )
                FormatPill(
                    text = ".wav",
                    selected = format == OutputFormat.WAV,
                    enabled = audioInfo != null,
                    onClick = {
                        format = OutputFormat.WAV
                        hint = null
                    },
                    modifier = Modifier.weight(1f)
                )
                FormatPill(
                    text = "MP3 · soon",
                    selected = false,
                    enabled = false,
                    onClick = {
                        hint = "MP3 arrives in a dedicated update — .m4a and .wav are ready now"
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            when {
                format == OutputFormat.M4A && m4aCopyable -> StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    text = ".m4a copies the audio bit-for-bit — no quality loss, small file."
                )
                format == OutputFormat.WAV && audioInfo != null -> StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    text = ".wav converts the audio — works with every codec, larger file."
                )
            }
            (formatCheck as? AudioExtractPlanner.CheckResult.Invalid)?.let { invalid ->
                if (audioInfo != null) {
                    StatusRow(color = CutlineColors.StatusRed, text = invalid.reason)
                }
            }
            hint?.let { message ->
                StatusRow(color = CutlineColors.StatusAmber, text = message)
            }

            Spacer(Modifier.height(16.dp))

            // ---- range ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "Full clip",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 15.sp
                )
                Switch(
                    checked = fullClip,
                    onCheckedChange = { fullClip = it },
                    enabled = exportUi is AudioExportUi.Idle
                )
            }
            if (!fullClip) {
                Row(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text("Start (MM:SS)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = {
                            Text(
                                "End (${TimeFormat.timecode(audioDurationMs)})"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                rangeError?.let { message ->
                    StatusRow(color = CutlineColors.StatusRed, text = message)
                }
            }

            Spacer(Modifier.height(20.dp))

            // ---- CTA / progress / result ----
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
            ) {
            when (val state = exportUi) {
                is AudioExportUi.Idle -> Button(
                    onClick = { startExport() },
                    enabled = canExtract,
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
                    Text(
                        if (probed == null) "Reading audio track…" else "Extract audio",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is AudioExportUi.Running -> Column(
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

                is AudioExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    val location = if (state.firstUri.isEmpty() && state.savePath.isNotBlank()) {
                        state.savePath
                    } else {
                        state.folderPath
                    }
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ Audio saved → $location"
                    )
                    ExportResultActions(
                        onShare = {
                            ExportShare.shareOne(
                                context, state.firstUri, state.savePath,
                                state.savePath.substringAfterLast('/').ifBlank { displayName }
                            )
                        },
                        onOpenFolder = {
                            OpenFolder.open(context, state.firstUri, state.folderPath, format.mimeType)
                        },
                        onOpenFile = if (state.firstUri.isNotEmpty()) {
                            {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(state.firstUri), format.mimeType)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(intent) }
                            }
                        } else {
                            null
                        },
                        onDone = { exportUi = AudioExportUi.Idle }
                    )
                }

                is AudioExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = AudioExportUi.Idle }) {
                        Text("Try again", fontSize = 13.sp)
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Your original video is never changed.",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// --------------------------------------------------------------- helpers

@Composable
private fun PlayPauseGlyph(isPlaying: Boolean) {
    val tint = MaterialTheme.colorScheme.onBackground
    Canvas(Modifier.size(24.dp)) {
        if (isPlaying) {
            val barWidth = size.width * 0.16f
            val barHeight = size.height * 0.62f
            val top = (size.height - barHeight) / 2f
            drawRect(tint, Offset(size.width * 0.26f, top), Size(barWidth, barHeight))
            drawRect(tint, Offset(size.width * 0.58f, top), Size(barWidth, barHeight))
        } else {
            val path = Path().apply {
                moveTo(size.width * 0.32f, size.height * 0.2f)
                lineTo(size.width * 0.32f, size.height * 0.8f)
                lineTo(size.width * 0.8f, size.height * 0.5f)
                close()
            }
            drawPath(path, tint)
        }
    }
}

@Composable
private fun FormatPill(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onBackground.copy(alpha = if (enabled) 0.65f else 0.35f)
    }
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

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
            fontSize = 13.sp
        )
        Text(
            value,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

/** Parses "SS" or "MM:SS" into milliseconds; null when malformed. */
private fun parseClockMs(text: String): Long? {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return null
    return try {
        val parts = trimmed.split(":")
        when (parts.size) {
            1 -> parts[0].toLong() * 1000L
            2 -> (parts[0].toLong() * 60L + parts[1].toLong()) * 1000L
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

private data class AudioProbe(
    val info: AudioExtractPlanner.AudioInfo?,
    val boundsMs: Long
)

private fun probeAudioTrack(context: Context, uri: Uri): AudioProbe {
    var videoMs = 0L
    var audioMs: Long? = null
    var info: AudioExtractPlanner.AudioInfo? = null
    try {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: return AudioProbe(null, 0L)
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
                        mime.startsWith("audio/") && info == null -> {
                            audioMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                                format.getLong(MediaFormat.KEY_DURATION) / 1000
                            } else {
                                null
                            }
                            info = AudioExtractPlanner.AudioInfo(
                                mime = mime,
                                channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                    format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                                } else {
                                    0
                                },
                                sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                                    format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                                } else {
                                    0
                                },
                                durationMs = audioMs ?: 0L
                            )
                        }
                    }
                }
            } finally {
                extractor.release()
            }
        }
    } catch (_: Exception) {
        return AudioProbe(info, 0L)
    }
    return AudioProbe(info, SplitPlanner.shortestTrackMs(videoMs, audioMs))
}
