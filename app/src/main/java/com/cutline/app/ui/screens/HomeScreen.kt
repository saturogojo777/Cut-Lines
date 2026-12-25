package com.cutline.app.ui.screens

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutline.app.ui.logo.CutlineLogo
import com.cutline.app.ui.theme.CutlineColors
import com.cutline.app.ui.tools.CutlineTool
import com.cutline.app.ui.tools.ToolIcon

/**
 * Home Tool Hub — matches the locked Cutline B&W reference:
 * header, Choose Video card (Photo Picker), feature chips, 10-tool grid, bottom nav.
 * Picking a video navigates into the Splitter (Phase 1).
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
    onCompressorPicked: (Uri, String) -> Unit,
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
    val pickMediaCompressor = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onCompressorPicked(uri, displayName(context, uri))
        }
    }
    fun openCompressorPicker() {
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
    val isDark = isSystemInDarkTheme()
    val cardBg = if (isDark) Color.White else Color.Black
    val cardFg = if (isDark) Color.Black else Color.White

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            CutlineBottomBar(onHome = {}, onProjects = onProjects, onSettings = onSettings)
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Header: logo + wordmark + profile/settings
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CutlineLogo(Modifier.size(34.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Cutline",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { /* Profile screen — later phase */ }) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = "Profile",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            Text(
                text = "All-in-one video tools · Edit with speed",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontSize = 13.sp
            )

            Spacer(Modifier.height(18.dp))

            // Choose Video card (inverted CTA card) — opens the system Photo Picker
            Card(
                onClick = { openPicker() },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg, contentColor = cardFg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Choose Video", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Select from gallery or files",
                            fontSize = 13.sp,
                            color = cardFg.copy(alpha = 0.7f)
                        )
                        Spacer(Modifier.height(14.dp))
                        Row {
                            Pill(text = "No watermark", fg = cardFg)
                            Spacer(Modifier.width(8.dp))
                            Pill(text = "4K Export", fg = cardFg)
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .border(1.5.dp, cardFg, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            tint = cardFg
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Feature chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Fast Processing")
                Chip("No Quality Loss")
                Chip("Free Tools")
            }

            Spacer(Modifier.height(18.dp))

            // 10-tool grid
            CutlineTool.entries.chunked(2).forEach { rowTools ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowTools.forEach { tool ->
                        ToolCard(
                            tool = tool,
                            onClick = {
                                when (tool) {
                                    CutlineTool.SPLITTER -> openPicker()
                                    CutlineTool.TRIMMER -> openTrimmerPicker()
                                    CutlineTool.ROTATE -> openRotatePicker()
                                    CutlineTool.CROP -> openCropPicker()
                                    CutlineTool.AUDIO -> openAudioPicker()
                                    CutlineTool.MERGER -> openMergerPicker()
                                    CutlineTool.SPEED -> openSpeedPicker()
                                    CutlineTool.IMAGES -> openImagesPicker()
                                    CutlineTool.COMPRESSOR -> openCompressorPicker()
                                    CutlineTool.GIF -> openGifPicker()
                                    else -> onToolClick(tool)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowTools.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Pill(text: String, fg: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, fg.copy(alpha = 0.4f))
    ) {
        Text(
            text = text,
            color = fg,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun Chip(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ToolCard(tool: CutlineTool, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(
        onClick = onClick,
        modifier = modifier.height(104.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp)) {
            ToolIcon(tool = tool, modifier = Modifier.size(22.dp), color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(10.dp))
            Text(tool.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(
                tool.subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun CutlineBottomBar(onHome: () -> Unit, onProjects: () -> Unit, onSettings: () -> Unit) {
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            NavItem(Icons.Filled.Home, "Home", selected = true, onClick = onHome)
            NavItem(Icons.Filled.List, "Projects", selected = false, onClick = onProjects)
            NavItem(Icons.Filled.Settings, "Settings", selected = false, onClick = onSettings)
        }
    }
}

@Composable
private fun NavItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) {
        MaterialTheme.colorScheme.onBackground
    } else {
        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = 11.sp, color = tint, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private fun displayName(context: Context, uri: Uri): String {
    return try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)
            } else {
                uri.lastPathSegment
            }
        } ?: uri.lastPathSegment ?: "video"
    } catch (e: Exception) {
        uri.lastPathSegment ?: "video"
    }
}
