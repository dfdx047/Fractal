/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.common.settings.AppSettingsStore
import dev.dfd.fractal.common.settings.GuiSettings
import dev.dfd.fractal.common.ui.components.LocalGuiSettings
import kotlinx.coroutines.flow.map

val LocalFractalTokens = staticCompositionLocalOf<FractalTokens> {
    error("FractalTheme is not set")
}

object FractalTheme {
    val tokens: FractalTokens
        @Composable @ReadOnlyComposable get() = LocalFractalTokens.current
    val colors: FractalColors
        @Composable @ReadOnlyComposable get() = LocalFractalTokens.current.colors
    val shapes: FractalShapes
        @Composable @ReadOnlyComposable get() = LocalFractalTokens.current.shapes
    val surface: SurfaceStyle
        @Composable @ReadOnlyComposable get() = LocalFractalTokens.current.surface
}

/**
 * The GUI settings as state, null until the DataStore has been read. Inside ActivityContent it
 * starts from the settings already loaded there, so a screen coming back doesn't show its default
 * look (the library's grid view) for a frame before the stored one.
 */
@Composable
fun rememberGuiSettings(): State<GuiSettings?> {
    val flow = remember { AppSettingsStore.dataStore.data.map { it.guiSettings } }
    return flow.collectAsState(initial = LocalGuiSettings.current)
}

@Composable
fun fractalTokens(
    themeId: FractalThemeId,
    glassBlurIntensity: Int = 60,
    glassTransparency: Int = 70,
    customAccentColor: Long? = null,
): FractalTokens {
    val base = if (themeId != FractalThemeId.MATERIAL_YOU) {
        staticTokensFor(themeId)
    } else {
        val dark = isSystemInDarkTheme()
        val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val context = LocalContext.current
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            if (dark) darkColorScheme() else lightColorScheme()
        }
        materialYouTokens(scheme, dark)
    }
    val glassAdjusted = when (themeId) {
        FractalThemeId.LIQUID_GLASS -> {
            val blurDp = (glassBlurIntensity.coerceIn(0, 100) / 100f * 42f).dp
            val opacityFactor = (100 - glassTransparency.coerceIn(0, 100)) / 100f
            val fillAlpha = (0.04f + opacityFactor * 0.34f).coerceIn(0.04f, 0.38f)
            val highAlpha = (fillAlpha + 0.06f).coerceIn(0.08f, 0.46f)
            val selAlpha = (fillAlpha + 0.12f).coerceIn(0.14f, 0.54f)
            val fill = base.surface.fill.copy(alpha = fillAlpha)
            base.copy(
                colors = base.colors.copy(
                    surface = fill,
                    surfaceHigh = base.colors.surfaceHigh.copy(alpha = highAlpha),
                    selected = base.colors.selected.copy(alpha = selAlpha),
                ),
                surface = base.surface.copy(
                    fill = fill,
                    backdropBlur = blurDp,
                ),
            )
        }

        FractalThemeId.BLUR -> {
            val blurDp = (glassBlurIntensity.coerceIn(0, 100) / 100f * 42f).dp
            val opacityFactor = (100 - glassTransparency.coerceIn(0, 100)) / 100f
            val fillAlpha = (0.12f + opacityFactor * 0.72f).coerceIn(0.12f, 0.84f)
            val highAlpha = (fillAlpha + 0.10f).coerceIn(0.20f, 0.90f)
            val fill = base.surface.fill.copy(alpha = fillAlpha)
            base.copy(
                colors = base.colors.copy(
                    surface = fill,
                    surfaceHigh = base.colors.surfaceHigh.copy(alpha = highAlpha),
                ),
                surface = base.surface.copy(
                    fill = fill,
                    backdropBlur = blurDp,
                ),
            )
        }

        else -> base
    }
    if (customAccentColor == null) return glassAdjusted
    val accent = Color(customAccentColor)
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF100F16) else Color.White
    val accentBrush = if (themeId == FractalThemeId.SYNTHWAVE) {
        val shifted = Color(
            red = (accent.red * 0.65f + 0.25f).coerceIn(0f, 1f),
            green = (accent.green * 0.65f + 0.15f).coerceIn(0f, 1f),
            blue = (accent.blue * 0.65f + 0.35f).coerceIn(0f, 1f),
            alpha = 1f,
        )
        Brush.linearGradient(listOf(accent, shifted))
    } else {
        null
    }
    return glassAdjusted.copy(
        colors = glassAdjusted.colors.copy(
            accent = accent,
            onAccent = onAccent,
            accentBrush = accentBrush,
            focusRing = if (themeId == FractalThemeId.MATERIAL_YOU) accent else glassAdjusted.colors.focusRing,
        )
    )
}

private fun FractalTokens.toMaterialColorScheme(): ColorScheme {
    val c = colors
    val base = if (isDark) darkColorScheme() else lightColorScheme()
    // glass themes use translucent surfaces for panels; Material components (dialogs, menus)
    // need opaque ones, so those get the theme background tinted instead
    val opaqueSurface = if (surface.kind == SurfaceKind.GLASS || surface.kind == SurfaceKind.DARK_GLASS)
        c.background else c.surface
    val opaqueSurfaceHigh = if (surface.kind == SurfaceKind.GLASS || surface.kind == SurfaceKind.DARK_GLASS)
        c.background else c.surfaceHigh
    return base.copy(
        primary = c.accent,
        onPrimary = c.onAccent,
        primaryContainer = c.selected,
        onPrimaryContainer = c.text,
        secondary = c.accent,
        onSecondary = c.onAccent,
        secondaryContainer = c.selected,
        onSecondaryContainer = c.text,
        tertiary = c.accent,
        onTertiary = c.onAccent,
        background = c.background,
        onBackground = c.text,
        surface = c.background,
        onSurface = c.text,
        surfaceVariant = opaqueSurfaceHigh,
        onSurfaceVariant = c.textSecondary,
        surfaceContainerLowest = c.background,
        surfaceContainerLow = opaqueSurface,
        surfaceContainer = opaqueSurface,
        surfaceContainerHigh = opaqueSurfaceHigh,
        surfaceContainerHighest = opaqueSurfaceHigh,
        surfaceBright = opaqueSurfaceHigh,
        surfaceDim = c.background,
        inverseSurface = c.text,
        inverseOnSurface = c.background,
        // outline draws the unchecked switch's thumb and border, outlined fields and buttons: the
        // themes' border colors are too faint on their dark surfaces for that, so secondary text
        outline = c.textSecondary.copy(alpha = c.textSecondary.alpha * 0.8f),
        outlineVariant = c.border,
    )
}

private fun FractalTokens.toMaterialShapes(): Shapes = when (shapes.card) {
    is CutCornerShape -> Shapes(
        extraSmall = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
        small = CutCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
        medium = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp),
        large = CutCornerShape(topStart = 16.dp, bottomEnd = 16.dp),
        extraLarge = CutCornerShape(topStart = 22.dp, bottomEnd = 22.dp),
    )

    else -> Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(22.dp),
        extraLarge = RoundedCornerShape(30.dp),
    )
}

@Composable
fun FractalTheme(
    themeId: FractalThemeId,
    glassBlurIntensity: Int = 60,
    glassTransparency: Int = 70,
    customAccentColor: Long? = null,
    content: @Composable () -> Unit,
) {
    val tokens = fractalTokens(themeId, glassBlurIntensity, glassTransparency, customAccentColor)
    val colorScheme = remember(tokens) { tokens.toMaterialColorScheme() }
    val shapes = remember(tokens) { tokens.toMaterialShapes() }
    val typography = remember { fractalTypography() }
    CompositionLocalProvider(LocalFractalTokens provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = typography,
            content = content,
        )
    }
}
