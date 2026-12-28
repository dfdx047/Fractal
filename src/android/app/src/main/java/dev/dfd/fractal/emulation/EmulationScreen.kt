package dev.dfd.fractal.emulation

import android.annotation.SuppressLint
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import dev.dfd.fractal.common.io.DiscKeysManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import dev.dfd.fractal.common.ui.fractal.dialogHints
import dev.dfd.fractal.common.ui.fractal.PadButton
import dev.dfd.fractal.common.ui.fractal.ButtonHint
import dev.dfd.fractal.common.ui.components.FractalAlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.dfd.fractal.common.settings.GamePadPosition
import dev.dfd.fractal.common.input.ControllerRequirements
import dev.dfd.fractal.common.settings.HotkeyAction
import dev.dfd.fractal.common.ui.extensions.showMessage
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.emulation.emulatedusbdevices.EmulatedUSBDevicesDialog
import dev.dfd.fractal.emulation.input.ControllerTypeHint
import dev.dfd.fractal.emulation.input.HotkeyManager
import dev.dfd.fractal.emulation.input.InputApiUsage
import dev.dfd.fractal.emulation.input.SimulatedGyroOverlay
import dev.dfd.fractal.nativeinterface.NativeInput
import dev.dfd.fractal.settings.input.controller.AutoControllerMapping
import dev.dfd.fractal.common.ui.localization.controllerTypeToString
import kotlinx.coroutines.delay
import dev.dfd.fractal.common.settings.InputOverlaySettings
import dev.dfd.fractal.common.settings.performanceHudSettings
import dev.dfd.fractal.common.settings.updatePerformanceHud
import dev.dfd.fractal.emulation.hud.PerformanceHudOverlay
import dev.dfd.fractal.common.settings.OverlayControllerType
import dev.dfd.fractal.common.settings.activeProfile
import dev.dfd.fractal.common.settings.createProfile
import dev.dfd.fractal.common.settings.deleteProfile
import dev.dfd.fractal.common.settings.renameProfile
import dev.dfd.fractal.common.settings.selectProfile
import dev.dfd.fractal.emulation.inputoverlay.InputOverlayController
import dev.dfd.fractal.emulation.inputoverlay.InputOverlaySurface
import dev.dfd.fractal.emulation.inputoverlay.InputOverlayView.InputMode
import dev.dfd.fractal.emulation.inputoverlay.ui.OverlayEditor
import dev.dfd.fractal.emulation.inputoverlay.ui.OverlayEditorSession
import dev.dfd.fractal.common.settings.setInputRect
import dev.dfd.fractal.emulation.inputoverlay.ui.ConfirmDialog
import dev.dfd.fractal.emulation.inputoverlay.ui.OverlayAppearanceDialog
import dev.dfd.fractal.emulation.inputoverlay.ui.ProfilesDialog
import dev.dfd.fractal.emulation.inputoverlay.ui.displayName
import dev.dfd.fractal.nativeinterface.NativeEmulation
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.emulation.inputoverlay.styleKey
import dev.dfd.fractal.emulation.inputoverlay.ui.overlayPaletteFor
import dev.dfd.fractal.emulation.menu.EmulationMenuActions
import dev.dfd.fractal.emulation.menu.EmulationMenuContent
import dev.dfd.fractal.emulation.menu.EmulationPanel
import dev.dfd.fractal.emulation.menu.EmulationPanels
import dev.dfd.fractal.emulation.menu.SaveStatesDialog
import dev.dfd.fractal.emulation.menu.SurfaceRef
import dev.dfd.fractal.emulation.menu.UpscalingFilterChoices
import dev.dfd.fractal.emulation.menu.emulationMenuColor
import dev.dfd.fractal.emulation.menu.scalingFilterName
import dev.dfd.fractal.nativeinterface.NativeSaveState
import dev.dfd.fractal.nativeinterface.NativeSettings
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun EmulationScreen(
    gamePath: String,
    setMotionSensorEnabled: (Boolean) -> Unit,
    onCalibrateMotion: () -> Boolean = { false },
    onResetMotionCalibration: () -> Unit = {},
    setInputListeningEnabled: (Boolean) -> Unit,
    onQuit: () -> Unit,
    onRestartGame: () -> Unit = {},
    viewModel: EmulationViewModel = viewModel(
        factory = EmulationViewModel.Factory, extras = MutableCreationExtras().apply {
            set(EmulationViewModel.LAUNCH_PATH_KEY, gamePath)
        }),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var showQuitConfirmationDialog by remember { mutableStateOf(false) }
    var editorSession by remember { mutableStateOf<OverlayEditorSession?>(null) }
    var editorTesting by remember { mutableStateOf(false) }
    var pausedBeforeEditing by remember { mutableStateOf(false) }
    var pausedBeforeGameSettings by remember { mutableStateOf(false) }
    var showEmulatedUSBDevices by remember { mutableStateOf(false) }
    var showSaveStatesDialog by remember { mutableStateOf(false) }
    var selectedSaveSlot by remember { mutableIntStateOf(0) }
    var saveStateBusyMessage by remember { mutableStateOf<String?>(null) }
    val overlayController = remember { InputOverlayController() }
    var overlayDialog by remember { mutableStateOf<OverlayDialogState?>(null) }
    var panel by remember { mutableStateOf<EmulationPanel?>(null) }
    val mainSurface = remember { SurfaceRef() }

    val emulationError by viewModel.emulationError.collectAsState()
    val isEmulationInitialized by viewModel.isEmulationInitialized.collectAsState()
    val sideMenuState by viewModel.sideMenuState.collectAsState()
    val displayOptions by viewModel.displayOptions.collectAsState()
    val gamePadPosition by viewModel.gamePadPosition.collectAsState()
    val isInputOverlayVisible by viewModel.isInputOverlayVisible.collectAsState()
    val inputOverlaySettings by viewModel.inputOverlaySettings.collectAsState()
    val performanceHud by remember { performanceHudSettings() }.collectAsState(initial = null)


    fun closeDrawer() {
        scope.launch {
            drawerState.close()
        }
    }

    suspend fun toggleMenu() {
        drawerState.apply {
            if (isClosed) {
                open()
            } else {
                close()
            }
        }
    }

    fun applyMenuState(transform: (SideMenuState) -> SideMenuState) {
        val old = viewModel.sideMenuState.value
        val new = transform(old)
        if (new == old) return
        viewModel.updateSideMenuState(new)
        if (new.isMotionEnabled != old.isMotionEnabled) setMotionSensorEnabled(new.isMotionEnabled)
        if (new.isTVReplacedWithPad != old.isTVReplacedWithPad) NativeEmulation.setReplaceTVWithPadView(new.isTVReplacedWithPad)
    }

    fun captureScreenshot() {
        scope.launch {
            val view = mainSurface.view
            val bitmap = view?.let { captureSurface(it) }
            val uri = bitmap?.let { saveScreenshot(context, it) }
            snackbarHostState.showMessage(
                scope,
                if (uri != null) tr("Screenshot saved to Pictures/Fractal") else tr("Could not take a screenshot"),
            )
        }
    }

    suspend fun captureThumbnailPng(): ByteArray? {
        val view = mainSurface.view ?: return null
        val bitmap = captureSurface(view) ?: return null
        return withContext(Dispatchers.Default) {
            runCatching {
                val scaled = Bitmap.createScaledBitmap(bitmap, 320, 180, true)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
                if (scaled !== bitmap) scaled.recycle()
                bitmap.recycle()
                out.toByteArray()
            }.getOrNull()
        }
    }

    fun saveStateErrorMessage(code: Int): String = when (code) {
        NativeSaveState.RESULT_FILE_NOT_FOUND -> tr("Slot is empty")
        NativeSaveState.RESULT_CORRUPT -> tr("Save state file is corrupted")
        NativeSaveState.RESULT_TITLE_MISMATCH -> tr("Save state belongs to another game")
        NativeSaveState.RESULT_RPX_MISMATCH -> tr("Game version mismatch for this save state")
        else -> tr("Save state failed (code {0})", code)
    }

    fun performSaveState(slot: Int) {
        if (saveStateBusyMessage != null) return
        scope.launch {
            saveStateBusyMessage = tr("Saving state to Slot {0}…", slot + 1)
            val thumb = captureThumbnailPng()
            val code = withContext(Dispatchers.IO) { NativeSaveState.saveState(slot, thumb) }
            val ms = NativeSaveState.getLastOperationMs()
            saveStateBusyMessage = null
            if (code == NativeSaveState.RESULT_OK) {
                snackbarHostState.showMessage(scope, tr("Saved Slot {0} ({1} ms)", slot + 1, ms))
            } else {
                snackbarHostState.showMessage(scope, saveStateErrorMessage(code))
            }
        }
    }

    fun performLoadState(slot: Int) {
        if (saveStateBusyMessage != null) return
        scope.launch {
            saveStateBusyMessage = if (slot == NativeSaveState.UNDO_SLOT) tr("Undoing last load…")
            else tr("Loading state from Slot {0}…", slot + 1)
            val code = withContext(Dispatchers.IO) { NativeSaveState.loadState(slot) }
            val ms = NativeSaveState.getLastOperationMs()
            saveStateBusyMessage = null
            if (code == NativeSaveState.RESULT_OK) {
                showSaveStatesDialog = false
                if (viewModel.sideMenuState.value.isPaused) viewModel.setPaused(false)
                closeDrawer()
                val msg = if (slot == NativeSaveState.UNDO_SLOT) tr("Undo Load complete ({0} ms)", ms)
                else tr("Loaded Slot {0} ({1} ms)", slot + 1, ms)
                snackbarHostState.showMessage(scope, msg)
            } else {
                snackbarHostState.showMessage(scope, saveStateErrorMessage(code))
            }
        }
    }

    fun performDeleteState(slot: Int) {
        scope.launch {
            withContext(Dispatchers.IO) {
                val tid = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
                NativeSaveState.deleteState(tid, slot)
            }
            snackbarHostState.showMessage(scope, tr("Deleted Slot {0}", slot + 1))
        }
    }

    fun setPaused(paused: Boolean) {
        viewModel.setPaused(paused)
    }

    /** Runs a hotkey or shortcut button action. */
    suspend fun perform(action: HotkeyAction) {
        // full screen panels take the controller; their own dialogs must not be covered
        if (panel != null) return
        when (action) {
            HotkeyAction.QUIT -> showQuitConfirmationDialog = true
            HotkeyAction.TOGGLE_MENU -> toggleMenu()
            HotkeyAction.SHOW_EMULATED_USB_DEVICES_DIALOG -> showEmulatedUSBDevices = true
            HotkeyAction.TOGGLE_PAUSE -> {
                val paused = !viewModel.sideMenuState.value.isPaused
                setPaused(paused)
                snackbarHostState.showMessage(scope, if (paused) tr("Paused") else tr("Resumed"))
            }

            HotkeyAction.TAKE_SCREENSHOT -> captureScreenshot()
            HotkeyAction.SWAP_TV_AND_PAD -> applyMenuState { it.copy(isTVReplacedWithPad = !it.isTVReplacedWithPad) }
            HotkeyAction.TOGGLE_PAD_SCREEN -> applyMenuState { it.copy(isPadVisible = !it.isPadVisible) }
            HotkeyAction.TOGGLE_INPUT_OVERLAY -> applyMenuState { it.copy(isInputOverlayVisible = !it.isInputOverlayVisible) }
            HotkeyAction.TOGGLE_MOTION -> {
                applyMenuState { it.copy(isMotionEnabled = !it.isMotionEnabled) }
                snackbarHostState.showMessage(
                    scope,
                    if (viewModel.sideMenuState.value.isMotionEnabled) tr("Motion enabled") else tr("Motion disabled"),
                )
            }

            HotkeyAction.CALIBRATE_MOTION -> {
                if (!viewModel.sideMenuState.value.isMotionEnabled) applyMenuState { it.copy(isMotionEnabled = true) }
                snackbarHostState.showMessage(
                    scope,
                    if (onCalibrateMotion()) tr("Gyro calibrated") else tr("Hold the device still and try again"),
                )
            }

            HotkeyAction.TOGGLE_FPS_OVERLAY -> {
                updatePerformanceHud { it.copy(enabled = !it.enabled) }
            }

            HotkeyAction.TOGGLE_ASPECT_RATIO -> {
                viewModel.updateDisplayOptions {
                    it.copy(
                        fullscreenScaling = if (it.fullscreenScaling == NativeSettings.FullscreenScaling.STRETCH)
                            NativeSettings.FullscreenScaling.KEEP_ASPECT_RATIO else NativeSettings.FullscreenScaling.STRETCH
                    )
                }
                viewModel.saveDisplayOptions()
                snackbarHostState.showMessage(
                    scope,
                    if (viewModel.displayOptions.value.fullscreenScaling == NativeSettings.FullscreenScaling.STRETCH)
                        tr("Stretch") else tr("Keep aspect ratio"),
                )
            }

            HotkeyAction.CYCLE_UPSCALE_FILTER -> {
                viewModel.updateDisplayOptions {
                    val index = UpscalingFilterChoices.indexOf(it.upscaleFilter)
                    it.copy(upscaleFilter = UpscalingFilterChoices[(index + 1).mod(UpscalingFilterChoices.size)])
                }
                viewModel.saveDisplayOptions()
                snackbarHostState.showMessage(
                    scope,
                    tr("Upscale filter: {0}", scalingFilterName(viewModel.displayOptions.value.upscaleFilter)),
                )
            }

            HotkeyAction.QUICK_SAVE -> performSaveState(selectedSaveSlot)
            HotkeyAction.QUICK_LOAD -> performLoadState(selectedSaveSlot)
            HotkeyAction.SAVE_STATE_MENU -> {
                closeDrawer()
                showSaveStatesDialog = true
            }

            HotkeyAction.TOGGLE_PAD_PIP -> {
                applyMenuState {
                    val enablePip = !it.isPadFloatingPip
                    it.copy(isPadVisible = if (enablePip) true else it.isPadVisible, isPadFloatingPip = enablePip)
                }
            }

            HotkeyAction.TOGGLE_SIMULATED_GYRO -> {
                applyMenuState { it.copy(isSimulatedGyroEnabled = !it.isSimulatedGyroEnabled) }
                snackbarHostState.showMessage(
                    scope,
                    if (viewModel.sideMenuState.value.isSimulatedGyroEnabled) tr("Simulated gyro enabled") else tr("Simulated gyro disabled"),
                )
            }
        }
    }

    /** Opens the editor of the on-screen controls over the game. */
    fun startEditing() {
        val settings = viewModel.inputOverlaySettings.value
        editorSession = OverlayEditorSession(settings)
        editorTesting = false
        pausedBeforeEditing = viewModel.sideMenuState.value.isPaused
        if (settings.pauseWhileEditing) viewModel.setPaused(true)
    }

    fun finishEditing(saved: InputOverlaySettings?) {
        if (saved != null) {
            viewModel.updateInputOverlaySettings { saved }
            snackbarHostState.showMessage(scope, tr("Layout saved"))
        }
        overlayController.select(null)
        editorSession = null
        editorTesting = false
        viewModel.setPaused(pausedBeforeEditing)
    }

    BackHandler {
        if (drawerState.isAnimationRunning) {
            return@BackHandler
        }

        scope.launch {
            toggleMenu()
        }
    }

    // while editing, back leaves the editor (the editor asks before dropping changes)
    BackHandler(enabled = editorSession != null && drawerState.isClosed) {
        val session = editorSession ?: return@BackHandler
        if (session.isDirty) {
            overlayDialog = OverlayDialogState.ConfirmDiscardEdits
        } else {
            finishEditing(null)
        }
    }

    LaunchedEffect(drawerState.isClosed) {
        setInputListeningEnabled(drawerState.isClosed)
        if (drawerState.isClosed) {
            viewModel.saveDisplayOptions()
        } else {
            viewModel.refreshDisplayOptions()
        }
    }

    LaunchedEffect(Unit) {
        HotkeyManager.actions.collect { action -> perform(action) }
    }

    // a game well below full speed that has a lower resolution in its graphic packs: say so once
    LaunchedEffect(isEmulationInitialized) {
        if (!isEmulationInitialized) return@LaunchedEffect
        val titleId = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
        if (titleId == 0L || ResolutionHint.wasShown(context, titleId)) return@LaunchedEffect
        val suggestion = ResolutionHint.watch(titleId) {
            viewModel.sideMenuState.value.isPaused || editorSession != null
        } ?: return@LaunchedEffect
        ResolutionHint.markShown(context, titleId)
        snackbarHostState.currentSnackbarData?.dismiss()
        val result = snackbarHostState.showSnackbar(
            message = ResolutionHint.message(suggestion),
            actionLabel = ResolutionHint.action(suggestion),
            withDismissAction = true,
            duration = SnackbarDuration.Indefinite,
        )
        if (result != SnackbarResult.ActionPerformed) return@LaunchedEffect
        if (!ResolutionHint.apply(suggestion)) {
            snackbarHostState.showMessage(scope, tr("Couldn't change the resolution"))
            return@LaunchedEffect
        }
        val restart = snackbarHostState.showSnackbar(
            message = tr("{0} is set for this game: it takes effect when the game starts again. You can change it in the game's settings.", suggestion.resolution),
            actionLabel = tr("Restart now"),
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (restart == SnackbarResult.ActionPerformed) onRestartGame()
    }

    // the game reads the GamePad only (or never), and the player's input goes to the other kind: say so once
    LaunchedEffect(isEmulationInitialized) {
        if (!isEmulationInitialized) return@LaunchedEffect
        // the game profile slots are loaded now: one that only sets player 1's type gets the gamepad
        runCatching {
            AutoControllerMapping.showMappedToast(context, AutoControllerMapping.mapConnectedControllers(context))
        }
        overlayController.rebuild()

        // Immediate protection against known Wii U title controller requirements (e.g. Star Fox Zero, Splatoon, Wii Sports Club)
        run {
            val titleId = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
            if (titleId != 0L) {
                val padMode = runCatching {
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.getPadDisplayModeForTitle(titleId)
                }.getOrDefault(dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.GLOBAL)
                when (padMode) {
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.TV_ONLY -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = false, isPadFloatingPip = false, isTVReplacedWithPad = false) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.GAMEPAD_ONLY -> {
                        NativeEmulation.setReplaceTVWithPadView(true)
                        applyMenuState { it.copy(isPadVisible = false, isPadFloatingPip = false, isTVReplacedWithPad = true) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.LIGHTWEIGHT_PIP -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = true, isPadFloatingPip = true, isPadOnSecondScreen = false, isTVReplacedWithPad = false) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.PHYSICAL_SECOND_SCREEN -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = true, isPadFloatingPip = false, isPadOnSecondScreen = true, isTVReplacedWithPad = false) }
                    }
                }
            }
            val currentType = runCatching {
                if (NativeInput.isControllerDisabled(0)) NativeInput.EmulatedControllerType.DISABLED
                else NativeInput.getControllerType(0)
            }.getOrDefault(NativeInput.EmulatedControllerType.VPAD)
            val incompat = if (titleId != 0L) ControllerRequirements.isIncompatible(titleId, currentType) else null
            if (incompat != null && !ControllerTypeHint.wasShown(context, titleId)) {
                ControllerTypeHint.markShown(context, titleId)
                val targetName = controllerTypeToString(incompat.recommendedControllerType)
                val result = snackbarHostState.showSnackbar(
                    message = tr("{0} requires {1} to play properly.", incompat.titleHint, targetName),
                    actionLabel = tr("Switch to {0}", targetName),
                    withDismissAction = true,
                    duration = SnackbarDuration.Long,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    val ok = ControllerTypeHint.applyType(context, titleId, incompat.recommendedControllerType)
                    overlayController.rebuild()
                    snackbarHostState.showMessage(
                        scope,
                        if (ok) tr("Controller 1 is now {0} in this game. You can change it in the game's settings.", targetName)
                        else tr("Couldn't change the controller"),
                    )
                }
            }
        }
        var waited = 0L
        for (at in ControllerTypeHint.CHECK_DELAYS_MS) {
            delay(at - waited)
            waited = at
            val titleId = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
            if (titleId == 0L || ControllerTypeHint.wasShown(context, titleId)) return@LaunchedEffect
            if (viewModel.sideMenuState.value.isPaused || editorSession != null) continue
            val usage = InputApiUsage.read() ?: return@LaunchedEffect
            val overlaySlot = viewModel.inputOverlaySettings.value
                .takeIf { viewModel.sideMenuState.value.isInputOverlayVisible }?.controllerIndex
            val suggestion = ControllerTypeHint.check(usage, overlaySlot) ?: continue
            ControllerTypeHint.markShown(context, titleId)
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = suggestion.message,
                actionLabel = suggestion.action,
                withDismissAction = true,
                duration = SnackbarDuration.Indefinite,
            )
            if (result == SnackbarResult.ActionPerformed) {
                val ok = ControllerTypeHint.apply(context, suggestion, titleId)
                // the touch controls drive the controller that changed
                if (ok && overlaySlot != null && overlaySlot != 0) {
                    viewModel.updateInputOverlaySettings { it.copy(controllerIndex = 0) }
                }
                overlayController.rebuild()
                snackbarHostState.showMessage(
                    scope,
                    if (ok) tr(
                        "Controller 1 is now {0} in this game. You can change it in the game's settings.",
                        controllerTypeToString(suggestion.fix.controllerType),
                    )
                    else tr("Couldn't change the controller"),
                )
            }
            return@LaunchedEffect
        }
    }

    val menuActions = remember {
        object : EmulationMenuActions {
            override fun resume() {
                viewModel.setPaused(false)
                closeDrawer()
            }
            override fun setPaused(paused: Boolean) = viewModel.setPaused(paused)
            override fun openSaveStates() {
                closeDrawer()
                showSaveStatesDialog = true
            }
            override fun takeScreenshot() = captureScreenshot()
            override fun quit() {
                showQuitConfirmationDialog = true
                closeDrawer()
            }
            override fun restartGame() {
                closeDrawer()
                onRestartGame()
            }

            override fun updateMenuState(transform: (SideMenuState) -> SideMenuState) = applyMenuState(transform)
            override fun updateDisplay(transform: (DisplayOptions) -> DisplayOptions) = viewModel.updateDisplayOptions(transform)
            override fun editOverlay() {
                startEditing()
                closeDrawer()
            }

            override fun overlayProfiles() {
                overlayDialog = OverlayDialogState.Profiles
                closeDrawer()
            }

            override fun overlayStyle() {
                overlayDialog = OverlayDialogState.Options
                closeDrawer()
            }

            override fun resetOverlay() {
                overlayDialog = OverlayDialogState.ConfirmReset
                closeDrawer()
            }

            override fun controllerSettings() {
                panel = EmulationPanel.ControllerPicker
            }

            override fun calibrateMotion() {
                snackbarHostState.showMessage(
                    scope,
                    if (onCalibrateMotion()) tr("Gyro calibrated") else tr("Hold the device still and try again"),
                )
            }

            override fun resetMotionCalibration() {
                onResetMotionCalibration()
                snackbarHostState.showMessage(scope, tr("Gyro calibration reset"))
            }

            override fun hotkeys() {
                panel = EmulationPanel.Hotkeys
                closeDrawer()
            }

            override fun emulatedUsbDevices() {
                showEmulatedUSBDevices = true
                closeDrawer()
            }

            override fun gameSettings() {
                val game = RunningGame.current(gamePath) ?: return
                // the game waits while its settings are open
                pausedBeforeGameSettings = viewModel.sideMenuState.value.isPaused
                viewModel.setPaused(true)
                panel = EmulationPanel.GameSettings(game)
                closeDrawer()
            }

            override fun gamePacks() {
                val game = RunningGame.current(gamePath) ?: return
                pausedBeforeGameSettings = viewModel.sideMenuState.value.isPaused
                viewModel.setPaused(true)
                panel = EmulationPanel.GamePacks(game)
                closeDrawer()
            }

            override fun switchPlayer1Controller(controllerType: Int) {
                val titleId = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
                if (titleId == 0L) return
                val ok = ControllerTypeHint.applyType(context, titleId, controllerType)
                overlayController.rebuild()
                snackbarHostState.showMessage(
                    scope,
                    if (ok) tr("Controller 1 is now {0} in this game.", controllerTypeToString(controllerType))
                    else tr("Couldn't change the controller"),
                )
            }
        }
    }

    val menuShape = if (FractalTheme.shapes.card is CutCornerShape) {
        CutCornerShape(bottomEnd = 18.dp)
    } else {
        RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            ModalDrawerSheet(
                drawerShape = menuShape,
                drawerContainerColor = emulationMenuColor(),
                drawerContentColor = FractalTheme.colors.text,
            ) {
                EmulationMenuContent(
                    isOpen = drawerState.isOpen,
                    state = sideMenuState,
                    display = displayOptions,
                    actions = menuActions,
                )
            }
        },
    ) {
        EmulationSurfaces(
            sideMenuState = sideMenuState,
            gamePadPosition = gamePadPosition,
            mainHolderCallback = viewModel.mainHolderCallback,
            padHolderCallback = viewModel.padHolderCallback,
            onInitializeEmulation = viewModel::initializeEmulation,
            onMainSurfaceView = { mainSurface.view = it },
            canShowPad = isEmulationInitialized && emulationError == null,
        )

        val session = editorSession
        val shownOverlaySettings = session?.working ?: inputOverlaySettings
        InputOverlaySurface(
            isVisible = isInputOverlayVisible || session != null,
            inputOverlaySettings = shownOverlaySettings,
            inputMode = if (session != null && !editorTesting) InputMode.EDIT else InputMode.DEFAULT,
            controller = overlayController,
            palette = overlayPaletteFor(shownOverlaySettings),
            passthroughToMainSurface = !sideMenuState.isPadVisible || sideMenuState.isPadFloatingPip,
            onLegacyLayout = viewModel::migrateLegacyInputOverlayLayout,
            onShortcut = HotkeyManager::trigger,
            onInputMoved = { target, rect, portrait ->
                val type = overlayController.controllerType
                if (type != null) session?.update { it.setInputRect(type, target.styleKey, rect, portrait) }
            },
        )

        // Lightweight single-swapchain GamePad PiP: Vulkan composites the DRC quad directly in the TV pass,
        // while this overlay handles drag, resize, and GamePad touch coordinates (zero 2nd SurfaceView/swapchain)
        val pipSecondDisplay = rememberSecondDisplay()
        val showSingleSwapchainPip = sideMenuState.isPadVisible &&
            sideMenuState.isPadFloatingPip &&
            !(sideMenuState.isPadOnSecondScreen && pipSecondDisplay != null) &&
            session == null &&
            isEmulationInitialized &&
            emulationError == null
        if (showSingleSwapchainPip) {
            GamePadPipOverlay(
                initialSizePercent = sideMenuState.padSizePercent,
            )
        }

        // above the on-screen controls, taking only the touches on itself; out of the way while they are edited
        if (sideMenuState.isSimulatedGyroEnabled && session == null && isEmulationInitialized && emulationError == null) {
            val fgTitleId = remember(isEmulationInitialized, panel) {
                runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
            }
            val gyroSens = remember(fgTitleId, panel) {
                if (fgTitleId != 0L) {
                    runCatching {
                        dev.dfd.fractal.nativeinterface.NativeGameTitles.getGyroSensitivityForTitle(fgTitleId) / 100f
                    }.getOrDefault(1.0f)
                } else 1.0f
            }
            SimulatedGyroOverlay(
                physicalMotionEnabled = sideMenuState.isMotionEnabled,
                sensitivity = gyroSens,
                onClose = { applyMenuState { it.copy(isSimulatedGyroEnabled = false) } },
            )
        }

        val hud = performanceHud
        if (hud != null && hud.enabled && session == null && isEmulationInitialized && emulationError == null) {
            PerformanceHudOverlay(
                settings = hud,
                onMoved = { x, y -> scope.launch { updatePerformanceHud { it.copy(x = x, y = y) } } },
            )
        }

        if (session != null) {
            OverlayEditor(
                session = session,
                controller = overlayController,
                onSave = { finishEditing(it) },
                onCancel = { finishEditing(null) },
                testing = editorTesting,
                onTestingChange = { editorTesting = it },
                paused = sideMenuState.isPaused,
                onPausedChange = viewModel::setPaused,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    emulationError?.let {
        EmulationErrorDialog(it, onQuit = onQuit, onRestartGame = onRestartGame)
    }

    if (!isEmulationInitialized) {
        EmulationLoadingDialog()
    }

    if (showQuitConfirmationDialog) {
        EmulationQuitConfirmationDialog(
            onQuit = onQuit,
            onDismiss = { showQuitConfirmationDialog = false },
        )
    }

    if (showEmulatedUSBDevices) {
        EmulatedUSBDevicesDialog(
            onDismiss = { showEmulatedUSBDevices = false },
        )
    }

    if (showSaveStatesDialog) {
        SaveStatesDialog(
            selectedSlot = selectedSaveSlot,
            busyMessage = saveStateBusyMessage,
            onSelectSlot = { selectedSaveSlot = it },
            onSave = { performSaveState(it) },
            onLoad = { performLoadState(it) },
            onUndoLoad = { performLoadState(NativeSaveState.UNDO_SLOT) },
            onDelete = { performDeleteState(it) },
            onDismiss = { showSaveStatesDialog = false },
        )
    }

    EmulationPanels(
        panel = panel,
        onPanelChange = { next ->
            if (next == null || next is EmulationPanel.Controller || next == EmulationPanel.Hotkeys) closeDrawer()
            if (next == null && (panel is EmulationPanel.GameSettings || panel is EmulationPanel.GamePacks) && !pausedBeforeGameSettings) viewModel.setPaused(false)
            panel = next
        },
        onRestartGame = onRestartGame,
        onClosed = {
            // the panel's window took the key events: nothing pressed before stays held
            HotkeyManager.clearPressedKeys()
            runCatching { NativeInput.resetAllActiveInputs() }
            // re-apply per-game display mode if user edited Game Settings live
            val tid = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
            if (tid != 0L) {
                when (runCatching { dev.dfd.fractal.nativeinterface.NativeGameTitles.getPadDisplayModeForTitle(tid) }.getOrDefault(-1)) {
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.TV_ONLY -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = false, isPadFloatingPip = false, isTVReplacedWithPad = false) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.GAMEPAD_ONLY -> {
                        NativeEmulation.setReplaceTVWithPadView(true)
                        applyMenuState { it.copy(isPadVisible = false, isPadFloatingPip = false, isTVReplacedWithPad = true) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.LIGHTWEIGHT_PIP -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = true, isPadFloatingPip = true, isPadOnSecondScreen = false, isTVReplacedWithPad = false) }
                    }
                    dev.dfd.fractal.nativeinterface.NativeGameTitles.PadDisplayMode.PHYSICAL_SECOND_SCREEN -> {
                        NativeEmulation.setReplaceTVWithPadView(false)
                        applyMenuState { it.copy(isPadVisible = true, isPadFloatingPip = false, isPadOnSecondScreen = true, isTVReplacedWithPad = false) }
                    }
                }
            }
            // the emulated controller type may have changed
            overlayController.rebuild()
        },
    )

    overlayController.controllerType?.let { controllerType ->
        InputOverlayDialogs(
            state = overlayDialog,
            settings = inputOverlaySettings,
            controllerType = controllerType,
            controller = overlayController,
            onUpdate = viewModel::updateInputOverlaySettings,
            onReset = { viewModel.resetInputOverlayLayout(controllerType) },
            onDiscardEdits = { finishEditing(null) },
            onStateChange = { overlayDialog = it },
        )
    }

    EmulationTextInputDialog()
}

/** Overlay dialogs opened from the side menu. */
private sealed interface OverlayDialogState {
    data object Profiles : OverlayDialogState
    data object Options : OverlayDialogState
    data object ConfirmReset : OverlayDialogState
    data object ConfirmDiscardEdits : OverlayDialogState
}

@Composable
private fun InputOverlayDialogs(
    state: OverlayDialogState?,
    settings: InputOverlaySettings,
    controllerType: OverlayControllerType,
    controller: InputOverlayController,
    onUpdate: ((InputOverlaySettings) -> InputOverlaySettings) -> Unit,
    onReset: () -> Unit,
    onDiscardEdits: () -> Unit,
    onStateChange: (OverlayDialogState?) -> Unit,
) {
    val dismiss = { onStateChange(null) }
    when (state) {
        null -> {}
        OverlayDialogState.Profiles -> ProfilesDialog(
            settings = settings,
            controllerType = controllerType,
            onSelect = { profile -> onUpdate { it.selectProfile(controllerType, profile.id) } },
            onCreate = { name, copyFrom -> onUpdate { it.createProfile(controllerType, name, copyFrom) } },
            onRename = { profile, name -> onUpdate { it.renameProfile(profile.id, name) } },
            onDelete = { profile -> onUpdate { it.deleteProfile(controllerType, profile.id) } },
            onDismiss = dismiss,
        )

        OverlayDialogState.Options -> OverlayAppearanceDialog(
            settings = settings,
            onUpdate = onUpdate,
            onPreview = controller::previewAppearance,
            onDismiss = dismiss,
        )

        OverlayDialogState.ConfirmReset -> ConfirmDialog(
            title = tr("Back to the automatic layout"),
            message = tr(
                "Put every input of the profile \"{0}\" back on the layout made for this screen? Button options, macros and shortcuts are kept.",
                settings.activeProfile(controllerType).displayName(),
            ),
            confirmText = tr("Reset"),
            onConfirm = {
                onReset()
                dismiss()
            },
            onDismiss = dismiss,
        )

        OverlayDialogState.ConfirmDiscardEdits -> ConfirmDialog(
            title = tr("Discard changes"),
            message = tr("Leave the editor without saving the changes?"),
            confirmText = tr("Discard"),
            onConfirm = {
                dismiss()
                onDiscardEdits()
            },
            onDismiss = dismiss,
        )
    }
}

@Composable
private fun EmulationSurfaces(
    sideMenuState: SideMenuState,
    gamePadPosition: GamePadPosition?,
    mainHolderCallback: SurfaceHolder.Callback,
    padHolderCallback: SurfaceHolder.Callback,
    onInitializeEmulation: () -> Unit,
    onMainSurfaceView: (SurfaceView?) -> Unit = {},
    canShowPad: Boolean = true,
) {
    val resolvedPosition = gamePadPosition ?: GamePadPosition.RIGHT
    val isVertical = resolvedPosition.isVertical()
    val appearsAfterTV = resolvedPosition.appearsAfterTV()
    val context = LocalContext.current
    val secondDisplay = rememberSecondDisplay()
    // the presentation goes away while the game is in the background and comes back with it: its surface is
    // released with the main one and has to be created again to be drawn to
    val lifecycleState by androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle.currentStateFlow.collectAsState()
    val isStarted = lifecycleState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)
    // the GamePad surface comes once the game runs: it needs the renderer (the choice is remembered between games)
    val wantsPad = sideMenuState.isPadVisible && canShowPad
    val padOnSecondScreen = wantsPad && sideMenuState.isPadOnSecondScreen && secondDisplay != null
    val showPresentation = padOnSecondScreen && isStarted
    val isPadVisible = wantsPad && !padOnSecondScreen

    DisposableEffect(showPresentation, secondDisplay) {
        if (!showPresentation) return@DisposableEffect onDispose {}
        val presentation = PadPresentation(context, secondDisplay, padHolderCallback)
        val shown = runCatching { presentation.show() }.isSuccess
        onDispose { if (shown) presentation.dismiss() }
    }

    val padInSplit = isPadVisible && !sideMenuState.isPadFloatingPip

    @Composable
    fun MainSurface(modifier: Modifier) {
        EmulationSurface(
            modifier = modifier,
            isTV = true,
            holderCallback = mainHolderCallback,
            afterInit = { onInitializeEmulation() },
            onView = onMainSurfaceView,
        )
    }

    @Composable
    fun PadSurface(modifier: Modifier) {
        if (padInSplit) {
            EmulationSurface(
                modifier = modifier,
                isTV = false,
                holderCallback = padHolderCallback,
            )
        }
    }

    @Composable
    fun SurfacesInOrder(itemModifier: Modifier) {
        if (appearsAfterTV) {
            MainSurface(itemModifier)
            PadSurface(itemModifier)
        } else {
            PadSurface(itemModifier)
            MainSurface(itemModifier)
        }
    }

    // MainSurface stays permanently mounted in LinearLayout so toggling PiP NEVER destroys the TV swapchain!
    LinearLayout(isVertical) { itemModifier ->
        SurfacesInOrder(itemModifier)
    }
}

@Composable
private fun GamePadPipOverlay(
    initialSizePercent: Int,
) {
    DisposableEffect(Unit) {
        onDispose {
            NativeEmulation.setPipOverlayRect(false, 0f, 0f, 0f, 0f)
            NativeInput.onPadPipTouch(0f, 0f, false)
        }
    }

    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = androidx.compose.ui.platform.LocalDensity.current
        val maxW = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val maxH = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val minPipW = with(density) { 168.dp.toPx() }.coerceAtMost(maxW * 0.45f)
        val maxPipW = (maxW * 0.58f).coerceAtLeast(minPipW)
        val barH = with(density) { 24.dp.toPx() }
        val defaultW = (maxW * (initialSizePercent / 200f).coerceIn(0.22f, 0.48f)).coerceIn(minPipW, maxPipW)

        var pipW by remember(maxW, initialSizePercent) { androidx.compose.runtime.mutableFloatStateOf(defaultW) }
        val pipH = (pipW * 9f / 16f).coerceAtMost((maxH - barH - 16f).coerceAtLeast(80f))
        var offX by remember(maxW) { androidx.compose.runtime.mutableFloatStateOf((maxW - pipW - 20f).coerceAtLeast(8f)) }
        var offY by remember(maxH) { androidx.compose.runtime.mutableFloatStateOf(with(density) { 44.dp.toPx() }) }

        // Clamp position if screen rotated or resized
        val clampedX = offX.coerceIn(4f, (maxW - pipW - 4f).coerceAtLeast(4f))
        val clampedY = offY.coerceIn(4f, (maxH - pipH - barH - 4f).coerceAtLeast(4f))

        LaunchedEffect(clampedX, clampedY, pipW, pipH, maxW, maxH, barH) {
            val contentY = clampedY + barH
            NativeEmulation.setPipOverlayRect(
                true,
                (clampedX / maxW).coerceIn(0f, 0.96f),
                (contentY / maxH).coerceIn(0f, 0.96f),
                (pipW / maxW).coerceIn(0.05f, 1f),
                (pipH / maxH).coerceIn(0.05f, 1f),
            )
        }

        Column(
            modifier = Modifier
                .offset { androidx.compose.ui.unit.IntOffset(clampedX.toInt(), clampedY.toInt()) }
                .size(
                    width = with(density) { pipW.toDp() },
                    height = with(density) { (pipH + barH).toDp() },
                )
                .clip(RoundedCornerShape(10.dp))
                .border(1.5.dp, FractalTheme.colors.accent.copy(alpha = 0.78f), RoundedCornerShape(10.dp)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
                    .background(FractalTheme.colors.surfaceHigh.copy(alpha = 0.88f))
                    .pointerInput(maxW, maxH, pipW, pipH) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            offX = (offX + drag.x).coerceIn(4f, (maxW - pipW - 4f).coerceAtLeast(4f))
                            offY = (offY + drag.y).coerceIn(4f, (maxH - pipH - barH - 4f).coerceAtLeast(4f))
                        }
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    tr("GamePad PiP · drag"),
                    style = MaterialTheme.typography.labelSmall,
                    color = FractalTheme.colors.accent,
                    maxLines = 1,
                )
                Text(
                    "${(pipW / maxW * 100f).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = FractalTheme.colors.text.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            }
            // Transparent content window: Vulkan composites the DRC texture directly underneath on the TV swapchain!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(pipW, pipH) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = true)
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val h = size.height.toFloat().coerceAtLeast(1f)
                            NativeInput.onPadPipTouch(
                                (down.position.x / w).coerceIn(0f, 1f),
                                (down.position.y / h).coerceIn(0f, 1f),
                                true,
                            )
                            down.consume()
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.pressed) {
                                    NativeInput.onPadPipTouch(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f),
                                        true,
                                    )
                                    change.consume()
                                } else {
                                    NativeInput.onPadPipTouch(
                                        (change.position.x / w).coerceIn(0f, 1f),
                                        (change.position.y / h).coerceIn(0f, 1f),
                                        false,
                                    )
                                    change.consume()
                                    break
                                }
                            }
                        }
                    },
            ) {
                // Bottom-right resize handle
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(24.dp)
                        .background(
                            FractalTheme.colors.accent.copy(alpha = 0.45f),
                            RoundedCornerShape(topStart = 8.dp),
                        )
                        .pointerInput(maxW, maxH, minPipW, maxPipW) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                val nextW = (pipW + drag.x).coerceIn(minPipW, maxPipW)
                                pipW = nextW
                                offX = offX.coerceIn(4f, (maxW - nextW - 4f).coerceAtLeast(4f))
                            }
                        },
                )
            }
        }
    }
}

@Composable
private fun LinearLayout(
    isVertical: Boolean,
    content: @Composable (Modifier) -> Unit,
) {
    if (isVertical) {
        Column(modifier = Modifier.fillMaxSize()) {
            content(Modifier.weight(1f))
        }
    } else {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = Modifier.fillMaxSize()) {
                content(Modifier.weight(1f))
            }
        }
    }
}

@Composable
@SuppressLint("ClickableViewAccessibility")
private fun EmulationSurface(
    modifier: Modifier,
    isTV: Boolean,
    holderCallback: SurfaceHolder.Callback,
    afterInit: () -> Unit = {},
    onView: (SurfaceView?) -> Unit = {},
    overlayAboveMainSurface: Boolean = false,
) {
    DisposableEffect(Unit) { onDispose { onView(null) } }
    AndroidView(
        modifier = modifier,
        factory = { context ->
            SurfaceView(context).apply {
                if (overlayAboveMainSurface) {
                    setZOrderMediaOverlay(true)
                }
                var initialized = false

                fun tryInit(holder: SurfaceHolder, width: Int, height: Int) {
                    if (initialized || width <= 0 || height <= 0 || !holder.surface.isValid) return
                    initialized = true
                    afterInit()
                }

                setOnTouchListener(CanvasOnTouchListener(isTV))

                holder.addCallback(holderCallback)

                holder.addCallback(object : SurfaceHolder.Callback {
                    override fun surfaceChanged(
                        holder: SurfaceHolder, format: Int, width: Int, height: Int
                    ) {
                        tryInit(holder, width, height)
                    }

                    override fun surfaceCreated(holder: SurfaceHolder) {
                        val frame = holder.surfaceFrame
                        val w = if (frame.width() > 0) frame.width() else width
                        val h = if (frame.height() > 0) frame.height() else height
                        if (w > 0 && h > 0 && holder.surface.isValid) {
                            holderCallback.surfaceChanged(holder, 0, w, h)
                            tryInit(holder, w, h)
                        }
                    }

                    override fun surfaceDestroyed(holder: SurfaceHolder) {}
                })

                addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) {
                        post {
                            if (!initialized && holder.surface.isValid) {
                                val frame = holder.surfaceFrame
                                val w = if (frame.width() > 0) frame.width() else width
                                val h = if (frame.height() > 0) frame.height() else height
                                if (w > 0 && h > 0) {
                                    holderCallback.surfaceChanged(holder, 0, w, h)
                                    tryInit(holder, w, h)
                                }
                            }
                        }
                    }

                    override fun onViewDetachedFromWindow(v: View) {}
                })
                onView(this)
            }
        })
}

@Composable
private fun EmulationQuitConfirmationDialog(onQuit: () -> Unit, onDismiss: () -> Unit) {
    FractalAlertDialog(
        hints = dialogHints(confirm = tr("Yes"), cancel = tr("No")),
        title = { Text(tr("Exit confirmation")) },
        text = { Text(tr("Are you sure you want to exit?")) },
        confirmButton = { TextButton(onClick = onQuit) { Text(tr("Yes")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("No")) } },
        onDismissRequest = onDismiss,
    )
}

/**
 * Drawn inside the EmulationActivity window rather than as a separate Dialog window: on external
 * USB-C displays (e.g. Redmagic GameSpace), spawning a modal Dialog window before the SurfaceView
 * is laid out can prevent surfaceChanged from being delivered and stall startup (#22).
 */
@Composable
private fun EmulationLoadingDialog() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .padding(24.dp)
                .widthIn(min = 260.dp, max = 380.dp),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            border = BorderStroke(1.dp, FractalTheme.colors.border),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = tr("Initializing emulation"),
                    style = MaterialTheme.typography.titleMedium,
                    color = FractalTheme.colors.text,
                )
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun EmulationErrorDialog(
    error: NativeError,
    onQuit: () -> Unit,
    onRestartGame: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var keysStatusMessage by remember(error) { mutableStateOf<String?>(null) }
    var keysImportedOk by remember(error) { mutableStateOf(false) }

    val keysPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            when (val res = DiscKeysManager.importDiscKeys(context, uri)) {
                is DiscKeysManager.ImportResult.Success -> {
                    keysImportedOk = true
                    keysStatusMessage = tr("Imported {0} keys! Tap Retry to launch the game.", res.keyCount)
                }
                is DiscKeysManager.ImportResult.Error -> {
                    keysImportedOk = false
                    keysStatusMessage = res.message
                }
            }
        }
    }

    val errorMessage = remember(error) {
        when (error) {
            is NativeError.SystemInitializationError -> tr("Failed to initialize")

            is NativeError.RendererInitializationError ->
                tr("Failed creating renderer: {0}", error.message)

            is NativeError.SurfaceCreationError -> tr("Failed creating surface: {0}", error.message)

            NativeError.GameFilesNotFoundError -> tr("Unable to launch game because the base files were not found.")
            NativeError.NoDiscKeysError -> tr("Could not decrypt title. WUD/WUX disc images require a valid keys.txt file. Import your keys.txt below or open the GitHub guide to obtain it.")
            NativeError.NoTitleTikError -> tr("Could not decrypt title because title.tik is missing.")
            is NativeError.UnknownTilePrepareError ->
                tr("Unable to launch game\nPath: {0}", error.launchPath)

            NativeError.LaunchingTitleError -> tr("Failed to launch title")
        }
    }

    if (error == NativeError.NoDiscKeysError) {
        FractalAlertDialog(
            hints = listOf(ButtonHint(PadButton.A, if (keysImportedOk) tr("Retry") else tr("Quit"))),
            title = { Text(tr("Missing disc keys (keys.txt)")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(errorMessage)
                    keysStatusMessage?.let { status ->
                        Text(
                            text = status,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (keysImportedOk) FractalTheme.colors.accent else MaterialTheme.colorScheme.error,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = { keysPickerLauncher.launch(arrayOf("text/*", "*/*")) }) {
                            Text(tr("Import keys.txt"))
                        }
                        TextButton(onClick = { DiscKeysManager.openDiscKeysGuide(context) }) {
                            Text(tr("Get keys.txt (GitHub)"))
                        }
                    }
                }
            },
            confirmButton = {
                if (keysImportedOk) {
                    TextButton(onClick = onRestartGame) { Text(tr("Retry")) }
                } else {
                    TextButton(onClick = onQuit) { Text(tr("Quit")) }
                }
            },
            dismissButton = if (keysImportedOk) {
                { TextButton(onClick = onQuit) { Text(tr("Quit")) } }
            } else null,
            onDismissRequest = {},
        )
    } else {
        FractalAlertDialog(
            hints = listOf(ButtonHint(PadButton.A, tr("Quit"))),
            title = { Text(tr("Error")) },
            text = { Text(errorMessage) },
            confirmButton = { TextButton(onClick = onQuit) { Text(tr("Quit")) } },
            onDismissRequest = {},
        )
    }
}
