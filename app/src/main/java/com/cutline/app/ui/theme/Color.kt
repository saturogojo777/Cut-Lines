package com.cutline.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Premium Ice theme (user-chosen direction, variation 2 — "simple dark and
 * premium feel"): deep blue-black canvas, softly elevated blue-grey
 * surfaces, and one ice-blue accent used sparingly for active states,
 * selection and the primary CTA.
 *
 * Every text pair is contrast-checked at 4.5:1+ (ink/bg, ink2/surface,
 * onAccent/accent, onAccentContainer/accentContainer). Surfaces step
 * lighter as elevation rises; the background is never pure black.
 *
 * The Cutline logo mark itself stays strictly black & white (standing
 * rule): [LogoBlack]/[LogoWhite] below — never tinted by the accent.
 * On dark surfaces the logo renders inverted (see CutlineLogo).
 */
object CutlineColors {
    // Premium Ice palette
    val IceBg = Color(0xFF0A0E13)
    val IceSurface = Color(0xFF111820)
    val IceRaised = Color(0xFF141B24)
    val IceElevated = Color(0xFF1A232F)
    val IceHighest = Color(0xFF243140)
    val IceBorder = Color(0xFF223041)
    val IceOutline = Color(0xFF2A3A4E)
    val IceInk = Color(0xFFF2F7FA)
    val IceInk2 = Color(0xFF9FB3C8)
    val IceAccent = Color(0xFF38BDF8)
    val IceAccentSoft = Color(0xFF7AC7F4)
    val IceOnAccent = Color(0xFF062231)
    val IceAccentContainer = Color(0xFF12344D)
    val IceOnAccentContainer = Color(0xFFBFE9FF)

    // Logo mark — pure black & white, theme-independent (CutlineLogo.kt).
    val LogoBlack = Color(0xFF0A0A0A)
    val LogoWhite = Color(0xFFFFFFFF)

    // Legacy aliases kept for existing logo/splash call sites.
    val DarkCanvas = LogoBlack
    val DarkBorder = Color(0xFF2A3441)

    // Status micro-accents ONLY (semantics unchanged by the theme).
    val StatusRed = Color(0xFFF87171)
    val StatusGreen = Color(0xFF34D399)
    val StatusAmber = Color(0xFFFBBF24)
}
