package com.cutline.core.video

/**
 * Pure policy for turning a picked video URI into a human folder/file base
 * name. Android-free so the rules are JVM-unit-testable.
 *
 * Why this exists (Oppo A96 on-device): Photo Picker URIs look like
 * `content://media/picker/0/com.android.providers.media.photopicker/media/1001251403`.
 * On ColorOS the `DISPLAY_NAME` query returns nothing usable for such URIs,
 * and the old fallback (`uri.lastPathSegment`) turned the export folder into
 * the numeric picker id (`Movies/Cutline/1001251403/…`). A real display name
 * is now accepted only when it is not a bare numeric id; otherwise a clean
 * `Cutline_<timestamp>` name is generated once at pick time and flows through
 * every screen and worker unchanged.
 */
object VideoNamePolicy {

    /** Stem of a file name: everything before the last extension dot. */
    fun stemOf(name: String): String {
        val trimmed = name.trim()
        return if (trimmed.contains('.')) trimmed.substringBeforeLast('.') else trimmed
    }

    /**
     * True when [name] is blank or is just a numeric id (the Photo Picker
     * last path segment, with or without an extension). Such names must
     * never become folder names.
     */
    fun isNumericIdName(name: String?): Boolean {
        if (name.isNullOrBlank()) return true
        val stem = stemOf(name)
        return stem.isNotEmpty() && stem.all { it.isDigit() }
    }

    /** True when [name] is a usable, human display name for a picked video. */
    fun isUsableDisplayName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        if (isNumericIdName(name)) return false
        return name.trim().length >= 2
    }

    /**
     * Picks the first usable candidate ([rawName] from `DISPLAY_NAME`, then
     * the URI's last path segment); falls back to [fallbackName] when both
     * are numeric ids or missing.
     */
    fun resolveDisplayName(
        rawName: String?,
        lastPathSegment: String?,
        fallbackName: String
    ): String = when {
        isUsableDisplayName(rawName) -> rawName!!.trim()
        isUsableDisplayName(lastPathSegment) -> lastPathSegment!!.trim()
        else -> fallbackName
    }

    /** Clean generated name, e.g. `Cutline_20261224_143005` (tag is pre-formatted). */
    fun fallbackName(timestampTag: String): String = "Cutline_$timestampTag"
}
