package com.cutline.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cutline.app.ui.screens.HomeScreen
import com.cutline.app.ui.screens.PlaceholderScreen
import com.cutline.app.ui.screens.ToolPlaceholderScreen
import com.cutline.app.ui.audio.AudioExtractorScreen
import com.cutline.app.ui.merger.MergerScreen
import com.cutline.app.ui.speed.SpeedScreen
import com.cutline.app.ui.frames.VideoToImagesScreen
import com.cutline.app.ui.compressor.CompressorScreen
import com.cutline.app.ui.gif.VideoToGifScreen
import com.cutline.app.ui.crop.CropResizeScreen
import com.cutline.app.ui.rotate.RotateFlipScreen
import com.cutline.app.ui.splitter.SplitterScreen
import com.cutline.app.ui.theme.CutlineTheme
import com.cutline.app.ui.trimmer.TrimmerScreen
import com.cutline.app.ui.tools.CutlineTool

/**
 * Navigation shell: Home Tool Hub → tool screens / honest placeholders.
 */
class MainActivity : ComponentActivity() {

    private sealed interface Route {
        data object Home : Route
        data class Splitter(val uri: String, val displayName: String) : Route
        data class Trimmer(val uri: String, val displayName: String) : Route
        data class RotateFlip(val uri: String, val displayName: String) : Route
        data class CropResize(val uri: String, val displayName: String) : Route
        data class AudioExtractor(val uri: String, val displayName: String) : Route
        data class Merger(val uri: String, val displayName: String) : Route
        data class Speed(val uri: String, val displayName: String) : Route
        data class Images(val uri: String, val displayName: String) : Route
        data class Compressor(val uri: String, val displayName: String) : Route
        data class Gif(val uri: String, val displayName: String) : Route
        data class Tool(val tool: CutlineTool) : Route
        data class Page(val title: String, val headline: String, val body: String) : Route
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Android 12+ splash (logo on black, default exit fade). No keep-on-screen
        // condition: Home content is ready immediately, so launch shows no delay.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            CutlineTheme {
                var route by remember { mutableStateOf<Route>(Route.Home) }

                when (val current = route) {
                    is Route.Home -> HomeScreen(
                        onVideoPicked = { uri, name ->
                            route = Route.Splitter(uri.toString(), name)
                        },
                        onTrimmerPicked = { uri, name ->
                            route = Route.Trimmer(uri.toString(), name)
                        },
                        onRotatePicked = { uri, name ->
                            route = Route.RotateFlip(uri.toString(), name)
                        },
                        onCropPicked = { uri, name ->
                            route = Route.CropResize(uri.toString(), name)
                        },
                        onAudioPicked = { uri, name ->
                            route = Route.AudioExtractor(uri.toString(), name)
                        },
                        onMergerPicked = { uri, name ->
                            route = Route.Merger(uri.toString(), name)
                        },
                        onSpeedPicked = { uri, name ->
                            route = Route.Speed(uri.toString(), name)
                        },
                        onImagesPicked = { uri, name ->
                            route = Route.Images(uri.toString(), name)
                        },
                        onCompressorPicked = { uri, name ->
                            route = Route.Compressor(uri.toString(), name)
                        },
                        onGifPicked = { uri, name ->
                            route = Route.Gif(uri.toString(), name)
                        },
                        onToolClick = { route = Route.Tool(it) },
                        onProjects = {
                            route = Route.Page(
                                title = "Projects",
                                headline = "Projects",
                                body = "Export history arrives in a later phase — see the Master Plan roadmap."
                            )
                        },
                        onSettings = {
                            route = Route.Page(
                                title = "Settings",
                                headline = "Settings",
                                body = "Settings arrive in a later phase. Theme already follows your system (dark / light)."
                            )
                        }
                    )

                    is Route.Splitter -> {
                        BackHandler { route = Route.Home }
                        SplitterScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Trimmer -> {
                        BackHandler { route = Route.Home }
                        TrimmerScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.RotateFlip -> {
                        BackHandler { route = Route.Home }
                        RotateFlipScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.CropResize -> {
                        BackHandler { route = Route.Home }
                        CropResizeScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.AudioExtractor -> {
                        BackHandler { route = Route.Home }
                        AudioExtractorScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Merger -> {
                        BackHandler { route = Route.Home }
                        MergerScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Speed -> {
                        BackHandler { route = Route.Home }
                        SpeedScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Images -> {
                        BackHandler { route = Route.Home }
                        VideoToImagesScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Compressor -> {
                        BackHandler { route = Route.Home }
                        CompressorScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Gif -> {
                        BackHandler { route = Route.Home }
                        VideoToGifScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            onBack = { route = Route.Home }
                        )
                    }

                    is Route.Tool -> {
                        BackHandler { route = Route.Home }
                        if (current.tool == CutlineTool.SPLITTER ||
                            current.tool == CutlineTool.TRIMMER ||
                            current.tool == CutlineTool.ROTATE ||
                            current.tool == CutlineTool.CROP ||
                            current.tool == CutlineTool.AUDIO ||
                            current.tool == CutlineTool.MERGER ||
                            current.tool == CutlineTool.SPEED ||
                            current.tool == CutlineTool.IMAGES ||
                            current.tool == CutlineTool.COMPRESSOR ||
                            current.tool == CutlineTool.GIF
                        ) {
                            // Reached only via placeholder paths; picking happens on Home.
                            PlaceholderScreen(
                                title = current.tool.title,
                                headline = "Pick a video first",
                                body = "Go back Home and tap ${current.tool.title} (or Choose Video) " +
                                    "to open the Photo Picker.",
                                onBack = { route = Route.Home }
                            )
                        } else {
                            ToolPlaceholderScreen(tool = current.tool, onBack = { route = Route.Home })
                        }
                    }

                    is Route.Page -> {
                        BackHandler { route = Route.Home }
                        PlaceholderScreen(
                            title = current.title,
                            headline = current.headline,
                            body = current.body,
                            onBack = { route = Route.Home }
                        )
                    }
                }
            }
        }
    }
}
