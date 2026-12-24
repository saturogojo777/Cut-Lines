package com.cutline.app.ui.tools

/** The 10 Cutline tools + planned phase (matches the Master Plan roadmap). */
enum class CutlineTool(val title: String, val subtitle: String, val phase: Int) {
    SPLITTER("Splitter", "Cut into multiple parts", 1),
    TRIMMER("Trimmer", "Cut duration & trim", 2),
    MERGER("Merger", "Combine clips together", 6),
    COMPRESSOR("Compressor", "Reduce file size", 9),
    CROP("Crop & Resize", "Aspect ratios & scale", 4),
    ROTATE("Rotate & Flip", "Rotate & mirror", 3),
    AUDIO("Audio Extractor", "Extract soundtrack", 5),
    SPEED("Speed Changer", "Slow down & speed up", 7),
    GIF("Video to GIF", "Animate short clips", 10),
    IMAGES("Video to Images", "Export photo frames", 8)
}
