package com.cutline.app.ui.tools

/** The 10 Cutline tools + planned phase (matches the Master Plan roadmap). */
enum class CutlineTool(val title: String, val subtitle: String, val phase: Int) {
    SPLITTER("Splitter", "Cut video into pieces", 1),
    TRIMMER("Trimmer", "Keep only the part you need", 2),
    MERGER("Merger", "Join videos into one", 6),
    COMPRESSOR("Compressor", "Make the file smaller — WhatsApp 16 MB", 9),
    CROP("Crop & Resize", "Trim the edges, change the frame", 4),
    ROTATE("Rotate & Flip", "Rotate or flip the video", 3),
    AUDIO("Audio Extractor", "Pull out just the audio", 5),
    SPEED("Speed Changer", "Speed up or slow down", 7),
    GIF("Video to GIF", "Make a small fun loop", 10),
    IMAGES("Video to Images", "Pull photos out of a video", 8)
}
