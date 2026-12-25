package com.cutline.app.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

/**
 * The one preview PlayerView configuration used by every tool screen.
 *
 * Fixes baked in (PR1 on-device findings):
 * - Caller passes the sizing modifier (aspect box / clip / background);
 *   inside a Box the default is [Modifier.fillMaxSize] so the player fills
 *   the reserved aspect box instead of hugging the top-left corner.
 * - `setEnableComposeSurfaceSyncWorkaround(true)` — the official fix for
 *   the Compose `AndroidView` + `SurfaceView` sync issue
 *   (androidx/media#1237): without it the surface detaches on
 *   recomposition/scroll and the preview goes blank grey (Compressor bug).
 * - Black shutter + no artwork, so no grey/white flash is ever shown while
 *   the surface (re)attaches.
 */
// @OptIn satisfies the Kotlin compiler; lint's UnsafeOptInUsageError detector
// false-flags the @OptIn line itself, hence the targeted suppression.
@SuppressLint("UnsafeOptInUsageError")
@OptIn(UnstableApi::class)
@Composable
fun PlayerAndroidView(
    player: Player,
    modifier: Modifier = Modifier.fillMaxSize(),
    showBuffering: Boolean = true
) {
    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                this.player = player
                useController = false
                useArtwork = false
                setShutterBackgroundColor(Color.BLACK)
                setEnableComposeSurfaceSyncWorkaround(true)
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                if (showBuffering) {
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                }
            }
        },
        modifier = modifier,
        update = { it.player = player }
    )
}
