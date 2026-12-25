package com.cutline.app.export

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import androidx.core.app.NotificationCompat
import java.io.File

/**
 * Shared closed-file validation + publishing for every export path (Splitter
 * Fast/Exact, Trimmer Fast/Exact). A clip is only ever published after
 * [probeClip] passes on the finished temp file.
 */
object ClipExportSupport {

    const val CHANNEL_ID = "cutline_export"

    // Tolerance vs the expected (snapped or exact) clip duration:
    // -600 ms .. +2000 ms. Anything clearly truncated, zero-length,
    // corrupted, or badly overrun fails validation.
    private const val MIN_VALID_UNDERSHOOT_MS = 600L
    private const val MAX_VALID_OVERSHOOT_MS = 2_000L

    /**
     * Closed-file validation: re-open the finished clip and require a video
     * track plus a duration consistent with the plan. Green success is only
     * reported after this passes.
     *
     * When [expectedCodedSizes] is given (Rotate & Flip), the coded
     * width/height the container reports must match one candidate — the
     * baked effective size or the input's coded size (metadata-shortcut
     * path). If the container reports no usable dims, the dims check is
     * skipped and duration validation alone decides.
     */
    fun probeClip(
        file: File,
        expectedMs: Long,
        expectedCodedSizes: List<Pair<Int, Int>>? = null
    ): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            val probeExtractor = MediaExtractor()
            probeExtractor.setDataSource(file.absolutePath)
            var hasVideo = false
            var duration = 0L
            var codedWidth = 0
            var codedHeight = 0
            for (i in 0 until probeExtractor.trackCount) {
                val format = probeExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/")) {
                    hasVideo = true
                    duration = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION)
                    } else {
                        0L
                    }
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
                    break
                }
            }
            probeExtractor.release()
            val dimsOk = expectedCodedSizes == null ||
                codedWidth <= 0 || codedHeight <= 0 ||
                expectedCodedSizes.any { (w, h) -> w == codedWidth && h == codedHeight }
            hasVideo && dimsOk &&
                duration > 0 &&
                duration >= (expectedMs - MIN_VALID_UNDERSHOOT_MS) * 1000 &&
                duration <= (expectedMs + MAX_VALID_OVERSHOOT_MS) * 1000
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Moves a validated clip to Movies/Cutline/<base>/ (MediaStore on Q+,
     * files dir before). PR2: when the user picked a custom export folder
     * (SAF), the clip goes to <chosen>/Video/<base>/ instead — any SAF
     * failure falls back to this default path with the temp file intact.
     */
    fun publish(
        context: Context,
        source: File,
        displayName: String,
        baseName: String
    ): Pair<String?, String> {
        val safRoot: DocumentFile? = ExportFolder.safRoot(context)
        if (safRoot != null) {
            val kindFolder: DocumentFile? = ExportFolder.childFolder(safRoot, "Video")
            val targetFolder: DocumentFile? = kindFolder?.let {
                ExportFolder.childFolder(it, baseName)
            }
            val safUri: String? = targetFolder?.let {
                ExportFolder.writeInto(context, it, source, displayName, "video/mp4")
            }
            if (safUri != null) {
                return safUri to "Custom folder/Video/$baseName/$displayName"
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/Cutline/$baseName")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: return legacySave(context, source, displayName, baseName)
            val written = resolver.openOutputStream(outUri)?.use { output ->
                source.inputStream().use { it.copyTo(output) }
            }
            if (written == null) {
                resolver.delete(outUri, null, null)
                return legacySave(context, source, displayName, baseName)
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            outUri.toString() to "Movies/Cutline/$baseName/$displayName"
        } else {
            legacySave(context, source, displayName, baseName)
        }
    }

    /**
     * Publishes one still image exactly like [publish] does for video:
     * API 29+ inserts into MediaStore Images under
     * `Pictures/Cutline/<baseName>` (IS_PENDING-guarded, no permission
     * needed for media we create); any failure falls back to the legacy
     * app-specific Pictures directory (API 24-28, no permission needed).
     */
    fun publishImage(
        context: Context,
        source: File,
        displayName: String,
        baseName: String,
        mimeType: String
    ): Pair<String?, String> {
        val safRoot: DocumentFile? = ExportFolder.safRoot(context)
        if (safRoot != null) {
            val kindFolder: DocumentFile? = ExportFolder.childFolder(safRoot, "Pictures")
            val targetFolder: DocumentFile? = kindFolder?.let {
                ExportFolder.childFolder(it, baseName)
            }
            val safUri: String? = targetFolder?.let {
                ExportFolder.writeInto(context, it, source, displayName, mimeType)
            }
            if (safUri != null) {
                return safUri to "Custom folder/Pictures/$baseName/$displayName"
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Cutline/$baseName")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return legacySave(
                    context, source, displayName, baseName, Environment.DIRECTORY_PICTURES
                )
            val written = resolver.openOutputStream(outUri)?.use { output ->
                source.inputStream().use { it.copyTo(output) }
            }
            if (written == null) {
                resolver.delete(outUri, null, null)
                return legacySave(
                    context, source, displayName, baseName, Environment.DIRECTORY_PICTURES
                )
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            outUri.toString() to "Pictures/Cutline/$baseName/$displayName"
        } else {
            legacySave(context, source, displayName, baseName, Environment.DIRECTORY_PICTURES)
        }
    }

    private fun legacySave(
        context: Context,
        source: File,
        displayName: String,
        baseName: String,
        directory: String = Environment.DIRECTORY_MOVIES
    ): Pair<String?, String> {
        val root = context.getExternalFilesDir(directory)
            ?: context.filesDir
        val dir = File(root, "Cutline/$baseName")
        dir.mkdirs()
        val dest = File(dir, displayName)
        source.copyTo(dest, overwrite = true)
        return null to dest.absolutePath
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Video export",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "Shows progress while Cutline exports clips" }
        manager.createNotificationChannel(channel)
    }

    /** Generic foreground progress notification (permille 0..1000). */
    fun progressNotification(context: Context, title: String, permille: Int): Notification {
        ensureChannel(context)
        val percent = (permille / 10).coerceIn(0, 100)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_sort_by_size)
            .setContentTitle(title)
            .setContentText("$percent% — original preserved")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(1000, permille.coerceIn(0, 1000), false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /**
     * Closed-file validation for extracted audio (Phase 5): the finished
     * file must exist, be non-zero, carry a readable audio track (or a
     * sane RIFF header for WAV), and its duration must sit inside the same
     * −600 ms / +2 s window used for video clips. Green success is only
     * reported after this passes.
     */
    fun probeAudio(file: File, expectedMs: Long, isWav: Boolean): Boolean {
        if (!file.exists() || file.length() <= 0L) return false
        return try {
            val durationMs = if (isWav) wavDurationMs(file) else extractorAudioDurationMs(file)
            durationMs > 0 &&
                durationMs >= expectedMs - MIN_VALID_UNDERSHOOT_MS &&
                durationMs <= expectedMs + MAX_VALID_OVERSHOOT_MS
        } catch (_: Exception) {
            false
        }
    }

    /** Duration (ms) of the first audio track via MediaExtractor, or 0. */
    private fun extractorAudioDurationMs(file: File): Long {
        val probeExtractor = MediaExtractor()
        try {
            probeExtractor.setDataSource(file.absolutePath)
            for (i in 0 until probeExtractor.trackCount) {
                val format = probeExtractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    return if (format.containsKey(MediaFormat.KEY_DURATION)) {
                        format.getLong(MediaFormat.KEY_DURATION) / 1000
                    } else {
                        0L
                    }
                }
            }
            return 0L
        } finally {
            probeExtractor.release()
        }
    }

    /** Duration (ms) from a WAV RIFF header's data chunk, or 0 if unreadable. */
    private fun wavDurationMs(file: File): Long {
        val header = ByteArray(64)
        val read = file.inputStream().use { input ->
            var total = 0
            while (total < header.size) {
                val n = input.read(header, total, header.size - total)
                if (n < 0) break
                total += n
            }
            total
        }
        if (read < 44) return 0L
        fun ascii(offset: Int): String = String(header, offset, 4, Charsets.US_ASCII)
        if (ascii(0) != "RIFF" || ascii(8) != "WAVE") return 0L
        val byteRate = u32le(header, 28)
        if (byteRate <= 0L) return 0L
        var offset = 12
        while (offset + 8 <= read) {
            val chunkId = ascii(offset)
            val chunkSize = u32le(header, offset + 4)
            if (chunkId == "data") {
                return chunkSize * 1000L / byteRate
            }
            // Chunks are word-aligned (padded to even sizes).
            offset += 8 + chunkSize.toInt() + (chunkSize.toInt() and 1)
        }
        return 0L
    }

    private fun u32le(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)

    /**
     * Moves validated audio to Music/Cutline/<base>/ (MediaStore Audio
     * collection on Q+, app files dir before). Returns (contentUri?, path).
     */
    fun publishAudio(
        context: Context,
        source: File,
        displayName: String,
        baseName: String,
        mimeType: String
    ): Pair<String?, String> {
        val safRoot: DocumentFile? = ExportFolder.safRoot(context)
        if (safRoot != null) {
            val kindFolder: DocumentFile? = ExportFolder.childFolder(safRoot, "Audio")
            val targetFolder: DocumentFile? = kindFolder?.let {
                ExportFolder.childFolder(it, baseName)
            }
            val safUri: String? = targetFolder?.let {
                ExportFolder.writeInto(context, it, source, displayName, mimeType)
            }
            if (safUri != null) {
                return safUri to "Custom folder/Audio/$baseName/$displayName"
            }
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
                put(MediaStore.Audio.Media.RELATIVE_PATH, "Music/Cutline/$baseName")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val outUri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: return legacyAudioSave(context, source, displayName, baseName)
            val written = resolver.openOutputStream(outUri)?.use { output ->
                source.inputStream().use { it.copyTo(output) }
            }
            if (written == null) {
                resolver.delete(outUri, null, null)
                return legacyAudioSave(context, source, displayName, baseName)
            }
            values.clear()
            values.put(MediaStore.Audio.Media.IS_PENDING, 0)
            resolver.update(outUri, values, null, null)
            outUri.toString() to "Music/Cutline/$baseName/$displayName"
        } else {
            legacyAudioSave(context, source, displayName, baseName)
        }
    }

    private fun legacyAudioSave(
        context: Context,
        source: File,
        displayName: String,
        baseName: String
    ): Pair<String?, String> {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)
            ?: context.filesDir
        val dir = File(root, "Cutline/$baseName")
        dir.mkdirs()
        val dest = File(dir, displayName)
        source.copyTo(dest, overwrite = true)
        return null to dest.absolutePath
    }
}

/** Raised for any Exact (Transformer) export failure, incl. the stall watchdog. */
class ExactExportException(message: String) : Exception(message)
