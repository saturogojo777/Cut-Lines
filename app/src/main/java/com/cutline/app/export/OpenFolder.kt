package com.cutline.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.widget.Toast

/**
 * Shared post-export "Open Folder" helper (Phase 5) used by every success
 * screen: Splitter, Trimmer, Rotate & Flip, Crop & Resize, Audio Extractor.
 *
 * Scoped-storage-safe cascade — first step that launches wins, and the
 * button never crashes or dead-ends:
 * 1. Folder view: `ACTION_VIEW` on the external-storage tree document for
 *    the export folder (e.g. `Movies/Cutline/<base>`). Works wherever the
 *    system Files app (or OEM file manager) registered the directory MIME.
 * 2. File view: `ACTION_VIEW` on the published MediaStore content URI.
 * 3. Toast showing the folder path (also the legacy absolute-path case).
 */
object OpenFolder {

    fun open(context: Context, firstUri: String?, folderPath: String, fileMimeType: String) {
        val folder = folderPath.trim()

        // 0) Custom SAF folder: the published document URI lives under the
        //    user's chosen tree — open that tree root (then Video/<base> or
        //    Pictures/<base> inside it) in the system Files app.
        if (folder.startsWith("Custom folder/") && !firstUri.isNullOrBlank()) {
            if (tryOpenTree(context, firstUri)) return
        }

        // 1) The folder itself, via the documents provider (MediaStore-relative path).
        if (folder.isNotEmpty() && !folder.startsWith("/")) {
            val treeUri = runCatching {
                DocumentsContract.buildTreeDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:$folder"
                )
            }.getOrNull()
            if (treeUri != null) {
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(treeUri, "vnd.android.document/directory")
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                if (runCatching { context.startActivity(intent) }.isSuccess) return
            }
        }

        // 2) The exported file's own viewer (MediaStore content URI when present).
        if (!firstUri.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(firstUri), fileMimeType)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) return
        }

        // 3) Honest fallback: tell the user where the file lives.
        val shown = folder.ifBlank { "the Cutline exports folder" }
        Toast.makeText(context, "Saved in $shown", Toast.LENGTH_LONG).show()
    }

    /** Opens the chooser-tree root that owns [documentUriString]; true if launched. */
    private fun tryOpenTree(context: Context, documentUriString: String): Boolean {
        val documentUri = runCatching { Uri.parse(documentUriString) }.getOrNull() ?: return false
        val treeUri = runCatching {
            val authority = documentUri.authority ?: "com.android.externalstorage.documents"
            val treeId = DocumentsContract.getTreeDocumentId(documentUri)
            DocumentsContract.buildTreeDocumentUri(authority, treeId)
        }.getOrNull() ?: return false
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(treeUri, "vnd.android.document/directory")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { context.startActivity(intent) }.isSuccess
    }
}
