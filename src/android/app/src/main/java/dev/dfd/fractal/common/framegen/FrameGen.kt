// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

package dev.dfd.fractal.common.framegen

// Lossless Scaling frame generation, ported from Cemu Plus (danielcamilo1)

import android.content.Context
import android.net.Uri
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.nativeinterface.NativeFrameGen
import dev.dfd.fractal.nativeinterface.NativeFrameGen.LosslessDllStatus
import dev.dfd.fractal.nativeinterface.NativeSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

val FrameGenEngineChoices = listOf(NativeFrameGen.Engine.ZEROFG, NativeFrameGen.Engine.LOSSLESS)
val ZeroFgModeChoices = listOf(
    NativeFrameGen.ZeroFgMode.REALLY_ZERO,
    NativeFrameGen.ZeroFgMode.ZERO,
    NativeFrameGen.ZeroFgMode.ZERO_LIGHT,
)
val ZeroFgBackendChoices = listOf(
    NativeFrameGen.ZeroFgBackend.AUTO,
    NativeFrameGen.ZeroFgBackend.COMPAT,
    NativeFrameGen.ZeroFgBackend.LITE,
)
val ZeroFgMaxHeightChoices = listOf(720, 0)
val FrameGenMultiplierChoices = listOf(2, 3, 4)
val FrameGenTargetRateChoices = listOf(0, 60, 90, 120)
val FrameGenFlowScaleChoices = listOf(NativeFrameGen.FLOW_SCALE_AUTO, 50, 75, 100)

val SmartFramePacerChoices = listOf(
    NativeSettings.SmartFramePacerMode.OFF,
    NativeSettings.SmartFramePacerMode.SMART_30,
    NativeSettings.SmartFramePacerMode.ADAPTIVE,
    NativeSettings.SmartFramePacerMode.SMART_40,
)

val DrsModeChoices = listOf(
    NativeSettings.DrsMode.OFF,
    NativeSettings.DrsMode.BALANCED,
    NativeSettings.DrsMode.AGGRESSIVE,
)

fun frameGenEngineToString(engine: Int) = when (engine) {
    NativeFrameGen.Engine.ZEROFG -> tr("ZeroFG v1.3 (Built-in)")
    NativeFrameGen.Engine.LOSSLESS -> tr("Lossless Scaling (DLL)")
    else -> tr("ZeroFG v1.3 (Built-in)")
}

fun zeroFgModeToString(mode: Int) = when (mode) {
    NativeFrameGen.ZeroFgMode.REALLY_ZERO -> tr("ReallyZero (Fast)")
    NativeFrameGen.ZeroFgMode.ZERO -> tr("Zero (Quality)")
    NativeFrameGen.ZeroFgMode.ZERO_LIGHT -> tr("Zero Light (Balanced)")
    else -> tr("ReallyZero (Fast)")
}

fun zeroFgBackendToString(backend: Int) = when (backend) {
    NativeFrameGen.ZeroFgBackend.AUTO -> tr("Auto (Recommended)")
    NativeFrameGen.ZeroFgBackend.COMPAT -> tr("Compat (Vulkan 1.3)")
    NativeFrameGen.ZeroFgBackend.LITE -> tr("Lite (Vulkan 1.1)")
    else -> tr("Auto (Recommended)")
}

fun zeroFgMaxHeightToString(maxHeight: Int) =
    if (maxHeight == 0) tr("Native") else "${maxHeight}p"

fun smartFramePacerToString(mode: Int) = when (mode) {
    NativeSettings.SmartFramePacerMode.OFF -> tr("Off")
    NativeSettings.SmartFramePacerMode.SMART_30 -> tr("Smart 30 FPS")
    NativeSettings.SmartFramePacerMode.ADAPTIVE -> tr("Adaptive (30/60 FPS)")
    NativeSettings.SmartFramePacerMode.SMART_40 -> tr("Smart 40 FPS (120 Hz)")
    else -> tr("Off")
}

fun drsModeToString(mode: Int) = when (mode) {
    NativeSettings.DrsMode.OFF -> tr("Off")
    NativeSettings.DrsMode.BALANCED -> tr("Balanced (65%–100%)")
    NativeSettings.DrsMode.AGGRESSIVE -> tr("Aggressive (50%–100%)")
    else -> tr("Off")
}

fun frameGenMultiplierToString(multiplier: Int) = "${multiplier}x"

fun frameGenTargetRateToString(targetRate: Int) =
    if (targetRate == 0) tr("Fixed multiplier") else tr("Adaptive {0} FPS", targetRate)

fun frameGenFlowScaleToString(flowScale: Int) =
    if (flowScale == NativeFrameGen.FLOW_SCALE_AUTO) tr("Auto") else "$flowScale%"

fun losslessDllStatusToString(status: Int) = when (status) {
    LosslessDllStatus.OK -> tr("Installed")
    LosslessDllStatus.NOT_INSTALLED -> tr("Not installed")
    LosslessDllStatus.UNREADABLE_FILE -> tr("The file could not be read")
    LosslessDllStatus.NOT_PORTABLE_EXECUTABLE -> tr("The file is not a Windows DLL")
    LosslessDllStatus.MISSING_SHADERS -> tr("The DLL does not contain the frame generation shaders")
    LosslessDllStatus.TRANSLATION_FAILED -> tr("The frame generation shaders could not be loaded")
    else -> tr("Unknown error")
}

fun frameGenRuntimeStatusToString(status: Int) = when (status) {
    NativeFrameGen.RuntimeStatus.ACTIVE -> tr("Active")
    NativeFrameGen.RuntimeStatus.UNSUPPORTED_DEVICE -> tr("Not supported by this GPU driver (needs the Vulkan memory model, float16 and null descriptors)")
    NativeFrameGen.RuntimeStatus.DLL_UNAVAILABLE -> tr("Lossless.dll is missing or invalid")
    NativeFrameGen.RuntimeStatus.INIT_FAILED -> tr("Failed to start")
    NativeFrameGen.RuntimeStatus.RESTART_REQUIRED -> tr("Restart the game to turn it on")
    else -> tr("Waiting for the game")
}

/** Cheap check for places that run often: the DLL is only copied there after it was validated. */
fun hasLosslessDll() = File(NativeFrameGen.getLosslessDllPath()).exists()

/**
 * Copies the user selected Lossless.dll into the user data folder after checking that it
 * contains the frame generation shaders. Returns one of [LosslessDllStatus].
 * Fractal never ships or downloads the DLL: it only reads the shaders out of the user's own copy.
 */
suspend fun installLosslessDll(context: Context, uri: Uri): Int = withContext(Dispatchers.IO) {
    val destination = File(NativeFrameGen.getLosslessDllPath())
    val temporary = File(destination.parentFile, "${destination.name}.tmp")
    try {
        destination.parentFile?.mkdirs()
        val copied = context.contentResolver.openInputStream(uri)?.use { input ->
            temporary.outputStream().use { output -> input.copyTo(output) }
            true
        } ?: false
        if (!copied) {
            return@withContext LosslessDllStatus.UNREADABLE_FILE
        }

        val status = NativeFrameGen.validateLosslessDll(temporary.path)
        if (status != LosslessDllStatus.OK) {
            return@withContext status
        }

        destination.delete()
        if (!temporary.renameTo(destination)) {
            return@withContext LosslessDllStatus.UNREADABLE_FILE
        }
        NativeFrameGen.notifyLosslessDllChanged()
        LosslessDllStatus.OK
    } catch (exception: Exception) {
        LosslessDllStatus.UNREADABLE_FILE
    } finally {
        temporary.delete()
    }
}

suspend fun removeLosslessDll(): Boolean = withContext(Dispatchers.IO) {
    val removed = NativeFrameGen.removeLosslessDll()
    if (removed) {
        NativeFrameGen.setEnabled(false)
        NativeSettings.saveSettings()
    }
    removed
}
