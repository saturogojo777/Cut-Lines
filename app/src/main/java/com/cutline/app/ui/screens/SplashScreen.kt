package com.cutline.app.ui.screens

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutline.app.ui.logo.CutlineLogo
import com.cutline.app.ui.theme.CutlineMotion
import kotlinx.coroutines.delay

/**
 * Startup splash: logo cut-line sweep + spark + wordmark fade.
 * Respects the system animator scale (reduced motion → instant).
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val context = LocalContext.current
    val reducedMotion = remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: SecurityException) {
            false
        }
    }

    val progress = remember { Animatable(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) {
            onFinished()
            return@LaunchedEffect
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(CutlineMotion.SplashCutMs, easing = CutlineMotion.Easing)
        )
        delay(600)
        onFinished()
    }

    val cut = progress.value
    val sparkAlpha = ((cut - 0.7f) / 0.3f).coerceIn(0f, 1f)
    val wordAlpha = ((cut - 0.35f) / 0.4f).coerceIn(0f, 1f)
    val scale = 0.94f + 0.06f * cut

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CutlineLogo(
                modifier = Modifier
                    .size(148.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    },
                cutProgress = cut,
                sparkAlpha = sparkAlpha
            )
            Spacer(Modifier.height(20.dp))
            Text(
                text = "Cutline",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.graphicsLayer { alpha = wordAlpha }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "All-in-one video tools · Edit with speed",
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                fontSize = 13.sp,
                modifier = Modifier.graphicsLayer { alpha = wordAlpha }
            )
        }
    }
}
