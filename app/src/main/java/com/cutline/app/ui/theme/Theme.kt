package com.cutline.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Locked motion: 60fps transform/opacity only, cubic-bezier(0.22, 1, 0.36, 1). */
object CutlineMotion {
    val Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val ScreenTransitionMs = 420
}

/** Skyline shape language: sharp 10dp cards, 8dp buttons, mono micro-labels. */
private val SkyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(8.dp)
)

private val SkyTypography = Typography(
    // Micro-labels (eyebrows, step counts, meta chips) speak in mono.
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    )
)

private val SkyScheme = lightColorScheme(
    primary = CutlineColors.SkyAccent,
    onPrimary = CutlineColors.SkyOnAccent,
    primaryContainer = CutlineColors.SkyAccentSoft,
    onPrimaryContainer = CutlineColors.SkyAccentInk,
    secondary = CutlineColors.SkyAccentInk,
    onSecondary = CutlineColors.SkyOnAccent,
    secondaryContainer = CutlineColors.SkyAccentSoft,
    onSecondaryContainer = CutlineColors.SkyAccentInk,
    tertiary = CutlineColors.SkyAccent,
    onTertiary = CutlineColors.SkyOnAccent,
    tertiaryContainer = CutlineColors.SkyAccentSoft,
    onTertiaryContainer = CutlineColors.SkyAccentInk,
    background = CutlineColors.SkyBg,
    onBackground = CutlineColors.SkyInk,
    surface = CutlineColors.SkySurface,
    onSurface = CutlineColors.SkyInk,
    surfaceVariant = CutlineColors.SkyElevated,
    onSurfaceVariant = CutlineColors.SkyInk2,
    surfaceContainerLowest = CutlineColors.SkySurface,
    surfaceContainerLow = CutlineColors.SkyBg,
    surfaceContainer = CutlineColors.SkySurface,
    surfaceContainerHigh = CutlineColors.SkyElevated,
    surfaceContainerHighest = CutlineColors.SkyElevated,
    outline = CutlineColors.SkyBorder,
    outlineVariant = CutlineColors.SkyBorder,
    error = CutlineColors.StatusRed,
    onError = Color.White,
    errorContainer = Color(0xFFFDECEC),
    onErrorContainer = Color(0xFF9B1C1C),
    scrim = CutlineColors.SkyInk
)

/**
 * Skyline is a light theme: it renders identically in system light or dark
 * mode so the chosen design is what the user always sees. The
 * [darkTheme] parameter stays for API compatibility with existing call sites.
 */
@Composable
fun CutlineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val ignoredSystemDark = darkTheme
    MaterialTheme(
        colorScheme = SkyScheme,
        typography = SkyTypography,
        shapes = SkyShapes,
        content = content
    )
}
