package com.cutline.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Composable

/** Locked motion: 60fps transform/opacity only, cubic-bezier(0.22, 1, 0.36, 1). */
object CutlineMotion {
    val Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    const val ScreenTransitionMs = 420
    const val SplashCutMs = 700
}

private val DarkScheme = darkColorScheme(
    primary = CutlineColors.OnDark,
    onPrimary = CutlineColors.DarkCanvas,
    background = CutlineColors.DarkCanvas,
    onBackground = CutlineColors.OnDark,
    surface = CutlineColors.DarkSurface,
    onSurface = CutlineColors.OnDark,
    surfaceContainer = CutlineColors.DarkElevated,
    outline = CutlineColors.DarkBorder,
    outlineVariant = CutlineColors.DarkBorder,
    error = CutlineColors.StatusRed
)

private val LightScheme = lightColorScheme(
    primary = CutlineColors.OnLight,
    onPrimary = CutlineColors.LightCanvas,
    background = CutlineColors.LightCanvas,
    onBackground = CutlineColors.OnLight,
    surface = CutlineColors.LightSurface,
    onSurface = CutlineColors.OnLight,
    surfaceContainer = CutlineColors.LightElevated,
    outline = CutlineColors.LightBorder,
    outlineVariant = CutlineColors.LightBorder,
    error = CutlineColors.StatusRed
)

@Composable
fun CutlineTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        typography = Typography(),
        content = content
    )
}
