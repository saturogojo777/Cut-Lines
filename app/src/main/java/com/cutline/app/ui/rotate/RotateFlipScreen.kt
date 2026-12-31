package com.cutline.app.ui.rotate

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.exoplayer.ExoPlayer
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.RotateExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.rotate.RotatePlanner
import com.cutline.core.split.SplitPlanner
import com.cutline.core.trim.TrimPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface RotateExportUi {
    data object Idle : RotateExportUi
    data class Running(val permille: Int) : RotateExportUi
    data class Success(val savePath: String, val firstUri: String = "") : RotateExportUi
    data class Failed(val message: String) : RotateExportUi
}

private data class ProbedVideo(
    val codedWidth: Int,
    val codedHeight: Int,
    val rotationDegrees: Int,
    val durationMs: Long
)

/**
 * Phase 3 Rotate & Flip — live transformed preview (same
 * ScaleAndRotateTransformation parameters as the export: flip first, rotate
 * second), 0°/90°/180°/270° clockwise buttons, Flip H/V toggles, Reset, and
 * an input→output readout. `Save Corrected Copy` re-encodes via a foreground
 * WorkManager worker into `Movies/Cutline/<name>/`; the original is never
 * touched and the re-encode is disclosed plainly (no lossless claim).
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(ExperimentalMaterial3Api::class, UnstableApi::class)
@Composable
fun RotateFlipScreen(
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

    // ---- transform state ----
    var transform by remember { mutableStateOf(RotatePlanner.TransformState()) }
    val effectiveSize = displaySize?.let {
        RotatePlanner.effectiveSize(it.width, it.height, transform)
    }

    // Preview uses the identical effect parameters as the export.
    LaunchedEffect(transform, displaySize) {
        val factors = if (displaySize != null) {
            RotatePlanner.scaleFactors(displaySize.width, displaySize.height, transform)
        } else {
            RotatePlanner.ScaleFactors(
                scaleX = if (transform.flipHorizontal) -1f else 1f,
                scaleY = if (transform.flipVertical) -1f else 1f
            )
        }
        val effect = ScaleAndRotateTransformation.Builder()
            .setScale(factors.scaleX, factors.scaleY)
            .setRotationDegrees(RotatePlanner.sartRotationDegrees(transform))
            .build()
        player.setVideoEffects(listOf<Effect>(effect))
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
    var exportUi by remember { mutableStateOf<RotateExportUi>(RotateExportUi.Idle) }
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
                            "Rotate & Flip",
                            info.outputData.getString(RotateExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(RotateExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(RotateExportWorker.KEY_SAVE_PATH) ?: "",
                            0L,
                            "video"
                        )
                    }
                    exportUi = RotateExportUi.Success(
                        savePath = info.outputData.getString(RotateExportWorker.KEY_SAVE_PATH) ?: "",
                        firstUri = info.outputData.getString(RotateExportWorker.KEY_FIRST_URI) ?: ""
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = RotateExportUi.Failed(
                        info.outputData.getString(RotateExportWorker.KEY_ERROR)
                            ?: "Orientation fix failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = RotateExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(RotateExportWorker.KEY_PROGRESS, -1)
                    exportUi = RotateExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        if (!dimsUsable) return
        val request = OneTimeWorkRequestBuilder<RotateExportWorker>()
            .setInputData(
                workDataOf(
                    RotateExportWorker.KEY_URI to uri.toString(),
                    RotateExportWorker.KEY_BASE_NAME to baseName,
                    RotateExportWorker.KEY_QUARTERS to transform.normalizedQuarters,
                    RotateExportWorker.KEY_FLIP_H to transform.flipHorizontal,
                    RotateExportWorker.KEY_FLIP_V to transform.flipVertical,
                    RotateExportWorker.KEY_DURATION_MS to (probed?.durationMs ?: 0L)
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = RotateExportUi.Running(0)
        WorkManager.getInstance(context).enqueue(request)
        pendingWorkId = request.id
    }

    fun cancelExport() {
        val id = pendingWorkId ?: return
        WorkManager.getInstance(context).cancelWorkById(id)
    }

    val exporting = exportUi is RotateExportUi.Running
    val previewRatio = effectiveSize?.let {
        (it.width.toFloat() / it.height.toFloat()).coerceIn(0.2f, 5f)
    } ?: (16f / 9f)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Rotate & Flip", fontWeight = FontWeight.Bold) },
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
            if (probed == null) {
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
                    .aspectRatio(previewRatio)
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
            if (probed != null && !dimsUsable) {
                StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "Can't read this video's dimensions — it may be unsupported."
                )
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
                        RotatePauseGlyph(tint = MaterialTheme.colorScheme.onBackground)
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

            // ---- rotation (clockwise, absolute) ----
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (quarters in 0..3) {
                    SegmentPill(
                        text = "${quarters * 90}°",
                        selected = transform.normalizedQuarters == quarters,
                        onClick = {
                            transform = transform.copy(quarterTurns = quarters)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // ---- flips + reset ----
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SegmentPill(
                    text = "Flip Horizontal",
                    selected = transform.flipHorizontal,
                    onClick = {
                        transform = transform.copy(flipHorizontal = !transform.flipHorizontal)
                    },
                    modifier = Modifier.weight(1f)
                )
                SegmentPill(
                    text = "Flip Vertical",
                    selected = transform.flipVertical,
                    onClick = {
                        transform = transform.copy(flipVertical = !transform.flipVertical)
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { transform = RotatePlanner.TransformState() },
                    enabled = !exporting && !transform.isIdentity,
                    modifier = Modifier.weight(1f)
                ) { Text("Reset", fontSize = 13.sp) }
            }

            Spacer(Modifier.height(12.dp))

            // ---- readout ----
            if (displaySize != null && effectiveSize != null) {
                Text(
                    "Input ${displaySize.width}×${displaySize.height} → " +
                        "Output ${effectiveSize.width}×${effectiveSize.height} · " +
                        RotatePlanner.describe(transform),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // ---- honest disclosure ----
            StatusRow(
                color = CutlineColors.StatusAmber,
                text = "Rotate/Flip re-encodes the video — the copy may differ " +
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
                is RotateExportUi.Idle -> Button(
                    onClick = ::startExport,
                    enabled = dimsUsable && !exporting,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Text(
                        "Save corrected copy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                is RotateExportUi.Running -> Column(Modifier.fillMaxWidth()) {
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
                            "Correcting… ${ui.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }
                is RotateExportUi.Success -> Column(Modifier.fillMaxWidth()) {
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
                        onDone = { exportUi = RotateExportUi.Idle }
                    )
                }
                is RotateExportUi.Failed -> Column(Modifier.fillMaxWidth()) {
                    StatusRow(color = CutlineColors.StatusRed, text = ui.message)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { exportUi = RotateExportUi.Idle },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Try again") }
                }
            }

            Spacer(Modifier.height(28.dp))
            }
        }
    }
}

// ---------------------------------------------------------------- shared bits

/** Pause glyph drawn with Canvas (Icons.Filled.Pause is extended-set only). */
@Composable
private fun RotatePauseGlyph(tint: Color) {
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
private fun SegmentPill(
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
