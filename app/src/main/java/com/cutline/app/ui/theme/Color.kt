package com.cutline.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Skyline theme (user-chosen design "07 Skyline — Sky Pro" from the
 * 15-theme gallery): light sky paper, deep sky-blue accent, sharp corners.
 * Every text pair was contrast-verified at 4.5:1+ before implementation
 * (ink/bg, ink2/surface, onAccent/accent, accentInk/accentSoft).
 *
 * The Cutline logo mark itself stays strictly black & white (standing rule):
 * [LogoBlack]/[LogoWhite] below — never tinted by the accent.
 */
object CutlineColors {
    // Skyline palette
    val SkyBg = Color(0xFFEEF5FA)
    val SkySurface = Color(0xFFFFFFFF)
    val SkyElevated = Color(0xFFDDEBF4)
    val SkyBorder = Color(0xFFC9DCEA)
    val SkyInk = Color(0xFF0A1C2A)
    val SkyInk2 = Color(0xFF4E6B7E)
    val SkyAccent = Color(0xFF0369A1)
    val SkyOnAccent = Color(0xFFFFFFFF)
    val SkyAccentSoft = Color(0xFFDDF0FA)
    val SkyAccentInk = Color(0xFF075E8F)

    // Logo mark — pure black & white, theme-independent (CutlineLogo.kt).
    val LogoBlack = Color(0xFF0A0A0A)
    val LogoWhite = Color(0xFFFFFFFF)

    // Legacy aliases kept for existing logo/splash call sites.
    val DarkCanvas = LogoBlack
    val DarkBorder = Color(0xFF262626)

    // Status micro-accents ONLY (semantics unchanged by the theme).
    val StatusRed = Color(0xFFEF4444)
    val StatusGreen = Color(0xFF10B981)
    val StatusAmber = Color(0xFFF59E0B)
}
