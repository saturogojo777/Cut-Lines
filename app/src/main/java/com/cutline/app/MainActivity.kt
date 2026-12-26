package com.cutline.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.cutline.app.ui.screens.HomeScreen
import com.cutline.app.ui.screens.ChooseVideoScreen
import com.cutline.app.ui.screens.StepHeader
import com.cutline.app.ui.screens.ProjectsScreen
import com.cutline.app.ui.screens.SettingsScreen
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
        data object Projects : Route
        data object Settings : Route
        data class Choose(
            val tool: CutlineTool,
            val uri: String,
            val name: String,
            val compressorPreset: String? = null
        ) : Route
        data class Splitter(val uri: String, val displayName: String) : Route
        data class Trimmer(val uri: String, val displayName: String) : Route
        data class RotateFlip(val uri: String, val displayName: String) : Route
        data class CropResize(val uri: String, val displayName: String) : Route
        data class AudioExtractor(val uri: String, val displayName: String) : Route
        data class Merger(val uri: String, val displayName: String) : Route
        data class Speed(val uri: String, val displayName: String) : Route
        data class Images(val uri: String, val displayName: String) : Route
        data class Compressor(
            val uri: String,
            val displayName: String,
            val quickPreset: String? = null
        ) : Route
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
                            route = Route.Choose(CutlineTool.SPLITTER, uri.toString(), name)
                        },
                        onTrimmerPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.TRIMMER, uri.toString(), name)
                        },
                        onRotatePicked = { uri, name ->
                            route = Route.Choose(CutlineTool.ROTATE, uri.toString(), name)
                        },
                        onCropPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.CROP, uri.toString(), name)
                        },
                        onAudioPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.AUDIO, uri.toString(), name)
                        },
                        onMergerPicked = { uri, name ->
                            route = Route.Merger(uri.toString(), name)
                        },
                        onSpeedPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.SPEED, uri.toString(), name)
                        },
                        onImagesPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.IMAGES, uri.toString(), name)
                        },
                        onCompressorPicked = { uri, name, preset ->
                            route = Route.Choose(
                                CutlineTool.COMPRESSOR, uri.toString(), name,
                                compressorPreset = preset
                            )
                        },
                        onGifPicked = { uri, name ->
                            route = Route.Choose(CutlineTool.GIF, uri.toString(), name)
                        },
                        onToolClick = { route = Route.Tool(it) },
                        onProjects = { route = Route.Projects },
                        onSettings = { route = Route.Settings }
                    )

                    is Route.Projects -> {
                        BackHandler { route = Route.Home }
                        ProjectsScreen(onBack = { route = Route.Home })
                    }

                    is Route.Settings -> {
                        BackHandler { route = Route.Home }
                        SettingsScreen(onBack = { route = Route.Home })
                    }

                    is Route.Choose -> {
                        BackHandler { route = Route.Home }
                        ChooseVideoScreen(
                            tool = current.tool,
                            uri = Uri.parse(current.uri),
                            displayName = current.name,
                            onBack = { route = Route.Home },
                            onVideoChanged = { pickedUri, pickedName ->
                                route = Route.Choose(current.tool, pickedUri.toString(), pickedName)
                            },
                            onContinue = {
                                route = when (current.tool) {
                                    CutlineTool.SPLITTER -> Route.Splitter(current.uri, current.name)
                                    CutlineTool.TRIMMER -> Route.Trimmer(current.uri, current.name)
                                    CutlineTool.ROTATE -> Route.RotateFlip(current.uri, current.name)
                                    CutlineTool.CROP -> Route.CropResize(current.uri, current.name)
                                    CutlineTool.AUDIO -> Route.AudioExtractor(current.uri, current.name)
                                    CutlineTool.MERGER -> Route.Merger(current.uri, current.name)
                                    CutlineTool.SPEED -> Route.Speed(current.uri, current.name)
                                    CutlineTool.IMAGES -> Route.Images(current.uri, current.name)
                                    CutlineTool.COMPRESSOR -> Route.Compressor(current.uri, current.name, current.compressorPreset)
                                    CutlineTool.GIF -> Route.Gif(current.uri, current.name)
                                }
                            }
                        )
                    }

                    is Route.Splitter -> {
                        BackHandler { route = Route.Choose(CutlineTool.SPLITTER, current.uri, current.displayName) }
                        SettingsStepShell {
                            SplitterScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.SPLITTER, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Trimmer -> {
                        BackHandler { route = Route.Choose(CutlineTool.TRIMMER, current.uri, current.displayName) }
                        SettingsStepShell {
                            TrimmerScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.TRIMMER, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.RotateFlip -> {
                        BackHandler { route = Route.Choose(CutlineTool.ROTATE, current.uri, current.displayName) }
                        SettingsStepShell {
                            RotateFlipScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.ROTATE, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.CropResize -> {
                        BackHandler { route = Route.Choose(CutlineTool.CROP, current.uri, current.displayName) }
                        SettingsStepShell {
                            CropResizeScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.CROP, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.AudioExtractor -> {
                        BackHandler { route = Route.Choose(CutlineTool.AUDIO, current.uri, current.displayName) }
                        SettingsStepShell {
                            AudioExtractorScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.AUDIO, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Merger -> {
                        BackHandler { route = Route.Choose(CutlineTool.MERGER, current.uri, current.displayName) }
                        SettingsStepShell {
                            MergerScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.MERGER, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Speed -> {
                        BackHandler { route = Route.Choose(CutlineTool.SPEED, current.uri, current.displayName) }
                        SettingsStepShell {
                            SpeedScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.SPEED, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Images -> {
                        BackHandler { route = Route.Choose(CutlineTool.IMAGES, current.uri, current.displayName) }
                        SettingsStepShell {
                            VideoToImagesScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.IMAGES, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Compressor -> {
                        BackHandler { route = Route.Choose(CutlineTool.COMPRESSOR, current.uri, current.displayName) }
                        SettingsStepShell {
                            CompressorScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                            quickPreset = current.quickPreset,
                                onBack = { route = Route.Choose(CutlineTool.COMPRESSOR, current.uri, current.displayName) }
                            )
                        }
                    }

                    is Route.Gif -> {
                        BackHandler { route = Route.Choose(CutlineTool.GIF, current.uri, current.displayName) }
                        SettingsStepShell {
                            VideoToGifScreen(
                            uri = Uri.parse(current.uri),
                            displayName = current.displayName,
                                onBack = { route = Route.Choose(CutlineTool.GIF, current.uri, current.displayName) }
                            )
                        }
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

/**
 * Step 2 shell (Skyline flow): the Choose / Settings / Export stepper
 * sits above every tool's settings screen; Back returns to Step 1.
 */
@Composable
private fun SettingsStepShell(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        StepHeader(
            current = 2,
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        )
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
        }
    }
}
