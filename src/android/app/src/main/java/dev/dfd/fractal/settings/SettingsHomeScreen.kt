package dev.dfd.fractal.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import dev.dfd.fractal.BuildConfig
import dev.dfd.fractal.common.ui.fractal.FractalScreen
import dev.dfd.fractal.common.ui.fractal.SettingsNavRow
import dev.dfd.fractal.common.ui.icons.FractalIcons
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.themedPanel
import dev.dfd.fractal.common.updater.AppUpdater
import dev.dfd.fractal.games.library.DebugReport
import dev.dfd.fractal.games.library.tryOpenDataFolder
import dev.dfd.fractal.games.library.tryShareDebugReport
import dev.dfd.fractal.nativeinterface.NativeActiveSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private class SettingsEntry(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val onClick: () -> Unit,
)

/** Width from which a section lays its entries out in two columns (landscape, tablets). */
private val TwoColumnMinWidth = 720.dp

@Composable
fun SettingsHomeScreen(
    goToGeneralSettings: () -> Unit,
    goToGamePaths: () -> Unit,
    goToDataFolder: () -> Unit,
    goToTitleManager: () -> Unit,
    goToAccountSettings: () -> Unit,
    goToWelcome: () -> Unit,
    goToGraphicsSettings: () -> Unit,
    goToGraphicPacks: () -> Unit,
    goToFrameGenSettings: () -> Unit,
    goToDrivers: () -> Unit,
    goToAudioSettings: () -> Unit,
    goToInputSettings: () -> Unit,
    goToInputOverlaySettings: () -> Unit,
    goToHotkeySettings: () -> Unit,
    goToAppearance: () -> Unit,
    goToOverlaySettings: () -> Unit,
    goToEmulatedUSBDevicesSettings: () -> Unit,
    goToAbout: () -> Unit,
    navigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    FractalScreen(title = tr("Settings"), onBack = navigateBack) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            SettingsSectionGroup(
                title = tr("System & Library"),
                subtitle = tr("Folders, titles, language and accounts"),
                SettingsEntry(
                    FractalIcons.Settings, tr("General settings"),
                    tr("App and console language, GamePad position, battery"),
                    dropUnlessResumed(block = goToGeneralSettings),
                ),
                SettingsEntry(
                    FractalIcons.Folder, tr("Game folders"),
                    tr("Folders scanned for games"),
                    dropUnlessResumed(block = goToGamePaths),
                ),
                SettingsEntry(
                    FractalIcons.Box, tr("Title manager"),
                    tr("Installed games, updates, DLCs and .wua conversion"),
                    dropUnlessResumed(block = goToTitleManager),
                ),
                SettingsEntry(
                    FractalIcons.FolderAdd, tr("Emulator data folder"),
                    tr("Saves, shader caches and packs: internal or SD card"),
                    dropUnlessResumed(block = goToDataFolder),
                ),
                SettingsEntry(
                    FractalIcons.User, tr("Account settings"),
                    tr("Wii U accounts and online service"),
                    dropUnlessResumed(block = goToAccountSettings),
                ),
                SettingsEntry(
                    FractalIcons.Sparkle, tr("Welcome setup"),
                    tr("Run the first-use setup again"),
                    dropUnlessResumed(block = goToWelcome),
                ),
            )

            SettingsSectionGroup(
                title = tr("Graphics"),
                subtitle = tr("Renderer, GPU drivers, graphic packs and frame generation"),
                SettingsEntry(
                    FractalIcons.Display, tr("Graphics settings"),
                    tr("Shaders, VSync, scaling filters and gamma"),
                    dropUnlessResumed(block = goToGraphicsSettings),
                ),
                SettingsEntry(
                    FractalIcons.Chip, tr("Drivers"),
                    tr("Install GPU drivers and switch between them"),
                    dropUnlessResumed(block = goToDrivers),
                ),
                SettingsEntry(
                    FractalIcons.Layers, tr("Graphic packs"),
                    tr("Community resolution, FPS, mods and fixes"),
                    dropUnlessResumed(block = goToGraphicPacks),
                ),
                SettingsEntry(
                    FractalIcons.Stats, tr("Frame generation"),
                    tr("Lossless Scaling frame generation"),
                    dropUnlessResumed(block = goToFrameGenSettings),
                ),
            )

            SettingsSectionGroup(
                title = tr("Controls & Audio"),
                subtitle = tr("Gamepads, touch overlay, hotkeys and sound"),
                SettingsEntry(
                    FractalIcons.Gamepad, tr("Controllers"),
                    tr("Emulated controllers, mappings and motion"),
                    dropUnlessResumed(block = goToInputSettings),
                ),
                SettingsEntry(
                    FractalIcons.TouchControls, tr("On-screen controls"),
                    tr("Touch buttons shown over the game"),
                    dropUnlessResumed(block = goToInputOverlaySettings),
                ),
                SettingsEntry(
                    FractalIcons.Keyboard, tr("Hotkeys"),
                    tr("Button combinations for emulator actions"),
                    dropUnlessResumed(block = goToHotkeySettings),
                ),
                SettingsEntry(
                    FractalIcons.Speaker, tr("Audio settings"),
                    tr("Latency, volume and channels of TV and GamePad"),
                    dropUnlessResumed(block = goToAudioSettings),
                ),
            )

            SettingsSectionGroup(
                title = tr("Interface & Advanced"),
                subtitle = tr("Themes, performance HUD and emulated USB"),
                SettingsEntry(
                    FractalIcons.Palette, tr("Appearance"),
                    tr("Theme, wallpaper, library view and sounds"),
                    dropUnlessResumed(block = goToAppearance),
                ),
                SettingsEntry(
                    FractalIcons.Stats, tr("Overlay settings"),
                    tr("Performance HUD, notifications and log"),
                    dropUnlessResumed(block = goToOverlaySettings),
                ),
                SettingsEntry(
                    FractalIcons.Usb, tr("Emulated USB devices"),
                    tr("Skylanders portal, Infinity base and Dimensions toypad"),
                    dropUnlessResumed(block = goToEmulatedUSBDevicesSettings),
                ),
            )

            SettingsSectionGroup(
                title = tr("Updates & Support"),
                subtitle = tr("Fractal {0}", BuildConfig.VERSION_NAME),
                SettingsEntry(
                    FractalIcons.Download, tr("Check for updates"),
                    tr("Download and install new Fractal releases inside the app"),
                    { scope.launch { AppUpdater.checkNow(context) } },
                ),
                SettingsEntry(
                    FractalIcons.Folder, tr("Open Fractal folder"),
                    tr("Browse saves, shader caches and configuration files"),
                    {
                        if (!tryOpenDataFolder(context)) {
                            Toast.makeText(context, tr("Failed to open Fractal folder"), Toast.LENGTH_SHORT).show()
                        }
                    },
                ),
                SettingsEntry(
                    FractalIcons.Share, tr("Share debug report"),
                    tr("Export logs and session info for bug reports"),
                    {
                        val userData = File(NativeActiveSettings.getUserDataPath())
                        if (!DebugReport.hasContent(userData)) {
                            Toast.makeText(context, tr("No log or game session to report yet"), Toast.LENGTH_SHORT).show()
                        } else {
                            scope.launch {
                                val report = withContext(Dispatchers.IO) { runCatching { DebugReport.build(userData) }.getOrNull() }
                                if (report == null || !tryShareDebugReport(context)) {
                                    Toast.makeText(context, tr("Failed to create the debug report"), Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                ),
                SettingsEntry(
                    FractalIcons.Info, tr("About Fractal"),
                    tr("Version, licenses and credits"),
                    dropUnlessResumed(block = goToAbout),
                ),
            )
        }
    }
}

/** Visually grouped settings category with accent header, divider and responsive 1/2-column layout. */
@Composable
private fun SettingsSectionGroup(title: String, subtitle: String, vararg entries: SettingsEntry) {
    val colors = FractalTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .themedPanel()
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 4.dp, height = 22.dp)
                    .clip(FractalTheme.shapes.chip)
                    .background(colors.accent)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accent,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        HorizontalDivider(color = colors.border.copy(alpha = 0.55f), thickness = 1.dp)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= TwoColumnMinWidth) 2 else 1
            Column {
                entries.toList().chunked(columns).forEach { row ->
                    // the cards of a row share their height, so a description on two lines doesn't make them uneven
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { entry ->
                            SettingsNavRow(
                                title = entry.title,
                                description = entry.description,
                                icon = entry.icon,
                                onClick = entry.onClick,
                                descriptionMaxLines = 2,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                        // keep the last entry of an odd row at column width
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
