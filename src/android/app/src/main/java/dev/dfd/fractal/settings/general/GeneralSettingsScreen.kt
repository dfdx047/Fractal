package dev.dfd.fractal.settings.general

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dfd.fractal.common.io.DiscKeysManager
import dev.dfd.fractal.common.settings.GamePadPosition
import dev.dfd.fractal.common.ui.components.Button
import dev.dfd.fractal.common.ui.components.Header
import dev.dfd.fractal.common.ui.components.ScreenContent
import dev.dfd.fractal.common.ui.components.SingleSelection
import dev.dfd.fractal.common.ui.components.Toggle
import dev.dfd.fractal.common.ui.localization.currentLanguageCode
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.nativeinterface.NativeSettings
import kotlinx.coroutines.launch

@Composable
fun GeneralSettingsScreen(
    navigateBack: () -> Unit,
    viewModel: GeneralSettingsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var installedKeyCount by remember { mutableIntStateOf(DiscKeysManager.countInstalledKeys(context)) }

    val keysPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val result = DiscKeysManager.importDiscKeys(context, uri)
            installedKeyCount = DiscKeysManager.countInstalledKeys(context)
            val msg = when (result) {
                is DiscKeysManager.ImportResult.Success -> tr("Imported {0} Wii U disc keys", result.keyCount)
                is DiscKeysManager.ImportResult.Error -> result.message
            }
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val emulationSettings by viewModel.emulationSettings.collectAsState()

    ScreenContent(
        appBarText = tr("General settings"),
        navigateBack = navigateBack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) {
        Header(tr("Language"))
        SingleSelection(
            label = tr("App language"),
            choice = currentLanguageCode,
            onChoiceChanged = { viewModel.setLanguage(language = it, context) },
            choiceToString = { viewModel.languageToDisplayNameMap[it] ?: it },
            choices = viewModel.languages,
        )
        SingleSelection(
            label = tr("Console language"),
            description = tr("Language the games use, if they support it"),
            initialChoice = NativeSettings::getConsoleLanguage,
            onChoiceChanged = NativeSettings::setConsoleLanguage,
            choiceToString = { consoleLanguageToString(it) },
            choices = listOf(
                NativeSettings.ConsoleLanguage.JAPANESE,
                NativeSettings.ConsoleLanguage.ENGLISH,
                NativeSettings.ConsoleLanguage.FRENCH,
                NativeSettings.ConsoleLanguage.GERMAN,
                NativeSettings.ConsoleLanguage.ITALIAN,
                NativeSettings.ConsoleLanguage.SPANISH,
                NativeSettings.ConsoleLanguage.CHINESE,
                NativeSettings.ConsoleLanguage.KOREAN,
                NativeSettings.ConsoleLanguage.DUTCH,
                NativeSettings.ConsoleLanguage.PORTUGUESE,
                NativeSettings.ConsoleLanguage.RUSSIAN,
                NativeSettings.ConsoleLanguage.TAIWANESE,
            ),
        )

        Header(tr("Screens"))
        SingleSelection(
            label = tr("GamePad position"),
            description = tr("Where the GamePad screen goes when both screens are shown"),
            choice = emulationSettings.gamePadPosition,
            onChoiceChanged = { viewModel.setGamePadPosition(it) },
            choiceToString = { gamePadPositionToString(it) },
            choices = GamePadPosition.entries,
        )

        Header(tr("Battery"))
        Toggle(
            label = tr("Save battery"),
            description = tr("Reduces CPU use and heat in light games"),
            helpText = tr("The emulated CPU rests when a game has time to spare: less CPU use, heat and battery drain in light games, but slightly less smooth (the slowest frames a few fps lower). Heavy games are not affected"),
            initialCheckedState = NativeSettings::getSaveBattery,
            onCheckedChanged = NativeSettings::setSaveBattery,
        )

        Header(tr("Disc keys"))
        Button(
            label = tr("Import keys.txt"),
            description = if (installedKeyCount > 0) tr("{0} keys installed (WUD/WUX decryption ready)", installedKeyCount)
            else tr("Not installed (required for WUD/WUX disc images)"),
            onClick = { keysPickerLauncher.launch(arrayOf("text/*", "*/*")) },
        )
        Button(
            label = tr("Get keys.txt (GitHub)"),
            description = tr("Opens the Wii U disc keys guide in your browser"),
            onClick = { DiscKeysManager.openDiscKeysGuide(context) },
        )
    }
}

private fun gamePadPositionToString(position: GamePadPosition) = when (position) {
    GamePadPosition.ABOVE -> tr("Above")
    GamePadPosition.BELOW -> tr("Below")
    GamePadPosition.LEFT -> tr("Left")
    GamePadPosition.RIGHT -> tr("Right")
}

private fun consoleLanguageToString(channels: Int): String = when (channels) {
    NativeSettings.ConsoleLanguage.JAPANESE -> tr("Japanese")
    NativeSettings.ConsoleLanguage.ENGLISH -> tr("English")
    NativeSettings.ConsoleLanguage.FRENCH -> tr("French")
    NativeSettings.ConsoleLanguage.GERMAN -> tr("German")
    NativeSettings.ConsoleLanguage.ITALIAN -> tr("Italian")
    NativeSettings.ConsoleLanguage.SPANISH -> tr("Spanish")
    NativeSettings.ConsoleLanguage.CHINESE -> tr("Chinese")
    NativeSettings.ConsoleLanguage.KOREAN -> tr("Korean")
    NativeSettings.ConsoleLanguage.DUTCH -> tr("Dutch")
    NativeSettings.ConsoleLanguage.PORTUGUESE -> tr("Portuguese")
    NativeSettings.ConsoleLanguage.RUSSIAN -> tr("Russian")
    NativeSettings.ConsoleLanguage.TAIWANESE -> tr("Taiwanese")
    else -> throw IllegalArgumentException("Invalid console language: $channels")
}