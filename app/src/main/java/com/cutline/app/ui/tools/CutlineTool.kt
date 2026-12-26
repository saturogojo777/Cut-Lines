package com.cutline.app.ui.tools

/** The 10 Cutline tools + planned phase (matches the Master Plan roadmap). */
enum class CutlineTool(val title: String, val subtitle: String, val phase: Int) {
    SPLITTER("Splitter", "Video tukron mein kaato", 1),
    TRIMMER("Trimmer", "Sirf chahiye wala hissa", 2),
    MERGER("Merger", "Videos jod kar ek banao", 6),
    COMPRESSOR("Compressor", "Size chhota karo — WhatsApp 16 MB", 9),
    CROP("Crop & Resize", "Kinare kaato, frame badlo", 4),
    ROTATE("Rotate & Flip", "Video ghoomao / ulta karo", 3),
    AUDIO("Audio Extractor", "Sirf awaaz nikalo", 5),
    SPEED("Speed Changer", "Video tez ya slow karo", 7),
    GIF("Video to GIF", "Chhoti mazedar loop banao", 10),
    IMAGES("Video to Images", "Video se photo nikalo", 8)
}
