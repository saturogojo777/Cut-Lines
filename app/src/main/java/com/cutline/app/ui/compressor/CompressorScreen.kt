package com.cutline.app.ui.compressor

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
import android.provider.OpenableColumns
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
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.CompressExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.compress.CompressPlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

private sealed interface CompressExportUi {
    data object Idle : CompressExportUi
    data class Running(val permille: Int) : CompressExportUi
    data class Success(
        val firstUri: String,
        val savePath: String,
        val beforeBytes: Long,
        val afterBytes: Long,
        val outWidth: Int = 0,
        val outHeight: Int = 0,
        val encoderName: String = "",
        val requestedKbps: Long = 0L,
        val actualKbps: Long = 0L
    ) : CompressExportUi
    data class Failed(val message: String) : CompressExportUi
}

private data class CompressProbeUi(
    val durationMs: Long,
    val displayWidth: Int,
    val displayHeight: Int,
    val hasAudio: Boolean,
    val fileSizeBytes: Long
)

/**
 * Locked Cutline B&W Compressor screen (Phase 9). Pick a Quality preset or
 * a Target Size, optionally cap the resolution, and re-encode smaller via
 * Media3's encoder factory. The estimate shown is the same
 * [CompressPlanner] math the worker re-runs — labelled approximate,
 * because hardware encoders clamp and VBR spends vary. Original untouched.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun CompressorScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit,
    quickPreset: String? = null
) {
    val context = LocalContext.current

    // ---- player (tap the preview to play/pause) ----
    val player = remember(uri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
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

    // ---- probe: duration, display dims, audio, file size ----
    var probed by remember { mutableStateOf<CompressProbeUi?>(null) }
    var probing by remember { mutableStateOf(true) }
    LaunchedEffect(uri) {
        probed = withContext(Dispatchers.IO) { probeCompressUi(context, uri) }
        probing = false
    }

    // ---- choices ----
    // Home quick boxes preselect ("whatsapp" / "status60" from HomeScreen):
    // one tap lands here with mode/target already set — the strip's promise.
    val presetIsTarget = quickPreset == "whatsapp" || quickPreset == "status60"
    var mode by remember {
        mutableStateOf(
            if (presetIsTarget) CompressPlanner.Mode.TARGET_SIZE else CompressPlanner.Mode.QUALITY
        )
    }
    var quality by remember { mutableStateOf(CompressPlanner.QualityPreset.BALANCED) }
    var cap by remember {
        mutableStateOf(
            if (quickPreset == "status60") CompressPlanner.ResolutionCap.P720
            else CompressPlanner.ResolutionCap.ORIGINAL
        )
    }
    var targetPresetMb by remember { mutableStateOf(if (presetIsTarget) 16.0 else 25.0) }
    var statusLimitSec by remember { mutableStateOf<Int?>(if (quickPreset == "status60") 60 else null) }
    var customMb by remember { mutableStateOf(25.0) }
    var useCustom by remember { mutableStateOf(false) }
    val targetMb = if (useCustom) customMb else targetPresetMb

    val facts = probed?.let {
        CompressPlanner.SourceFacts(
            durationMs = it.durationMs,
            fileSizeBytes = it.fileSizeBytes,
            displayWidth = it.displayWidth,
            displayHeight = it.displayHeight,
            hasAudio = it.hasAudio
        )
    }
    val plan = facts?.let { CompressPlanner.plan(mode, quality, targetMb, cap, it) }
    val problems = facts?.let { CompressPlanner.validate(mode, it) } ?: emptyList()
    val canExport = !probing && probed != null && problems.isEmpty() && plan != null

    // ---- export state ----
    var exportUi by remember { mutableStateOf<CompressExportUi>(CompressExportUi.Idle) }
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
                            "Compressor",
                            info.outputData.getString(CompressExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(CompressExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(CompressExportWorker.KEY_SAVE_PATH) ?: "",
                            info.outputData.getLong(CompressExportWorker.KEY_AFTER_BYTES, 0L),
                            "video"
                        )
                    }
                    exportUi = CompressExportUi.Success(
                        firstUri = info.outputData.getString(CompressExportWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(CompressExportWorker.KEY_SAVE_PATH) ?: "",
                        beforeBytes = info.outputData.getLong(CompressExportWorker.KEY_BEFORE_BYTES, -1L),
                        afterBytes = info.outputData.getLong(CompressExportWorker.KEY_AFTER_BYTES, -1L),
                        outWidth = info.outputData.getInt(CompressExportWorker.KEY_OUT_W, 0),
                        outHeight = info.outputData.getInt(CompressExportWorker.KEY_OUT_H, 0),
                        encoderName = info.outputData.getString(CompressExportWorker.KEY_ENCODER_NAME) ?: "",
                        requestedKbps = info.outputData.getLong(CompressExportWorker.KEY_REQUESTED_KBPS, 0L),
                        actualKbps = info.outputData.getLong(CompressExportWorker.KEY_ACTUAL_KBPS, 0L)
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = CompressExportUi.Failed(
                        info.outputData.getString(CompressExportWorker.KEY_ERROR)
                            ?: "Compression failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = CompressExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(CompressExportWorker.KEY_PROGRESS, -1)
                    exportUi = CompressExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val current = facts ?: return
        val qualityKey = when (quality) {
            CompressPlanner.QualityPreset.SMALL -> "small"
            CompressPlanner.QualityPreset.HIGH -> "high"
            CompressPlanner.QualityPreset.BALANCED -> "balanced"
        }
        val capKey = when (cap) {
            CompressPlanner.ResolutionCap.P1080 -> "p1080"
            CompressPlanner.ResolutionCap.P720 -> "p720"
            CompressPlanner.ResolutionCap.P480 -> "p480"
            CompressPlanner.ResolutionCap.ORIGINAL -> "original"
        }
        val request = OneTimeWorkRequestBuilder<CompressExportWorker>()
            .setInputData(
                workDataOf(
                    CompressExportWorker.KEY_URI to uri.toString(),
                    CompressExportWorker.KEY_NAME to displayName,
                    CompressExportWorker.KEY_DURATION_MS to current.durationMs,
                    CompressExportWorker.KEY_MODE to
                        if (mode == CompressPlanner.Mode.TARGET_SIZE) {
                            CompressExportWorker.MODE_TARGET_SIZE
                        } else {
                            CompressExportWorker.MODE_QUALITY
                        },
                    CompressExportWorker.KEY_QUALITY to qualityKey,
                    CompressExportWorker.KEY_TARGET_MB to targetMb.toFloat(),
                    CompressExportWorker.KEY_CAP to capKey
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = CompressExportUi.Running(0)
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
                        "Compressor",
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
            // Preview + settings share ONE scroll column so a swipe
            // starting on the (often huge, portrait) preview scrolls too;
            // only this bottom region scrolled before, so swipes on the
            // preview did nothing. CTA stays pinned below the scroll.
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            Spacer(Modifier.height(16.dp))

            // ---- preview (tap to play/pause) ----
            Box(
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .aspectRatio(videoAspect.coerceIn(0.3f, 3f))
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
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                text = "Tap the preview to play or pause"
            )

            Spacer(Modifier.height(16.dp))

            // ---- source facts readout ----
            val p = probed
            if (p != null) {
                val sizeText = if (p.fileSizeBytes > 0L) {
                    CompressPlanner.formatBytes(p.fileSizeBytes)
                } else {
                    "size unknown"
                }
                val bps = CompressPlanner.sourceBitrateBps(p.fileSizeBytes, p.durationMs)
                val rateText = when {
                    bps <= 0L -> "bitrate unknown"
                    bps >= 1_000_000L -> String.format(Locale.US, "%.1f Mbps", bps / 1_000_000.0)
                    else -> "${bps / 1000} kbps"
                }
                StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    text = "$sizeText · ${p.displayWidth} × ${p.displayHeight} · " +
                        "≈ $rateText · ${TimeFormat.timecode(p.durationMs)}"
                )
            }

            Spacer(Modifier.height(8.dp))

            // ---- mode toggle ----
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModePill(
                    text = "Quality",
                    selected = mode == CompressPlanner.Mode.QUALITY,
                    onClick = { mode = CompressPlanner.Mode.QUALITY },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    text = "Target Size",
                    selected = mode == CompressPlanner.Mode.TARGET_SIZE,
                    onClick = { mode = CompressPlanner.Mode.TARGET_SIZE },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(14.dp))

            if (mode == CompressPlanner.Mode.QUALITY) {
                Text(
                    "Quality preset",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompressPlanner.QualityPreset.entries.forEach { option ->
                        ModePill(
                            text = option.label,
                            selected = quality == option,
                            onClick = { quality = option },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Text(
                    "Target size",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(16.0 to "WhatsApp \u00b7 16 MB", 25.0 to "Email \u00b7 25 MB", 50.0 to "50 MB")
                        .forEach { (mb, label) ->
                            ModePill(
                                text = label,
                                selected = !useCustom && targetPresetMb == mb,
                                onClick = {
                                    useCustom = false
                                    targetPresetMb = mb
                                    statusLimitSec = null
                                }
                            )
                        }
                    ModePill(
                        text = "Custom",
                        selected = useCustom,
                        onClick = { useCustom = true }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModePill(
                        text = "Status \u00b7 60s",
                        selected = statusLimitSec == 60,
                        onClick = {
                            useCustom = false
                            targetPresetMb = 16.0
                            cap = CompressPlanner.ResolutionCap.P720
                            statusLimitSec = 60
                        }
                    )
                    ModePill(
                        text = "Status \u00b7 90s",
                        selected = statusLimitSec == 90,
                        onClick = {
                            useCustom = false
                            targetPresetMb = 16.0
                            cap = CompressPlanner.ResolutionCap.P720
                            statusLimitSec = 90
                        }
                    )
                }
                if (useCustom) {
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                customMb = (customMb - 1.0).coerceAtLeast(CompressPlanner.MIN_TARGET_MB)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("−", fontSize = 16.sp) }
                        Text(
                            "${customMb.toInt()} MB",
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = {
                                customMb = (customMb + 1.0).coerceAtMost(CompressPlanner.MAX_TARGET_MB)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("+", fontSize = 16.sp) }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ---- resolution cap ----
            Text(
                "Resolution",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompressPlanner.ResolutionCap.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = cap == option,
                        onClick = { cap = option }
                    )
                }
            }

            // ---- estimate + honest disclosures ----
            if (probing) {
                StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                    text = "Reading video…"
                )
            } else if (p != null) {
                val currentPlan = plan
                if (currentPlan != null) {
                    val estText = CompressPlanner.formatBytes(currentPlan.estimatedBytes)
                    val fromText = if (p.fileSizeBytes > 0L) {
                        " (from ${CompressPlanner.formatBytes(p.fileSizeBytes)})"
                    } else {
                        ""
                    }
                    StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                        text = "Estimated size ≈ $estText$fromText"
                    )
                    if (currentPlan.alreadySmaller) {
                        StatusRow(
                            color = CutlineColors.StatusAmber,
                            text = "This video is already smaller than the target — " +
                                "re-encoding may not shrink it further."
                        )
                    }
                }
                problems.forEach { problem ->
                    StatusRow(color = CutlineColors.StatusRed, text = problem)
                }
                val limitSec = statusLimitSec
                if (limitSec != null && p.durationMs > limitSec * 1000L) {
                    StatusRow(
                        color = CutlineColors.StatusAmber,
                        text = "Status videos are limited to ${limitSec}s \u2014 this clip is longer, " +
                            "so trim it first for a true status."
                    )
                }
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Estimate only — hardware encoders vary."
                )
                if (!p.hasAudio) {
                    StatusRow(
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                        text = "This video has no sound."
                    )
                }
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
                is CompressExportUi.Idle -> Button(
                    onClick = { startExport() },
                    enabled = canExport,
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
                        when {
                            probing -> "Reading video…"
                            mode == CompressPlanner.Mode.TARGET_SIZE ->
                                if (targetMb % 1.0 == 0.0) {
                                    "Shrink to ${targetMb.toInt()} MB"
                                } else {
                                    "Shrink to $targetMb MB"
                                }
                            else -> "Compress"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is CompressExportUi.Running -> Column(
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
                            "Compressing… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is CompressExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ Saved → ${state.savePath}"
                    )
                    if (state.beforeBytes > 0L && state.afterBytes > 0L) {
                        StatusRow(
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            text = buildString {
                                append("${CompressPlanner.formatBytes(state.beforeBytes)} \u2192 ")
                                append(CompressPlanner.formatBytes(state.afterBytes))
                                if (state.afterBytes < state.beforeBytes && state.beforeBytes > 0L) {
                                    val savedPct =
                                        (state.beforeBytes - state.afterBytes) * 100 / state.beforeBytes
                                    append(" \u00b7 \u2212$savedPct%")
                                }
                                if (state.outWidth > 0 && state.outHeight > 0) {
                                    append(" \u00b7 ${state.outWidth}\u00d7${state.outHeight}")
                                }
                                val durationMs = probed?.durationMs ?: 0L
                                if (durationMs > 0L) {
                                    append(" \u00b7 ${TimeFormat.timecode(durationMs)}")
                                }
                            }
                        )
                        if (state.afterBytes >= state.beforeBytes) {
                            StatusRow(
                                color = CutlineColors.StatusAmber,
                                text = "The result isn't smaller — the encoder needed more room than expected."
                            )
                        }
                        if (state.encoderName.isNotBlank() && state.requestedKbps > 0L) {
                            // Beta diagnostic: proves which encoder ran and
                            // whether the requested bitrate reached it.
                            StatusRow(
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                text = "Encoder ${state.encoderName} \u00b7 requested ~${state.requestedKbps} kbps" +
                                    if (state.actualKbps > 0L) {
                                        " \u00b7 actual ~${state.actualKbps} kbps"
                                    } else {
                                        ""
                                    }
                            )
                        }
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
                        onDone = { exportUi = CompressExportUi.Idle }
                    )
                }

                is CompressExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = CompressExportUi.Idle }) {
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

/** Probes duration (shortest-track effective, retriever fallback), display dims, audio, size. */
private fun probeCompressUi(context: Context, uri: Uri): CompressProbeUi? {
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
                    videoDurationMs = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION) / 1000
                    } else {
                        0L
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
            if (effective <= 0L) {
                null
            } else {
                val swapped = rotation == 90 || rotation == 270
                CompressProbeUi(
                    durationMs = effective,
                    displayWidth = if (swapped) codedHeight else codedWidth,
                    displayHeight = if (swapped) codedWidth else codedHeight,
                    hasAudio = hasAudio,
                    fileSizeBytes = querySizeBytes(context, uri)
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

/** Container size via the SIZE column, then the asset descriptor; -1 when unknown. */
private fun querySizeBytes(context: Context, uri: Uri): Long {
    try {
        context.contentResolver.query(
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
        context.contentResolver.openAssetFileDescriptor(uri, "r")
            ?.use { it.length } ?: -1L
    } catch (_: Exception) {
        -1L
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
