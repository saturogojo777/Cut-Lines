package com.cutline.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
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

/** Premium Ice shape language: soft 16dp cards, calmer 10–14dp controls. */
private val IceShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

private val IceTypography = Typography(
    // Micro-labels (eyebrows, step counts, meta chips) speak in mono.
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp
    )
)

private val IceScheme = darkColorScheme(
    primary = CutlineColors.IceAccentSoft,
    onPrimary = CutlineColors.IceOnAccent,
    primaryContainer = CutlineColors.IceAccentContainer,
    onPrimaryContainer = CutlineColors.IceOnAccentContainer,
    secondary = CutlineColors.IceAccent,
    onSecondary = CutlineColors.IceOnAccent,
    secondaryContainer = CutlineColors.IceAccentContainer,
    onSecondaryContainer = CutlineColors.IceOnAccentContainer,
    tertiary = CutlineColors.IceAccentSoft,
    onTertiary = CutlineColors.IceOnAccent,
    tertiaryContainer = CutlineColors.IceAccentContainer,
    onTertiaryContainer = CutlineColors.IceOnAccentContainer,
    background = CutlineColors.IceBg,
    onBackground = CutlineColors.IceInk,
    surface = CutlineColors.IceSurface,
    onSurface = CutlineColors.IceInk,
    surfaceVariant = CutlineColors.IceElevated,
    onSurfaceVariant = CutlineColors.IceInk2,
    surfaceContainerLowest = CutlineColors.IceBg,
    surfaceContainerLow = CutlineColors.IceSurface,
    surfaceContainer = CutlineColors.IceRaised,
    surfaceContainerHigh = CutlineColors.IceElevated,
    surfaceContainerHighest = CutlineColors.IceHighest,
    outline = CutlineColors.IceOutline,
    outlineVariant = CutlineColors.IceBorder,
    error = CutlineColors.StatusRed,
    onError = Color(0xFF2B0B0B),
    errorContainer = Color(0xFF3B1518),
    onErrorContainer = Color(0xFFFFD9DC),
    scrim = Color.Black,
    inverseSurface = CutlineColors.IceInk,
    inverseOnSurface = CutlineColors.IceBg,
    inversePrimary = Color(0xFF0369A1)
)

/**
 * Premium Ice is a dark-first theme: it renders identically in system
 * light or dark mode so the chosen design is what the user always sees.
 * The [darkTheme] parameter stays for API compatibility with existing
 * call sites.
 */
@Composable
fun CutlineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    @Suppress("UNUSED_VARIABLE") val ignoredSystemDark = darkTheme
    MaterialTheme(
        colorScheme = IceScheme,
        typography = IceTypography,
        shapes = IceShapes,
        content = content
    )
}
