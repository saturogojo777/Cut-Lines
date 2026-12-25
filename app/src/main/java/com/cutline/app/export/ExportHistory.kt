package com.cutline.app.export

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Recent Exports metadata (PR2): a small append-only JSON trail in private
 * storage recording every successful publish — tool, display name, content
 * URI ("" for legacy file paths), saved path, byte size, timestamp, and the
 * media kind. The Projects screen reads it newest-first to offer re-open /
 * share actions. No permission needed (app-private files); the trail is
 * capped so a heavy user never grows unbounded JSON.
 */
object ExportHistory {

    private const val FILE_NAME = "export_history.json"
    private const val MAX_ENTRIES = 200

    /** One recorded export. [contentUri] is "" for pre-Q legacy file paths. */
    data class Entry(
        val tool: String,
        val name: String,
        val contentUri: String,
        val path: String,
        val bytes: Long,
        val kind: String,
        val timestampMs: Long
    )

    private fun file(context: Context) = java.io.File(context.filesDir, FILE_NAME)

    /** Appends one entry (best-effort: history must never break an export). */
    fun record(
        context: Context,
        tool: String,
        name: String,
        contentUri: String,
        path: String,
        bytes: Long,
        kind: String
    ) {
        runCatching {
            val entries = load(context).toMutableList()
            entries.add(
                0,
                Entry(tool, name, contentUri, path, bytes, kind, System.currentTimeMillis())
            )
            val capped = entries.take(MAX_ENTRIES)
            val array = JSONArray()
            for (entry in capped) {
                array.put(
                    JSONObject().apply {
                        put("tool", entry.tool)
                        put("name", entry.name)
                        put("uri", entry.contentUri)
                        put("path", entry.path)
                        put("bytes", entry.bytes)
                        put("kind", entry.kind)
                        put("ts", entry.timestampMs)
                    }
                )
            }
            file(context).writeText(array.toString())
        }
    }

    /** Newest-first entries (empty when nothing was ever exported). */
    fun load(context: Context): List<Entry> {
        val target = file(context)
        if (!target.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(target.readText())
            (0 until array.length()).map { index ->
                val obj = array.getJSONObject(index)
                Entry(
                    tool = obj.optString("tool"),
                    name = obj.optString("name"),
                    contentUri = obj.optString("uri"),
                    path = obj.optString("path"),
                    bytes = obj.optLong("bytes", 0L),
                    kind = obj.optString("kind", "video"),
                    timestampMs = obj.optLong("ts", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }
}
