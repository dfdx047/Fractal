// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.emulation.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.nativeinterface.NativeInput
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Virtual touch-driven GamePad gyro/tilt pad for titles that require gyro aiming or shrines (e.g. Fatal Frame,
 * Breath of the Wild, Splatoon, Star Fox Zero) on devices without physical gyro or while playing stationary.
 */
@Composable
fun SimulatedGyroOverlay(
    physicalMotionEnabled: Boolean,
    sensitivity: Float = 1.0f,
    onClose: () -> Unit,
) {
    val colors = FractalTheme.colors
    val density = LocalDensity.current
    var pitchRad by remember { mutableFloatStateOf(0f) }
    var yawRad by remember { mutableFloatStateOf(0f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(Unit) {
        NativeInput.setDeviceMotionEnabled(true)
        NativeInput.resetDeviceMotion()
        onDispose {
            if (!physicalMotionEnabled) {
                NativeInput.setDeviceMotionEnabled(false)
            }
        }
    }

    // Stream smooth 60 Hz simulated gyro + gravity vector to Cemu's VPAD motion pipeline
    LaunchedEffect(Unit) {
        while (true) {
            val nowNs = System.nanoTime()
            val cp = cos(pitchRad)
            val sp = sin(pitchRad)
            val sr = sin(yawRad * 0.5f)
            val cr = cos(yawRad * 0.5f)
            // Gravity in screen space matching DeviceMotionHandler's AIM_AHEAD_UP reference
            val ax = (-sr * cp).coerceIn(-1f, 1f)
            val ay = (0.866f * cp - 0.5f * sp).coerceIn(-1f, 1f)
            val az = (-0.5f * cp - 0.866f * sp * cr).coerceIn(-1f, 1f)
            NativeInput.onDeviceMotion(nowNs, velX, velY, 0f, ax, ay, az)
            velX = if (kotlin.math.abs(velX) < 0.001f) 0f else velX * 0.65f
            velY = if (kotlin.math.abs(velY) < 0.001f) 0f else velY * 0.65f
            delay(16L)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val padSizePx = with(density) { 156.dp.toPx() }
        val maxW = with(density) { maxWidth.toPx() }
        val maxH = with(density) { maxHeight.toPx() }
        var posX by remember(maxW) { mutableFloatStateOf((maxW - padSizePx - 32f).coerceAtLeast(16f)) }
        var posY by remember(maxH) { mutableFloatStateOf(72f) }

        Column(
            modifier = Modifier
                .offset { IntOffset(posX.roundToInt(), posY.roundToInt()) }
                .size(width = 164.dp, height = 192.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.68f))
                .border(1.5.dp, colors.accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Draggable header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(maxW, maxH) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            posX = (posX + drag.x).coerceIn(8f, (maxW - padSizePx - 8f).coerceAtLeast(8f))
                            posY = (posY + drag.y).coerceIn(8f, (maxH - padSizePx - 48f).coerceAtLeast(8f))
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    tr("Gyro Pad"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accent,
                )
                TextButton(
                    onClick = {
                        pitchRad = 0f
                        yawRad = 0f
                        velX = 0f
                        velY = 0f
                        NativeInput.resetDeviceMotion()
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.size(width = 78.dp, height = 24.dp),
                ) {
                    Text(tr("Center"), style = MaterialTheme.typography.labelSmall, color = Color.White, maxLines = 1)
                }
            }

            // Touch-drag gyro surface
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                    .pointerInput(sensitivity) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val sensMult = sensitivity.coerceIn(0.25f, 3.0f)
                            val dragScale = 0.012f * sensMult
                            yawRad = (yawRad + drag.x * dragScale).coerceIn(-PI.toFloat(), PI.toFloat())
                            pitchRad = (pitchRad + drag.y * dragScale).coerceIn(-1.25f, 1.25f)
                            velY = (-drag.x * 0.12f * sensMult).coerceIn(-10f, 10f)
                            velX = (-drag.y * 0.12f * sensMult).coerceIn(-10f, 10f)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                val dotX = (yawRad / PI.toFloat()).coerceIn(-1f, 1f) * 44f
                val dotY = (pitchRad / 1.25f).coerceIn(-1f, 1f) * 44f
                Box(
                    modifier = Modifier
                        .offset { IntOffset(dotX.roundToInt(), dotY.roundToInt()) }
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.85f))
                        .border(2.dp, Color.White, CircleShape)
                )
            }

            Text(
                tr("Drag to tilt · Drag title to move"),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
            )
        }
    }
}
