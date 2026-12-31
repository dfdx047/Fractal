// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.emulation.menu

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.dfd.fractal.common.ui.fractal.SierpinskiMark
import dev.dfd.fractal.common.ui.fractal.focusRing
import dev.dfd.fractal.common.ui.fractal.gamepadConfirm
import dev.dfd.fractal.common.ui.icons.FractalIcons
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.fractalSurface
import dev.dfd.fractal.nativeinterface.NativeEmulation
import dev.dfd.fractal.nativeinterface.NativeSaveState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaveStatesDialog(
    selectedSlot: Int,
    busyMessage: String?,
    onSelectSlot: (Int) -> Unit,
    onSave: (Int) -> Unit,
    onLoad: (Int) -> Unit,
    onUndoLoad: () -> Unit,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = FractalTheme.colors
    val shape = FractalTheme.shapes.card
    var titleId by remember { mutableStateOf(0L) }
    var slots by remember { mutableStateOf<List<NativeSaveState.SlotInfo>>(emptyList()) }
    var hasUndo by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    val firstFocus = remember { FocusRequester() }

    LaunchedEffect(busyMessage, reloadNonce) {
        if (busyMessage != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            val tid = runCatching { NativeEmulation.getForegroundTitleId() }.getOrDefault(0L)
            val list = NativeSaveState.readAllSlots(tid)
            val undo = NativeSaveState.hasUndoState(tid)
            Triple(tid, list, undo)
        }
        titleId = loaded.first
        slots = loaded.second
        hasUndo = loaded.third
    }

    LaunchedEffect(Unit) {
        runCatching { firstFocus.requestFocus() }
    }

    Dialog(
        onDismissRequest = { if (busyMessage == null) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(emulationMenuColor())
                    .border(1.dp, colors.accent.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SierpinskiMark(Modifier.size(24.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            tr("Save states"),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.text,
                        )
                        Text(
                            tr("5 instant slots per game with thumbnail and Undo Load"),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        enabled = busyMessage == null,
                    ) {
                        Text(tr("Close"), color = colors.accent)
                    }
                }

                // Undo Load banner when available
                if (hasUndo) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.accent.copy(alpha = 0.14f))
                            .border(1.dp, colors.accent.copy(alpha = 0.4f), shape)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(FractalIcons.Refresh, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                tr("Undo last load"),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.text,
                            )
                            Text(
                                tr("Return to the moment right before your last Load State"),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                        OutlinedButton(
                            onClick = onUndoLoad,
                            enabled = busyMessage == null,
                        ) {
                            Text(tr("Undo Load"))
                        }
                    }
                }

                // Busy indicator
                if (busyMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .fractalSurface(shape, FractalTheme.surface)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = colors.accent)
                        Text(busyMessage, style = MaterialTheme.typography.bodyMedium, color = colors.text)
                    }
                }

                // 5 Slots list (scrollable for compact/square 720x720 displays)
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val displayed = if (slots.size == NativeSaveState.NUM_SLOTS) slots
                    else (0 until NativeSaveState.NUM_SLOTS).map {
                        NativeSaveState.SlotInfo(it, false, 0L, 0L, 0L, null)
                    }
                    displayed.forEachIndexed { idx, info ->
                        SaveStateSlotCard(
                            info = info,
                            selected = idx == selectedSlot,
                            busy = busyMessage != null,
                            modifier = if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier,
                            onSelect = { onSelectSlot(idx) },
                            onSave = {
                                onSelectSlot(idx)
                                onSave(idx)
                            },
                            onLoad = {
                                onSelectSlot(idx)
                                onLoad(idx)
                            },
                            onDelete = {
                                onDelete(idx)
                                reloadNonce++
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaveStateSlotCard(
    info: NativeSaveState.SlotInfo,
    selected: Boolean,
    busy: Boolean,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = FractalTheme.colors
    val shape = FractalTheme.shapes.card
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()

    val thumbBitmap = remember(info.thumbnailPng, info.timestampUnix) {
        info.thumbnailPng?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
        }
    }

    val subtitle = remember(info.exists, info.timestampUnix, info.fileSizeBytes) {
        if (!info.exists) {
            tr("Empty slot")
        } else {
            val dateStr = if (info.timestampUnix > 0L) {
                SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).format(Date(info.timestampUnix * 1000L))
            } else ""
            val sizeMb = info.fileSizeBytes / (1024.0 * 1024.0)
            if (dateStr.isNotEmpty()) String.format(Locale.getDefault(), "%s · %.1f MB", dateStr, sizeMb)
            else String.format(Locale.getDefault(), "%.1f MB", sizeMb)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .focusRing(focused, shape, gap = 2.dp)
            .clip(shape)
            .fractalSurface(shape, FractalTheme.surface, if (focused || selected) colors.surfaceHigh else null)
            .then(
                if (selected) Modifier.border(1.5.dp, colors.accent.copy(alpha = 0.7f), shape) else Modifier
            )
            .gamepadConfirm { if (!busy) onSelect() }
            .clickable(interaction, ripple(), enabled = !busy, onClick = onSelect)
            .heightIn(min = 74.dp)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 16:9 Thumbnail preview
        Box(
            modifier = Modifier
                .width(104.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.45f))
                .border(1.dp, colors.textSecondary.copy(alpha = 0.25f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            if (thumbBitmap != null) {
                Image(
                    bitmap = thumbBitmap,
                    contentDescription = tr("Slot {0}", info.slot + 1),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    if (info.exists) "#${info.slot + 1}" else tr("Empty"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                )
            }
        }

        // Metadata + actions
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    tr("Slot {0}", info.slot + 1),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onSave,
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    modifier = Modifier.height(34.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text(tr("Save"), style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onLoad,
                    enabled = !busy && info.exists,
                    modifier = Modifier.height(34.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                ) {
                    Text(tr("Load"), style = MaterialTheme.typography.labelMedium)
                }
                if (info.exists) {
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDelete,
                        enabled = !busy,
                        modifier = Modifier.height(34.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(tr("Delete"), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }
        }
    }
}
