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

    /** Moves a validated clip to Movies/Cutline/<base>/ (MediaStore on Q+, files dir before). */
    fun publish(
        context: Context,
        source: File,
        displayName: String,
        baseName: String
    ): Pair<String?, String> {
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

    private fun legacySave(
        context: Context,
        source: File,
        displayName: String,
        baseName: String
    ): Pair<String?, String> {
        val root = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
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
}

/** Raised for any Exact (Transformer) export failure, incl. the stall watchdog. */
class ExactExportException(message: String) : Exception(message)
