package com.cutline.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutline.app.export.ExportHistory
import com.cutline.app.ui.tools.CutlineTool
import com.cutline.app.ui.tools.ToolIcon
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Stepper shown at the top of Steps 1–2 (Skyline flow):
 * 1 Choose → 2 Settings → 3 Export. Completed steps get a filled
 * accent circle with a check, the current step a filled number,
 * upcoming steps stay outlined.
 */
@Composable
fun StepHeader(current: Int, modifier: Modifier = Modifier) {
    val labels = listOf("Choose", "Settings", "Export")
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        labels.forEachIndexed { index, label ->
            val step = index + 1
            val done = step < current
            val active = step == current
            val circleModifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    if (step <= current) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface
                )
                .then(
                    if (step <= current) Modifier
                    else Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )
            Box(circleModifier, contentAlignment = Alignment.Center) {
                if (done) {
                    Icon(
                        Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                } else {
                    Text(
                        text = "$step",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                color = if (active) MaterialTheme.colorScheme.onBackground
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
            if (step < labels.size) {
                Box(
                    Modifier
                        .padding(horizontal = 8.dp)
                        .weight(1f)
                        .height(2.dp)
                        .background(
                            if (done) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }
    }
}

private data class ChosenVideoMeta(
    val durationMs: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String = ""
)

/**
 * Step 1 of the Skyline flow — "Choose video": the picked video first
 * (preview + name + size visible), an honest Change option, recent
 * exports as one-tap re-picks, then a single sticky Continue.
 * No device scan and no media permission: only the Photo Picker pick
 * and the app's own export history are shown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChooseVideoScreen(
    tool: CutlineTool,
    uri: Uri,
    displayName: String,
    onBack: () -> Unit,
    onVideoChanged: (Uri, String) -> Unit,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    var meta by remember { mutableStateOf<ChosenVideoMeta?>(null) }
    var thumbnail by remember { mutableStateOf<Bitmap?>(null) }
    var recent by remember { mutableStateOf<List<ExportHistory.Entry>>(emptyList()) }
    val recentThumbs = remember { mutableStateMapOf<String, Bitmap?>() }
    val recentDurations = remember { mutableStateMapOf<String, Long>() }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { picked: Uri? ->
        if (picked != null) {
            onVideoChanged(picked, chooseDisplayName(context, picked))
        }
    }

    LaunchedEffect(uri) {
        val loaded = withContext(Dispatchers.IO) { loadChosenMeta(context, uri) }
        meta = loaded.first
        thumbnail = loaded.second
    }
    LaunchedEffect(Unit) {
        recent = withContext(Dispatchers.IO) {
            ExportHistory.load(context)
                .filter { it.kind == "video" && it.contentUri.isNotBlank() }
                .take(6)
        }
    }

    LaunchedEffect(recent) {
        recent.forEach { entry ->
            if (entry.contentUri !in recentThumbs) {
                val loaded = withContext(Dispatchers.IO) {
                    loadThumbAndDuration(context, entry.contentUri)
                }
                recentThumbs[entry.contentUri] = loaded.first
                recentDurations[entry.contentUri] = loaded.second
            }
        }
    }

    val metaLine = remember(meta) {
        val m = meta
        if (m == null) {
            "Reading video info…"
        } else {
            val parts = mutableListOf<String>()
            val shortMime = when (m.mimeType.substringAfter('/', "").lowercase(Locale.US)) {
                "mp4" -> "MP4"
                "webm" -> "WEBM"
                "3gpp" -> "3GP"
                "quicktime" -> "MOV"
                "x-matroska" -> "MKV"
                else -> ""
            }
            if (shortMime.isNotBlank()) parts += shortMime
            if (m.width > 0 && m.height > 0) parts += "${m.width}×${m.height}"
            if (m.sizeBytes > 0) {
                parts += String.format(Locale.US, "%.1f MB", m.sizeBytes / 1_000_000.0)
            }
            if (m.durationMs > 0) parts += fmtMetaDuration(m.durationMs)
            parts.joinToString(" · ").ifBlank { "Info unavailable" }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Choose video", fontWeight = FontWeight.SemiBold, fontSize = 17.sp) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.padding(end = 16.dp)
                    ) {
                        Text(
                            text = tool.title.uppercase(Locale.US),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                androidx.compose.material3.Button(
                    onClick = onContinue,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text("→", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "✓ $displayName · selected",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            StepHeader(current = 1)
            Spacer(Modifier.height(14.dp))

            val heroMeta = meta
            val heroRatio = if (heroMeta != null && heroMeta.width > 0 && heroMeta.height > 0) {
                (heroMeta.width.toFloat() / heroMeta.height).coerceIn(0.5f, 2.39f)
            } else {
                16f / 9f
            }

            // Selected video hero — video first, size visible
            Card(
                shape = RoundedCornerShape(10.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp, MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(heroRatio)
                            .background(Color.Black)
                    ) {
                        val bmp = thumbnail
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Selected video preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (meta == null) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(26.dp),
                                            color = Color.White,
                                            strokeWidth = 2.5.dp
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    Text(
                                        if (meta == null) "Loading preview…" else "No preview",
                                        color = Color.White,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Selected",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        val dur = meta?.durationMs ?: 0L
                        if (dur > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = fmtMetaDuration(dur),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Column(Modifier.padding(12.dp)) {
                        Text(
                            displayName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            metaLine,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    picker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Change video", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            val chosenMeta = meta
            if (chosenMeta != null &&
                chosenMeta.durationMs <= 0L && chosenMeta.width <= 0 && chosenMeta.sizeBytes <= 0L
            ) {
                // Honest unreadable-video path: the Choose probe uses a
                // retriever; the tools probe again with an extractor and
                // may still succeed, so we warn instead of blocking.
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "This video's info couldn't be read properly — you can still " +
                        "continue; the tool will check it again. If there's a " +
                        "problem, pick a different video.",
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 12.5.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.errorContainer,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(10.dp)
                )
            }

            if (recent.isEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Your recent exports will appear here for one-tap reuse.",
                    fontSize = 12.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (recent.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "RECENT EXPORTS",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                val currentUriStr = uri.toString()
                recent.chunked(3).forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowEntries.forEach { entry ->
                            val entryTool = CutlineTool.entries.firstOrNull { it.title == entry.tool }
                                ?: CutlineTool.SPLITTER
                            val isCurrent = entry.contentUri == currentUriStr
                            val thumb = recentThumbs[entry.contentUri]
                            val durMs = recentDurations[entry.contentUri] ?: 0L
                            val sizePart = if (entry.bytes > 0) {
                                " · " + String.format(Locale.US, "%.1f MB", entry.bytes / 1_000_000.0)
                            } else {
                                ""
                            }
                            val toolLine = entry.tool + sizePart + " · " + fmtRelativeTime(entry.timestampMs)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        onVideoChanged(Uri.parse(entry.contentUri), entry.name)
                                    }
                                    .semantics { contentDescription = "Select ${entry.name}"; selected = isCurrent }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .then(
                                            if (isCurrent) {
                                                Modifier.border(
                                                    2.dp,
                                                    MaterialTheme.colorScheme.primary,
                                                    RoundedCornerShape(8.dp)
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ToolIcon(
                                                tool = entryTool,
                                                modifier = Modifier.size(22.dp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (isCurrent) {
                                        Box(
                                            Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = "Selected",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    if (durMs > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = Color.Black.copy(alpha = 0.55f),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(6.dp)
                                        ) {
                                            Text(
                                                text = fmtMetaDuration(durMs),
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 10.sp,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = entry.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = toolLine,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (rowEntries.size == 1) {
                            Spacer(Modifier.weight(1f))
                            Spacer(Modifier.weight(1f))
                        }
                        if (rowEntries.size == 2) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${tool.title} settings are next — pinned preview, " +
                        "presets, one clear action.",
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun fmtMetaDuration(durationMs: Long): String {
    val totalSec = (durationMs / 1000L).toInt()
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

private fun loadChosenMeta(context: Context, uri: Uri): Pair<ChosenVideoMeta?, Bitmap?> {
    var sizeBytes = 0L
    try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) sizeBytes = c.getLong(0)
        }
    } catch (_: Exception) {
        sizeBytes = 0L
    }
    val retriever = MediaMetadataRetriever()
    var meta = ChosenVideoMeta(0L, sizeBytes, 0, 0)
    var bitmap: Bitmap? = null
    try {
        retriever.setDataSource(context, uri)
        val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
        val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
            ?.toIntOrNull() ?: 0
        val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
            ?.toIntOrNull() ?: 0
        val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIME_TYPE) ?: ""
        meta = ChosenVideoMeta(dur, sizeBytes, w, h, mime)
        val frame = retriever.getFrameAtTime(
            1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        )
        if (frame != null) {
            bitmap = if (frame.width > 640) {
                val nh = (frame.height * 640f / frame.width).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(frame, 640, nh, true)
            } else {
                frame
            }
        }
    } catch (_: Exception) {
        // Keep whatever was probed until the failure point.
    } finally {
        runCatching { retriever.release() }
    }
    return meta to bitmap
}

private fun fmtRelativeTime(timestampMs: Long): String {
    val diffMs = System.currentTimeMillis() - timestampMs
    if (diffMs < 60_000L) return "now"
    val minutes = diffMs / 60_000L
    if (minutes < 60L) return "${minutes}m ago"
    val hours = minutes / 60L
    if (hours < 24L) return "${hours}h ago"
    val days = hours / 24L
    if (days < 30L) return "${days}d ago"
    val sdf = java.text.SimpleDateFormat("d MMM", Locale.US)
    return sdf.format(java.util.Date(timestampMs))
}

private fun loadThumbAndDuration(context: Context, uriStr: String): Pair<Bitmap?, Long> {
    val parsedUri = try {
        Uri.parse(uriStr)
    } catch (_: Exception) {
        return null to 0L
    }
    val retriever = MediaMetadataRetriever()
    var bitmap: Bitmap? = null
    var dur = 0L
    try {
        retriever.setDataSource(context, parsedUri)
        dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
            ?.toLongOrNull() ?: 0L
        val frame = retriever.getFrameAtTime(
            1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC
        )
        if (frame != null) {
            bitmap = if (frame.width > 400) {
                val nh = (frame.height * 400f / frame.width).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(frame, 400, nh, true)
            } else {
                frame
            }
        }
    } catch (_: Exception) {
        // Fall back to icon placeholder in UI.
    } finally {
        runCatching { retriever.release() }
    }
    return bitmap to dur
}

private fun chooseDisplayName(context: Context, uri: Uri): String =
    com.cutline.app.export.PickedVideoNames.resolve(context, uri)
