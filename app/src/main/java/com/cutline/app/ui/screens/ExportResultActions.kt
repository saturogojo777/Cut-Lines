package com.cutline.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.cutline.app.export.ExportFolder

/**
 * SAF folder picker launcher (PR2): opens the system document-tree picker
 * once and persists the chosen folder via [ExportFolder.saveTree] — the
 * persistable grant is the only permission involved (no broad storage
 * access, fully offline). Returns a launch lambda; [onChanged] fires with
 * the new folder display name (or null when the pick was cancelled/reset).
 */
@Composable
fun rememberChangeExportFolderLauncher(onChanged: (String?) -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val latestOnChanged by rememberUpdatedState(onChanged)
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val name = runCatching { DocumentFile.fromTreeUri(context, uri)?.name }.getOrNull()
            runCatching { ExportFolder.saveTree(context, uri, name) }
                .onSuccess { latestOnChanged(name) }
                .onFailure { latestOnChanged(ExportFolder.displayName(context)) }
        } else {
            latestOnChanged(ExportFolder.displayName(context))
        }
    }
    return { launcher.launch(null) }
}

/**
 * Change Folder / Reset to Default links shown on every success card and in
 * Settings. Reset only appears while a custom folder is active.
 */
@Composable
fun ExportFolderLinks(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var customName by remember { mutableStateOf(ExportFolder.displayName(context)) }
    val changeFolder = rememberChangeExportFolderLauncher { name -> customName = name }
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        TextButton(onClick = { changeFolder() }) { Text("Change folder") }
        if (customName != null) {
            TextButton(onClick = {
                ExportFolder.reset(context)
                customName = null
            }) { Text("Back to default") }
        }
    }
}

/**
 * Standard success-card actions (PR2 retention): 1-tap Share first, then
 * Open Folder (+ optional Open file) and Done, with the export-folder
 * links underneath. Every tool screen uses this so completion never
 * dead-ends at "Saved to …".
 */
@Composable
fun ExportResultActions(
    onShare: () -> Unit,
    onOpenFolder: () -> Unit,
    onDone: () -> Unit,
    onOpenFile: (() -> Unit)? = null,
    doneLabel: String = "Done",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Button(
            onClick = onShare,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) { Text("Share", fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(onClick = onOpenFolder, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                Text("Open folder")
            }
            if (onOpenFile != null) {
                OutlinedButton(onClick = onOpenFile, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                    Text("Open")
                }
            }
            OutlinedButton(onClick = onDone, shape = RoundedCornerShape(50), modifier = Modifier.weight(1f)) {
                Text(doneLabel)
            }
        }
        ExportFolderLinks()
    }
}
