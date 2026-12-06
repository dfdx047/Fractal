/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.settings.appearance

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider as MaterialSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.common.settings.GuiSettings
import dev.dfd.fractal.common.settings.usesFrostedGlass
import dev.dfd.fractal.common.ui.components.FractalAlertDialog
import dev.dfd.fractal.common.ui.components.Slider
import dev.dfd.fractal.common.ui.fractal.FractalButton
import dev.dfd.fractal.common.ui.fractal.FractalScreen
import dev.dfd.fractal.common.ui.fractal.SectionTitle
import dev.dfd.fractal.common.ui.icons.FractalIcons
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.FractalThemeId
import dev.dfd.fractal.common.ui.theme.WallpaperId
import dev.dfd.fractal.common.ui.theme.rememberGuiSettings
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

private val AccentPresetColors = listOf(
    0xFFFF2D95L, // Fractal Magenta
    0xFF8A5CF6L, // Violet
    0xFF3B82F6L, // Electric Blue
    0xFF00C8FFL, // Cyan
    0xFF10B981L, // Emerald
    0xFF84CC16L, // Lime
    0xFFF59E0BL, // Amber Gold
    0xFFF97316L, // Orange
    0xFFEF4444L, // Ruby Red
    0xFFEC4899L, // Rose
    0xFF14B8A6L, // Teal
    0xFFE2E8F0L, // Ice White
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccentColorPicker(
    current: Long?,
    onSelect: (Long?) -> Unit,
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    val colors = FractalTheme.colors
    val isCustom = current != null && current !in AccentPresetColors

    SectionTitle(tr("Accent color"))
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            FractalButton(
                text = tr("Theme default"),
                onClick = { onSelect(null) },
                icon = if (current == null) FractalIcons.Check else null,
                primary = current == null,
            )
            AccentPresetColors.forEach { argb ->
                val color = Color(argb)
                val selected = current == argb
                val checkTint = if (color.luminance() > 0.55f) Color(0xFF100F16) else Color.White
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 3.dp else 1.dp,
                            color = if (selected) colors.text else colors.border,
                            shape = CircleShape,
                        )
                        .clickable(role = Role.RadioButton) { onSelect(argb) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(FractalIcons.Check, contentDescription = null, tint = checkTint, modifier = Modifier.size(20.dp))
                    }
                }
            }
            FractalButton(
                text = tr("Custom color"),
                onClick = { showCustomDialog = true },
                icon = FractalIcons.Palette,
                primary = isCustom,
            )
        }
    }

    if (showCustomDialog) {
        val initial = current ?: 0xFFFF2D95L
        var r by remember { mutableIntStateOf(((initial shr 16) and 0xFF).toInt()) }
        var g by remember { mutableIntStateOf(((initial shr 8) and 0xFF).toInt()) }
        var b by remember { mutableIntStateOf((initial and 0xFF).toInt()) }
        val previewArgb = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
        val previewColor = Color(previewArgb)
        val hex = String.format(Locale.ROOT, "#%02X%02X%02X", r, g, b)

        FractalAlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(tr("Custom color")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            Modifier
                                .size(48.dp)
                                .clip(FractalTheme.shapes.card)
                                .background(previewColor)
                                .border(1.dp, colors.border, FractalTheme.shapes.card)
                        )
                        Text(hex, style = MaterialTheme.typography.titleMedium, color = colors.text)
                    }
                    Spacer(Modifier.height(4.dp))
                    ColorChannelSlider(tr("Red"), r) { r = it }
                    ColorChannelSlider(tr("Green"), g) { g = it }
                    ColorChannelSlider(tr("Blue"), b) { b = it }
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text(tr("Cancel")) }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSelect(previewArgb)
                    showCustomDialog = false
                }) { Text(tr("Apply")) }
            },
        )
    }
}

@Composable
private fun ColorChannelSlider(label: String, value: Int, onChange: (Int) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = FractalTheme.colors.textSecondary)
            Text(value.toString(), style = MaterialTheme.typography.labelMedium, color = FractalTheme.colors.text)
        }
        MaterialSlider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
        )
    }
}

@Composable
fun GlassTuningControls(
    gui: GuiSettings,
    onUpdate: ((GuiSettings) -> GuiSettings) -> Unit,
) {
    val showForTheme = gui.theme == FractalThemeId.LIQUID_GLASS || gui.theme == FractalThemeId.BLUR
    val showForCarousel = gui.carouselStyle.usesFrostedGlass
    if (!showForTheme && !showForCarousel) return
    SectionTitle(tr("Glass and blur"))
    Slider(
        label = tr("Blur intensity"),
        value = gui.glassBlurIntensity,
        valueFrom = 0,
        valueTo = 100,
        steps = 19,
        labelFormatter = { "$it%" },
        onValueChange = { v -> onUpdate { it.copy(glassBlurIntensity = v) } },
    )
    Slider(
        label = tr("Transparency"),
        value = gui.glassTransparency,
        valueFrom = 0,
        valueTo = 100,
        steps = 19,
        labelFormatter = { "$it%" },
        onValueChange = { v -> onUpdate { it.copy(glassTransparency = v) } },
    )
}

@Composable
fun AppearanceScreen(navigateBack: () -> Unit) {
    val settings by rememberGuiSettings()
    val gui = settings ?: return
    val scope = rememberCoroutineScope()
    val tokens = FractalTheme.tokens
    fun update(block: (GuiSettings) -> GuiSettings) =
        scope.launch { updateGuiSettings(block) }

    FractalScreen(title = tr("Appearance"), onBack = navigateBack) {
        SectionTitle(tr("Theme"))
        ThemePicker(gui.theme) { id ->
            // a wallpaper picked for another theme is kept; "theme default" follows the new theme
            update { it.copy(theme = id) }
        }
        AccentColorPicker(gui.customAccentColor) { argb ->
            update { it.copy(customAccentColor = argb) }
        }
        GlassTuningControls(gui) { block -> update(block) }
        SectionTitle(tr("Library view"))
        LibraryViewPicker(gui.libraryView) { view -> update { it.copy(libraryView = view) } }
        SectionTitle(tr("Carousel cover style"))
        CarouselStylePicker(gui.carouselStyle) { style -> update { it.copy(carouselStyle = style) } }
        SettingToggle(
            tr("Game art backdrop"),
            tr("Show the focused game's blurred art behind the carousel covers"),
            gui.carouselBackdropArt,
        ) { on -> update { it.copy(carouselBackdropArt = on) } }
        SectionTitle(tr("Wallpaper"))
        WallpaperPicker(
            current = gui.wallpaper ?: tokens.defaultWallpaper,
            customImagePath = gui.customWallpaperPath,
            economy = gui.animationEconomy,
            onSelect = { id -> update { it.copy(wallpaper = id) } },
            onCustomImage = { path -> update { it.copy(wallpaper = WallpaperId.CUSTOM, customWallpaperPath = path) } },
        )
        EconomyToggle(gui.animationEconomy) { on -> update { it.copy(animationEconomy = on) } }
        SectionTitle(tr("Sounds"))
        MenuSoundSettings(gui) { block -> update(block) }
        SectionTitle(tr("Intro"))
        SettingToggle(
            tr("Play intro on launch"),
            tr("Short logo animation in the current theme; any button or touch skips it"),
            gui.introOnLaunch,
        ) { on -> update { it.copy(introOnLaunch = on) } }
    }
}
