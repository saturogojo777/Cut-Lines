package com.cutline.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/**
 * 1-tap share for every completed export (PR2 retention): shares the
 * published content URI when one exists (MediaStore/SAF — receiving apps
 * read it via the normal per-URI grant), otherwise wraps the legacy file
 * in this app's FileProvider. Multi-part exports share several clips at
 * once via ACTION_SEND_MULTIPLE.
 *
 * Fully offline: a share Intent only hands the file to an app the user
 * picks — Cutline itself never touches the network.
 */
object ExportShare {

    const val AUTHORITY = "com.cutline.app.fileprovider"

    /** Share-intent type from the file extension (mp4/m4a/wav/jpg/png/gif). */
    fun mimeForDisplayName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
        "mp4", "mov", "mkv", "webm" -> "video/mp4"
        "m4a", "aac" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        else -> "application/octet-stream"
    }

    /**
     * Best shareable URI for a saved path: the published [contentUri] always
     * wins; legacy absolute paths go through FileProvider so other apps can
     * open them despite scoped storage.
     */
    fun shareUri(context: Context, contentUri: String?, path: String, displayName: String): Uri? {
        if (!contentUri.isNullOrBlank()) {
            return runCatching { Uri.parse(contentUri) }.getOrNull()
        }
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return runCatching { FileProvider.getUriForFile(context, AUTHORITY, file) }.getOrNull()
    }

    /** ACTION_VIEW for a single export (Projects re-open; no-op if unshareable). */
    fun openOne(context: Context, contentUri: String?, path: String, displayName: String) {
        val uri = shareUri(context, contentUri, path, displayName) ?: return
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeForDisplayName(displayName))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
    }

    /** ACTION_SEND for a single export (no-op when nothing shareable exists). */
    fun shareOne(context: Context, contentUri: String?, path: String, displayName: String) {
        val uri = shareUri(context, contentUri, path, displayName) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeForDisplayName(displayName)
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    }

    /** ACTION_SEND_MULTIPLE for multi-part exports (splitter/frames). */
    fun shareMany(context: Context, items: List<Pair<String?, String>>, displayNames: List<String>) {
        val uris = items.mapIndexedNotNull { index, (contentUri, path) ->
            shareUri(context, contentUri, path, displayNames.getOrElse(index) { path })
        }
        if (uris.isEmpty()) return
        val type = if (uris.size == 1) {
            mimeForDisplayName(displayNames.firstOrNull() ?: "")
        } else {
            "video/mp4"
        }
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            this.type = type
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    }
}
