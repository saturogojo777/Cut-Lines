package com.cutline.app.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutline.app.ui.logo.CutlineLogo
import com.cutline.app.ui.tools.CutlineTool
import com.cutline.app.ui.tools.ToolIcon

/**
 * Home Tool Hub — Skyline bento layout (chosen theme 07):
 * header, mono eyebrow, quick-preset strip, featured Splitter box,
 * paired tool boxes and an active-pill bottom nav. Tapping any box
 * opens the Photo Picker for that tool; the picked video then lands
 * on the Step 1 "Choose video" screen.
 */
@Composable
fun HomeScreen(
    onVideoPicked: (Uri, String) -> Unit,
    onTrimmerPicked: (Uri, String) -> Unit,
    onRotatePicked: (Uri, String) -> Unit,
    onCropPicked: (Uri, String) -> Unit,
    onAudioPicked: (Uri, String) -> Unit,
    onMergerPicked: (Uri, String) -> Unit,
    onSpeedPicked: (Uri, String) -> Unit,
    onImagesPicked: (Uri, String) -> Unit,
    onCompressorPicked: (Uri, String, String?) -> Unit,
    onGifPicked: (Uri, String) -> Unit,
    onToolClick: (CutlineTool) -> Unit,
    onProjects: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onVideoPicked(uri, displayName(context, uri))
        }
    }
    fun openPicker() {
        pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
    }
    val pickMediaTrimmer = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onTrimmerPicked(uri, displayName(context, uri))
        }
    }
    fun openTrimmerPicker() {
        pickMediaTrimmer.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaRotate = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onRotatePicked(uri, displayName(context, uri))
        }
    }
    fun openRotatePicker() {
        pickMediaRotate.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaCrop = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onCropPicked(uri, displayName(context, uri))
        }
    }
    fun openCropPicker() {
        pickMediaCrop.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onAudioPicked(uri, displayName(context, uri))
        }
    }
    fun openAudioPicker() {
        pickMediaAudio.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaMerger = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onMergerPicked(uri, displayName(context, uri))
        }
    }
    fun openMergerPicker() {
        pickMediaMerger.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaSpeed = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onSpeedPicked(uri, displayName(context, uri))
        }
    }
    fun openSpeedPicker() {
        pickMediaSpeed.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaImages = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onImagesPicked(uri, displayName(context, uri))
        }
    }
    fun openImagesPicker() {
        pickMediaImages.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    // Quick-preset preselection: "whatsapp" / "status60" ride along with
    // the pick so one tap on Home lands on the Compressor with the right
    // mode already chosen (previously the strip promised presets it did
    // not apply). Null = plain Compressor.
    var pendingCompressorPreset by remember { mutableStateOf<String?>(null) }
    val pickMediaCompressor = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onCompressorPicked(uri, displayName(context, uri), pendingCompressorPreset)
        }
        pendingCompressorPreset = null
    }
    fun openCompressorPicker(preset: String? = null) {
        pendingCompressorPreset = preset
        pickMediaCompressor.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val pickMediaGif = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onGifPicked(uri, displayName(context, uri))
        }
    }
    fun openGifPicker() {
        pickMediaGif.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            SkyBottomBar(onHome = {}, onProjects = onProjects, onSettings = onSettings)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            // Header: B&W logo + wordmark + settings gear
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CutlineLogo(Modifier.size(36.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Cutline",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "10 tools · Baghair internet · Original mehfooz",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 10.5.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "VIDEO KE TOOLS",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                letterSpacing = 1.6.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Video ka kaam, asaan tareeqe se.",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 23.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Pehle video chuno — phir jo kaam hai, woh box dabao.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )

            Spacer(Modifier.height(16.dp))

            // Quick-preset strip — straight into the Compressor
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                QuickBox(
                    title = "WhatsApp",
                    sub = "16 MB tak",
                    kind = QuickKind.CHAT,
                    onClick = { openCompressorPicker("whatsapp") },
                    modifier = Modifier.weight(1f)
                )
                QuickBox(
                    title = "Status",
                    sub = "60 sec · 16 MB",
                    kind = QuickKind.CLOCK,
                    onClick = { openCompressorPicker("status60") },
                    modifier = Modifier.weight(1f)
                )
                QuickBox(
                    title = "Chhota karo",
                    sub = "Size kam karo",
                    kind = QuickKind.COMPRESS,
                    onClick = { openCompressorPicker() },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(7.dp))

            // Featured box — Compressor first: shrinking a video for
            // WhatsApp is the #1 job this app is opened for.
            Card(
                onClick = { openCompressorPicker() },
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
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        ToolIcon(
                            tool = CutlineTool.COMPRESSOR,
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            CutlineTool.COMPRESSOR.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            CutlineTool.COMPRESSOR.subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "SAB SE ZYADA USE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(7.dp))

            // Grouped by kaam (job), plain mono headers — a first-time
            // user scans for their job, not for an English tool name.
            SectionHeader("KAATO — HISSA NIKALO")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ToolBox(tool = CutlineTool.SPLITTER, onClick = { openPicker() }, modifier = Modifier.weight(1f))
                ToolBox(tool = CutlineTool.TRIMMER, onClick = { openTrimmerPicker() }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))

            SectionHeader("BADLO")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ToolBox(tool = CutlineTool.ROTATE, onClick = { openRotatePicker() }, modifier = Modifier.weight(1f))
                ToolBox(tool = CutlineTool.CROP, onClick = { openCropPicker() }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ToolBox(tool = CutlineTool.SPEED, onClick = { openSpeedPicker() }, modifier = Modifier.weight(1f))
                ToolBox(tool = CutlineTool.GIF, onClick = { openGifPicker() }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))

            SectionHeader("JODO AUR NIKALO")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                ToolBox(tool = CutlineTool.MERGER, onClick = { openMergerPicker() }, modifier = Modifier.weight(1f))
                ToolBox(tool = CutlineTool.AUDIO, onClick = { openAudioPicker() }, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(7.dp))

            // Video to Images — full-width box with chevron
            Card(
                onClick = { openImagesPicker() },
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
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ToolIcon(
                        tool = CutlineTool.IMAGES,
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            CutlineTool.IMAGES.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            CutlineTool.IMAGES.subtitle,
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    ChevronGlyph(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.5.sp,
        letterSpacing = 1.4.sp,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(bottom = 7.dp)
    )
}

private enum class QuickKind { CHAT, CLOCK, COMPRESS }

@Composable
private fun QuickGlyph(kind: QuickKind, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        fun u(v: Float): Float = v * s
        val stroke = Stroke(width = u(1.8f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            QuickKind.CHAT -> {
                drawRoundRect(
                    color,
                    topLeft = Offset(u(3.5f), u(4.5f)),
                    size = Size(u(17f), u(12f)),
                    cornerRadius = CornerRadius(u(3.5f)),
                    style = stroke
                )
                val tail = Path().apply {
                    moveTo(u(14f), u(16.5f))
                    lineTo(u(14f), u(20f))
                    lineTo(u(9f), u(16.5f))
                    close()
                }
                drawPath(tail, color, style = stroke)
            }
            QuickKind.CLOCK -> {
                drawCircle(color, radius = u(9f), center = Offset(u(12f), u(12f)), style = stroke)
                drawLine(color, Offset(u(12f), u(12f)), Offset(u(12f), u(7f)), u(1.8f), StrokeCap.Round)
                drawLine(color, Offset(u(12f), u(12f)), Offset(u(15.5f), u(14f)), u(1.8f), StrokeCap.Round)
            }
            QuickKind.COMPRESS -> {
                drawLine(color, Offset(u(12f), u(3f)), Offset(u(12f), u(9f)), u(1.8f), StrokeCap.Round)
                val top = Path().apply {
                    moveTo(u(8.5f), u(6f)); lineTo(u(12f), u(9.5f)); lineTo(u(15.5f), u(6f))
                }
                drawPath(top, color, style = stroke)
                drawLine(color, Offset(u(12f), u(21f)), Offset(u(12f), u(15f)), u(1.8f), StrokeCap.Round)
                val bottom = Path().apply {
                    moveTo(u(8.5f), u(18f)); lineTo(u(12f), u(14.5f)); lineTo(u(15.5f), u(18f))
                }
                drawPath(bottom, color, style = stroke)
            }
        }
    }
}

@Composable
private fun ChevronGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 24f
        fun u(v: Float): Float = v * s
        val path = Path().apply {
            moveTo(u(9f), u(5f))
            lineTo(u(16f), u(12f))
            lineTo(u(9f), u(19f))
        }
        drawPath(
            path, color,
            style = Stroke(width = u(2f), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun QuickBox(
    title: String,
    sub: String,
    kind: QuickKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(Modifier.padding(10.dp)) {
            QuickGlyph(
                kind = kind,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(
                sub,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ToolBox(tool: CutlineTool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(Modifier.padding(12.dp)) {
            ToolIcon(
                tool = tool,
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                tool.title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                tool.subtitle,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SkyBottomBar(onHome: () -> Unit, onProjects: () -> Unit, onSettings: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SkyNavItem(Icons.Filled.Home, "Home", selected = true, onClick = onHome)
            SkyNavItem(Icons.Filled.List, "Projects", selected = false, onClick = onProjects)
            SkyNavItem(Icons.Filled.Settings, "Settings", selected = false, onClick = onSettings)
        }
    }
}

@Composable
private fun SkyNavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val pillBg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    val tint = if (selected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(pillBg)
                .padding(horizontal = 14.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 10.sp,
            color = tint,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

private fun displayName(context: Context, uri: Uri): String =
    com.cutline.app.export.PickedVideoNames.resolve(context, uri)
