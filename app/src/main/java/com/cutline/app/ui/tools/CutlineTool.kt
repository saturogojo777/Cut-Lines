package com.cutline.app.ui.tools

/** The 10 Cutline tools + planned phase (matches the Master Plan roadmap). */
enum class CutlineTool(val title: String, val subtitle: String, val phase: Int) {
    SPLITTER("Splitter", "Marks · By Size · most used", 1),
    TRIMMER("Trimmer", "Start-end cuts", 2),
    MERGER("Merger", "Join clips", 6),
    COMPRESSOR("Compressor", "Shrink file size", 9),
    CROP("Crop & Resize", "Frame & scale", 4),
    ROTATE("Rotate & Flip", "Turn · mirror", 3),
    AUDIO("Audio Extractor", "Audio only", 5),
    SPEED("Speed Changer", "0.25× — 4×", 7),
    GIF("Video to GIF", "Short loops", 10),
    IMAGES("Video to Images", "Frame grabs", 8)
}
