package com.cutline.app.export

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.cutline.core.video.VideoNamePolicy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Shared picked-video naming for every tool (Home shortcuts, the guided
 * Choose step, and the Merger add-clip flow).
 *
 * Photo Picker URIs on some devices (observed: Oppo A96 / ColorOS 13) give
 * no usable `DISPLAY_NAME`; the URI's last path segment is then the numeric
 * picker id (`…/media/1001251403`), which used to become the export folder
 * name. The resolver accepts a display name only when it is not a bare
 * numeric id ([VideoNamePolicy]) and otherwise generates one clean
 * `Cutline_<yyyyMMdd_HHmmss>` name at pick time. The chosen name is passed
 * unchanged to the tool screens and workers, so folders land at
 * `Movies/Cutline/<real_video_name>/…` (or the user's SAF folder).
 */
object PickedVideoNames {

    fun resolve(context: Context, uri: Uri): String {
        val rawName = queryDisplayName(context, uri)
        return VideoNamePolicy.resolveDisplayName(
            rawName = rawName,
            lastPathSegment = uri.lastPathSegment,
            fallbackName = fallbackName()
        )
    }

    /** `Cutline_20261224_143005` — generated once per pick. */
    fun fallbackName(): String {
        val tag = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return VideoNamePolicy.fallbackName(tag)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        var name: String? = null
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        name = cursor.getString(idx)
                    }
                }
            }
        } catch (_: Exception) {
            // fall through — the policy decides on whatever we have
        }
        return name
    }
}
