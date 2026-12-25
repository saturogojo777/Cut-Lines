package com.cutline.app.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile

/**
 * Custom export folder (SAF, PR2): the user picks ANY folder once via the
 * system document-tree picker; Cutline keeps only the persistable URI
 * permission the system grants for that picker (READ|WRITE) — ZERO broad
 * storage permissions, fully offline. Exports land in a tool subfolder
 * under it (Video/Audio/Pictures per kind, then the per-video base name).
 *
 * Every export path first asks [safRoot]: a persisted tree that is still
 * readable/writable is used; anything else (never chosen, revoked by the
 * user, folder deleted) silently falls back to the classic
 * Movies/Music/Pictures Cutline defaults in ClipExportSupport — exports
 * never fail because of folder state.
 */
object ExportFolder {

    private const val PREFS_NAME = "cutline_export_folder"
    private const val KEY_TREE_URI = "tree_uri"
    private const val KEY_TREE_NAME = "tree_name"

    /** Persisted tree URI + display name, swapped in after the picker returns. */
    fun saveTree(context: Context, treeUri: Uri, displayName: String?) {
        // Revoke the previous grant so we never leak stale permissions.
        persistedUri(context)?.let { previous ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    previous, Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        context.contentResolver.takePersistableUriPermission(
            treeUri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TREE_URI, treeUri.toString())
            .putString(KEY_TREE_NAME, displayName)
            .apply()
    }

    /** Forget the custom folder (Settings → Reset to Default). */
    fun reset(context: Context) {
        persistedUri(context)?.let { previous ->
            runCatching {
                context.contentResolver.releasePersistableUriPermission(
                    previous, Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TREE_URI)
            .remove(KEY_TREE_NAME)
            .apply()
    }

    fun persistedUri(context: Context): Uri? {
        val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TREE_URI, null) ?: return null
        return runCatching { Uri.parse(stored) }.getOrNull()
    }

    /** Human label for Settings ("Cutline" when unset → caller shows "Default"). */
    fun displayName(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TREE_NAME, null)

    /**
     * The live SAF root DocumentFile, or null when no usable custom folder
     * is configured. A tree that no longer answers (revoked/deleted) reads
     * as null so publishing falls back to the default gallery folders.
     */
    fun safRoot(context: Context): DocumentFile? {
        val uri = persistedUri(context) ?: return null
        val root = runCatching { DocumentFile.fromTreeUri(context, uri) }.getOrNull() ?: return null
        return if (runCatching { root.exists() && root.canWrite() }.getOrDefault(false)) {
            root
        } else {
            null
        }
    }

    /**
     * Finds (or creates) [subfolder] directly under the custom root.
     * Returns null on any failure — "-1 = file" shapes from other providers
     * never surface as a half-written publish.
     */
    fun childFolder(root: DocumentFile, subfolder: String): DocumentFile? {
        val existing = root.listFiles().firstOrNull { it.name == subfolder && it.isDirectory }
        if (existing != null) return existing
        return runCatching { root.createDirectory(subfolder) }.getOrNull()
    }

    /**
     * Copies [source] into [folder] under [displayName] via SAF and returns
     * the created document URI string, or null when the write failed (the
     * caller then falls back to the default MediaStore publish — the temp
     * file is still intact because SAF never writes into it).
     */
    fun writeInto(
        context: Context,
        folder: DocumentFile,
        source: java.io.File,
        displayName: String,
        mimeType: String
    ): String? {
        val target = folder.createFile(mimeType, displayName) ?: return null
        val resolver = context.contentResolver
        val wrote = runCatching {
            resolver.openOutputStream(target.uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
                true
            } ?: false
        }.getOrDefault(false)
        if (!wrote) {
            runCatching { DocumentsContract.deleteDocument(resolver, target.uri) }
            return null
        }
        return target.uri.toString()
    }

    /** Tree-document URI for "Open Folder" (system Files app), or null. */
    fun treeUriFor(folder: DocumentFile): Uri? = runCatching {
        val authority = folder.uri.authority ?: "com.android.externalstorage.documents"
        val treeId = DocumentsContract.getTreeDocumentId(folder.uri)
        DocumentsContract.buildTreeDocumentUri(authority, treeId)
    }.getOrNull()
}
