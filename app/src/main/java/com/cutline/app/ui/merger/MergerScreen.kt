package com.cutline.app.ui.merger

import android.Manifest
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.cutline.app.export.MergeExportWorker
import com.cutline.app.export.OpenFolder
import com.cutline.app.export.ExportHistory
import com.cutline.app.export.ExportShare
import com.cutline.app.ui.screens.ExportResultActions
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.core.TimeFormat
import com.cutline.core.merge.MergePlanner
import com.cutline.core.split.SplitPlanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

private sealed interface MergeExportUi {
    data object Idle : MergeExportUi
    data class Running(val permille: Int) : MergeExportUi
    data class Success(val firstUri: String, val savePath: String) : MergeExportUi
    data class Failed(val message: String) : MergeExportUi
}

/** UI-side probed fact set mirroring [MergePlanner.ClipSpec] + the source uri. */
private data class MergeClipUi(
    val uri: Uri,
    val name: String,
    val durationMs: Long,
    val codedWidth: Int,
    val codedHeight: Int,
    val rotationDegrees: Int,
    val hasAudio: Boolean
) {
    fun toSpec(): MergePlanner.ClipSpec = MergePlanner.ClipSpec(
        baseName = name,
        durationMs = durationMs,
        codedWidth = codedWidth,
        codedHeight = codedHeight,
        rotationDegrees = rotationDegrees,
        hasAudio = hasAudio
    )
}

/**
 * Locked Cutline B&W Merger screen (Phase 6). Home-picked first clip in →
 * add/reorder/remove list with probed facts → resolution strategy →
 * foreground WorkManager composition export. Merging re-encodes (mixed
 * sizes/codecs demand it) and says so plainly. Originals never touched.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergerScreen(
    uri: Uri,
    displayName: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    // ---- clip list state ----
    var clips by remember { mutableStateOf<List<MergeClipUi>>(emptyList()) }
    var probing by remember { mutableStateOf(false) }
    var probeError by remember { mutableStateOf<String?>(null) }

    var pendingPick by remember { mutableStateOf<Pair<Uri, String>?>(null) }

    LaunchedEffect(uri) {
        probing = true
        val probed = withContext(Dispatchers.IO) { probeMergeClip(context, uri, displayName) }
        if (probed != null) {
            clips = listOf(probed)
        } else {
            probeError = "Couldn't read that video — pick another one"
        }
        probing = false
    }

    val pickVideo = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked: Uri? ->
        if (picked != null && clips.size < MergePlanner.MAX_CLIPS) {
            val pickedName = queryDisplayName(context, picked)
            probing = true
            probeError = null
            // probed in the composable-launched effect below via pendingPick
            pendingPick = picked to pickedName
        }
    }
    LaunchedEffect(pendingPick) {
        val pick = pendingPick ?: return@LaunchedEffect
        val probed = withContext(Dispatchers.IO) { probeMergeClip(context, pick.first, pick.second) }
        if (probed != null) {
            clips = clips + probed
        } else {
            probeError = "Couldn't read that video — it was not added"
        }
        probing = false
        pendingPick = null
    }

    // ---- planning (pure core) ----
    val specs = clips.map { it.toSpec() }
    val totalMs = MergePlanner.totalDurationMs(specs)
    var preset by remember { mutableStateOf(MergePlanner.ResolutionPreset.MATCH_FIRST) }
    val plannedSize = remember(specs, preset) {
        MergePlanner.resolveOutputSize(specs, preset)
    }
    val silentSegments = MergePlanner.silentSegmentCount(specs)
    val mismatchedOrientation = MergePlanner.mismatchedOrientationCount(specs)
    val canMerge = clips.size >= MergePlanner.MIN_CLIPS && !probing &&
        MergePlanner.validate(specs) is MergePlanner.Validation.Ok

    // ---- export state ----
    var exportUi by remember { mutableStateOf<MergeExportUi>(MergeExportUi.Idle) }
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
                            "Merger",
                            info.outputData.getString(MergeExportWorker.KEY_SAVE_PATH)?.substringAfterLast('/')
                                ?.takeIf { it.isNotBlank() } ?: displayName,
                            info.outputData.getString(MergeExportWorker.KEY_FIRST_URI) ?: "",
                            info.outputData.getString(MergeExportWorker.KEY_SAVE_PATH) ?: "",
                            0L,
                            "video"
                        )
                    }
                    exportUi = MergeExportUi.Success(
                        firstUri = info.outputData.getString(MergeExportWorker.KEY_FIRST_URI) ?: "",
                        savePath = info.outputData.getString(MergeExportWorker.KEY_SAVE_PATH) ?: ""
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.FAILED -> {
                    exportUi = MergeExportUi.Failed(
                        info.outputData.getString(MergeExportWorker.KEY_ERROR) ?: "Merge failed"
                    )
                    pendingWorkId = null
                    break
                }
                WorkInfo.State.CANCELLED -> {
                    exportUi = MergeExportUi.Idle
                    pendingWorkId = null
                    break
                }
                else -> {
                    val pct = info.progress.getInt(MergeExportWorker.KEY_PROGRESS, -1)
                    exportUi = MergeExportUi.Running(pct.coerceAtLeast(0))
                    delay(300)
                }
            }
        }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* progress is always visible in-app; the notification is a bonus */ }

    fun startExport() {
        val presetKey = when (preset) {
            MergePlanner.ResolutionPreset.P1080 -> MergeExportWorker.PRESET_P1080
            MergePlanner.ResolutionPreset.P720 -> MergeExportWorker.PRESET_P720
            MergePlanner.ResolutionPreset.MATCH_FIRST ->
                MergeExportWorker.PRESET_MATCH_FIRST
        }
        val request = OneTimeWorkRequestBuilder<MergeExportWorker>()
            .setInputData(
                workDataOf(
                    MergeExportWorker.KEY_URIS to
                        clips.map { it.uri.toString() }.toTypedArray(),
                    MergeExportWorker.KEY_NAMES to
                        clips.map { it.name }.toTypedArray(),
                    MergeExportWorker.KEY_DURATIONS_MS to
                        clips.map { it.durationMs }.toLongArray(),
                    MergeExportWorker.KEY_PRESET to presetKey
                )
            )
            .build()
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        exportUi = MergeExportUi.Running(0)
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
                        "Merger",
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
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
            Spacer(Modifier.height(16.dp))

            Text(
                "Clips (${clips.size}/${MergePlanner.MAX_CLIPS})",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))

            when {
                probing && clips.isEmpty() -> StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    text = "Reading video…"
                )
                clips.isEmpty() -> StatusRow(
                    color = CutlineColors.StatusRed,
                    text = "No readable video yet — go back and pick one"
                )
                else -> Column(
                    Modifier.padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    clips.forEachIndexed { index, clip ->
                        ClipRow(
                            index = index,
                            clip = clip,
                            isFirst = index == 0,
                            isLast = index == clips.lastIndex,
                            enabled = exportUi is MergeExportUi.Idle && !probing,
                            // Direct index swaps keep duplicate clips (same file added
                            // twice) identity-safe; MergePlanner's move functions carry
                            // the same tested semantics for ClipSpec lists.
                            onMoveUp = {
                                if (index > 0) {
                                    val reordered = clips.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index - 1, item)
                                    clips = reordered
                                }
                            },
                            onMoveDown = {
                                if (index < clips.lastIndex) {
                                    val reordered = clips.toMutableList()
                                    val item = reordered.removeAt(index)
                                    reordered.add(index + 1, item)
                                    clips = reordered
                                }
                            },
                            onRemove = { clips = clips.filterIndexed { i, _ -> i != index } }
                        )
                    }
                }
            }
            if (probing && clips.isNotEmpty()) {
                StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    text = "Reading clip…"
                )
            }
            probeError?.let { message ->
                StatusRow(color = CutlineColors.StatusRed, text = message)
            }
            if (clips.size == 1) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "Add at least one more video to merge"
                )
            }
            if (clips.size >= MergePlanner.MAX_CLIPS) {
                StatusRow(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                    text = "Maximum is ${MergePlanner.MAX_CLIPS} clips"
                )
            }

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    pickVideo.launch(
                        androidx.activity.result.PickVisualMediaRequest(
                            ActivityResultContracts.PickVisualMedia.VideoOnly
                        )
                    )
                },
                enabled = clips.size < MergePlanner.MAX_CLIPS &&
                    exportUi is MergeExportUi.Idle && !probing,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Video", fontSize = 14.sp)
            }

            Spacer(Modifier.height(18.dp))

            // ---- resolution strategy ----
            Text(
                "Output resolution",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MergePlanner.ResolutionPreset.entries.forEach { option ->
                    ModePill(
                        text = option.label,
                        selected = preset == option,
                        onClick = { preset = option },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            StatusRow(
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                text = "Output ${plannedSize.width}×${plannedSize.height} · total ${TimeFormat.timecode(totalMs)}"
            )

            Spacer(Modifier.height(10.dp))
            StatusRow(
                color = CutlineColors.StatusAmber,
                text = "Merging re-encodes the video — quality is preserved, " +
                    "but big files take longer. Originals stay untouched."
            )
            if (silentSegments > 0) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "$silentSegments clip(s) have no sound — those parts will be silent."
                )
            }
            if (mismatchedOrientation > 0) {
                StatusRow(
                    color = CutlineColors.StatusAmber,
                    text = "$mismatchedOrientation clip(s) are portrait/landscape while the first " +
                        "clip is the other way — they will be letterboxed into the " +
                        "${plannedSize.width}×${plannedSize.height} frame."
                )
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
                is MergeExportUi.Idle -> Button(
                    onClick = { startExport() },
                    enabled = canMerge,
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
                            probing -> "Video parha ja raha hai…"
                            clips.size < MergePlanner.MIN_CLIPS ->
                                "Videos jodo (${clips.size} video)"
                            else -> "${clips.size} videos jod kar ek banao"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                is MergeExportUi.Running -> Column(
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
                            "Merging… ${state.permille / 10}%",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        TextButton(onClick = { cancelExport() }) {
                            Text("Cancel", color = CutlineColors.StatusRed, fontSize = 13.sp)
                        }
                    }
                }

                is MergeExportUi.Success -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    val location = if (state.firstUri.isEmpty() && state.savePath.isNotBlank()) {
                        state.savePath
                    } else {
                        state.savePath.substringBeforeLast('/', "")
                    }
                    StatusRow(
                        color = CutlineColors.StatusGreen,
                        text = "✓ Merged video saved → $location"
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
                                "video/mp4"
                            )
                        },
                        onDone = { exportUi = MergeExportUi.Idle }
                    )
                }

                is MergeExportUi.Failed -> Column(
                    Modifier
                        .padding(horizontal = 20.dp)
                        .fillMaxWidth()
                ) {
                    StatusRow(color = CutlineColors.StatusRed, text = "✗ ${state.message}")
                    TextButton(onClick = { exportUi = MergeExportUi.Idle }) {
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
private fun ClipRow(
    index: Int,
    clip: MergeClipUi,
    isFirst: Boolean,
    isLast: Boolean,
    enabled: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val display = MergePlanner.displaySize(clip.toSpec())
    val facts = buildString {
        append(TimeFormat.timecode(clip.durationMs))
        append(" · ")
        append("${display.width}×${display.height}")
        append(" · ")
        append(if (clip.hasAudio) "Sound" else "No sound")
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${index + 1}",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    clip.name,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    facts,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f),
                    fontSize = 12.sp
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = onMoveUp, enabled = enabled && !isFirst) {
                Text("Move up", fontSize = 12.sp)
            }
            TextButton(onClick = onMoveDown, enabled = enabled && !isLast) {
                Text("Move down", fontSize = 12.sp)
            }
            TextButton(onClick = onRemove, enabled = enabled) {
                Text("Remove", color = CutlineColors.StatusRed, fontSize = 12.sp)
            }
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

private fun queryDisplayName(context: Context, uri: Uri): String =
    com.cutline.app.export.PickedVideoNames.resolve(context, uri)

/** Probes one clip for the list UI (mirrors the worker's probe facts). */
private fun probeMergeClip(context: Context, uri: Uri, name: String): MergeClipUi? {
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
                    codedWidth = if (format.containsKey(MediaFormat.KEY_WIDTH)) {
                        format.getInteger(MediaFormat.KEY_WIDTH)
                    } else {
                        0
                    }
                    codedHeight = if (format.containsKey(MediaFormat.KEY_HEIGHT)) {
                        format.getInteger(MediaFormat.KEY_HEIGHT)
                    } else {
                        0
                    }
                    rotation = if (format.containsKey(MediaFormat.KEY_ROTATION)) {
                        format.getInteger(MediaFormat.KEY_ROTATION)
                    } else {
                        0
                    }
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
            if (effective <= 0L) null else MergeClipUi(
                uri = uri,
                name = name,
                durationMs = effective,
                codedWidth = codedWidth,
                codedHeight = codedHeight,
                rotationDegrees = rotation,
                hasAudio = hasAudio
            )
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
