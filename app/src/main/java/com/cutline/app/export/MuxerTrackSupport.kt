package com.cutline.app.export

import android.media.MediaFormat
import android.media.MediaMuxer

/**
 * Shared `MediaMuxer.addTrack` safety for every Fast stream-copy path
 * (Splitter, Trimmer-Fast, Audio-M4A).
 *
 * The extractor's raw track format is tried first (it is correct on most
 * devices). When the muxer rejects it — vendor-specific keys are the usual
 * cause — the track is retried once with a whitelisted copy carrying only
 * the codec-defining keys (mime, dims, frame rate, bitrate, profile/level,
 * codec-private data, audio layout, rotation, colour). Without the fallback
 * such files died at clip-open with a generic copy failure.
 */
object MuxerTrackSupport {

    fun addTrackSafe(muxer: MediaMuxer, format: MediaFormat): Int {
        return try {
            muxer.addTrack(format)
        } catch (_: Exception) {
            muxer.addTrack(muxerSafeFormat(format))
        }
    }

    fun muxerSafeFormat(sourceFormat: MediaFormat): MediaFormat {
        val out = MediaFormat()
        fun has(key: String): Boolean = sourceFormat.containsKey(key)
        fun putString(key: String) {
            if (has(key)) runCatching { sourceFormat.getString(key) }
                .getOrNull()?.let { out.setString(key, it) }
        }
        fun putInt(key: String) {
            if (has(key)) runCatching { sourceFormat.getInteger(key) }
                .getOrNull()?.let { out.setInteger(key, it) }
        }
        fun putFloat(key: String) {
            if (has(key)) runCatching { sourceFormat.getFloat(key) }
                .getOrNull()?.let { out.setFloat(key, it) }
        }
        fun putBuffer(key: String) {
            if (has(key)) runCatching { sourceFormat.getByteBuffer(key) }
                .getOrNull()?.let { out.setByteBuffer(key, it) }
        }
        putString(MediaFormat.KEY_MIME)
        putInt(MediaFormat.KEY_WIDTH)
        putInt(MediaFormat.KEY_HEIGHT)
        putFloat(MediaFormat.KEY_FRAME_RATE)
        putInt(MediaFormat.KEY_BIT_RATE)
        putInt(MediaFormat.KEY_PROFILE)
        putInt(MediaFormat.KEY_LEVEL)
        putInt(MediaFormat.KEY_CHANNEL_COUNT)
        putInt(MediaFormat.KEY_SAMPLE_RATE)
        putInt(MediaFormat.KEY_ROTATION)
        putInt(MediaFormat.KEY_COLOR_STANDARD)
        putInt(MediaFormat.KEY_COLOR_TRANSFER)
        putInt(MediaFormat.KEY_COLOR_RANGE)
        putInt("aac-profile")
        putBuffer("csd-0")
        putBuffer("csd-1")
        putBuffer("csd-2")
        return out
    }
}
