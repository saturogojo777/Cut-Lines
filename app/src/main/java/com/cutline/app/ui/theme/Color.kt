package com.cutline.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Design Lock — Cutline Black & White (see AGENTS.md).
 * Status micro-accents ONLY: red / green / amber. Never add other accents.
 */
object CutlineColors {
    // Dark
    val DarkCanvas = Color(0xFF0A0A0A)
    val DarkSurface = Color(0xFF141414)
    val DarkElevated = Color(0xFF1C1C1C)
    val DarkBorder = Color(0xFF262626)
    val OnDark = Color(0xFFFFFFFF)
    val MutedOnDark = Color(0xFF9A9A9A)

    // Light
    val LightCanvas = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFF5F5F5)
    val LightElevated = Color(0xFFEBEBEB)
    val LightBorder = Color(0xFFE5E5E5)
    val OnLight = Color(0xFF0A0A0A)
    val MutedOnLight = Color(0xFF6B6B6B)

    // Status micro-accents ONLY
    val StatusRed = Color(0xFFEF4444)
    val StatusGreen = Color(0xFF10B981)
    val StatusAmber = Color(0xFFF59E0B)
}
