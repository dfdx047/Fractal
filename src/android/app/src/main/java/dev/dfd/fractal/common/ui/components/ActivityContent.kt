package dev.dfd.fractal.common.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import dev.dfd.fractal.common.settings.GuiSettings
import dev.dfd.fractal.common.ui.theme.BackdropHost
import dev.dfd.fractal.common.ui.theme.BackgroundKind
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.WallpaperId
import dev.dfd.fractal.common.ui.theme.rememberGuiSettings
import dev.dfd.fractal.common.ui.wallpaper.Wallpaper

/** Art of the game in focus, shown as the background by themes that use [BackgroundKind.GAME_ART]. */
@Stable
class FocusedGameArt {
    var image by mutableStateOf<ImageBitmap?>(null)
}

val LocalFocusedGameArt = staticCompositionLocalOf { FocusedGameArt() }

/** GUI settings as loaded by [ActivityContent]; never null inside it. */
val LocalGuiSettings = staticCompositionLocalOf<GuiSettings?> { null }

@Composable
fun ActivityContent(
    showBackground: Boolean = true,
    content: @Composable () -> Unit,
) {
    val settings by rememberGuiSettings()
    val gui = settings ?: run {
        // DataStore not read yet: keep the screen blank instead of flashing the default theme
        Box(Modifier.fillMaxSize().background(Color(0xFF100F16)))
        return
    }
    ThemedContent(gui, showBackground, content)
}

/** Applies [gui]'s theme and background to [content]. */
@Composable
fun ThemedContent(
    gui: GuiSettings,
    showBackground: Boolean = true,
    content: @Composable () -> Unit,
) {
    val focusedArt = remember { FocusedGameArt() }
    FractalTheme(
        themeId = gui.theme,
        glassBlurIntensity = gui.glassBlurIntensity,
        glassTransparency = gui.glassTransparency,
        customAccentColor = gui.customAccentColor,
    ) {
        val tokens = FractalTheme.tokens
        SyncSystemBars(darkBackdrop = tokens.isDark)
        CompositionLocalProvider(LocalFocusedGameArt provides focusedArt, LocalGuiSettings provides gui) {
            if (!showBackground) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    content()
                }
                return@CompositionLocalProvider
            }
            BackdropHost(
                background = {
                    when (tokens.background) {
                        BackgroundKind.GAME_ART -> GameArtBackground(
                            art = focusedArt.image,
                            base = tokens.colors.background,
                            blurRadiusDp = 8f + (gui.glassBlurIntensity.coerceIn(0, 100) / 100f) * 52f,
                        )
                        BackgroundKind.WALLPAPER -> {
                            val wallpaper = gui.wallpaper ?: tokens.defaultWallpaper
                            Wallpaper(
                                id = wallpaper,
                                customImagePath = gui.customWallpaperPath,
                                economy = gui.animationEconomy,
                                fallback = tokens.colors.background,
                            )
                            // the wallpapers are dark: a light theme (Material You in light mode) puts its
                            // dark titles and hints straight on them, so wash them out to keep those readable
                            if (!tokens.isDark && wallpaper != WallpaperId.NONE)
                                Box(Modifier.fillMaxSize().background(tokens.colors.background.copy(alpha = 0.72f)))
                        }
                    }
                    tokens.colors.backgroundBrush?.let {
                        if (gui.wallpaper == null && tokens.background == BackgroundKind.WALLPAPER)
                            Box(Modifier.fillMaxSize().background(it, alpha = 0.55f))
                    }
                },
            ) {
                content()
            }
        }
    }
}

/** Syncs status/navigation bar icon contrast with the active Fractal backdrop (not just the OS dark-mode flag). */
@Composable
fun SyncSystemBars(darkBackdrop: Boolean, darkNavBar: Boolean = darkBackdrop) {
    val view = LocalView.current
    SideEffect {
        val window = view.context.findActivity()?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !darkBackdrop
        controller.isAppearanceLightNavigationBars = !darkNavBar
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun GameArtBackground(art: ImageBitmap?, base: Color, blurRadiusDp: Float = 48f) {
    Box(Modifier.fillMaxSize().background(base)) {
        Crossfade(targetState = art, animationSpec = tween(450), label = "game art") { image ->
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(blurRadiusDp.dp),
                )
            }
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.88f),
                    0.45f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Black.copy(alpha = 0.25f),
                )
            )
        )
    }
}
