// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.updater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.BuildConfig
import dev.dfd.fractal.common.ui.components.FractalAlertDialog
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.FractalTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun UpdateDialogHost() {
    val visible by AppUpdater.dialogVisible.collectAsState()
    if (!visible) return

    val state by AppUpdater.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    when (val s = state) {
        UpdateUiState.Idle -> AppUpdater.dismissDialog()

        UpdateUiState.Checking -> {
            FractalAlertDialog(
                onDismissRequest = { AppUpdater.dismissDialog() },
                title = { Text(tr("Checking for updates")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(tr("Looking for a newer version of Fractal…"))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = { AppUpdater.dismissDialog() }) { Text(tr("Cancel")) }
                },
            )
        }

        UpdateUiState.UpToDate -> {
            FractalAlertDialog(
                onDismissRequest = { AppUpdater.dismissDialog() },
                title = { Text(tr("Up to date")) },
                text = {
                    Text(tr("You already have the latest version of Fractal ({0}).", BuildConfig.VERSION_NAME))
                },
                confirmButton = {
                    TextButton(onClick = { AppUpdater.dismissDialog() }) { Text(tr("OK")) }
                },
            )
        }

        is UpdateUiState.Available -> {
            val update = s.update
            FractalAlertDialog(
                onDismissRequest = { AppUpdater.dismissDialog() },
                title = { Text(tr("Update available: {0}", update.title)) },
                text = {
                    Column(
                        Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            tr("Current version: {0}", BuildConfig.VERSION_NAME),
                            style = MaterialTheme.typography.labelMedium,
                            color = FractalTheme.colors.textSecondary,
                        )
                        if (update.apkSize > 0L) {
                            Text(
                                tr("Download size: {0}", formatBytes(update.apkSize)),
                                style = MaterialTheme.typography.labelMedium,
                                color = FractalTheme.colors.textSecondary,
                            )
                        }
                        if (update.notes.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                update.notes.take(1500),
                                style = MaterialTheme.typography.bodySmall,
                                color = FractalTheme.colors.text,
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismissDialog() }) { Text(tr("Later")) }
                },
                confirmButton = {
                    TextButton(onClick = {
                        downloadJob = scope.launch { AppUpdater.downloadUpdate(context, update) }
                    }) { Text(tr("Download and install")) }
                },
            )
        }

        is UpdateUiState.Downloading -> {
            val progress = if (s.totalBytes > 0L) (s.downloadedBytes.toFloat() / s.totalBytes.toFloat()).coerceIn(0f, 1f) else null
            FractalAlertDialog(
                onDismissRequest = {},
                title = { Text(tr("Downloading {0}", s.update.title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (progress != null) {
                            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            Text(
                                "${formatBytes(s.downloadedBytes)} / ${formatBytes(s.totalBytes)} (${(progress * 100).toInt()}%)",
                                style = MaterialTheme.typography.bodySmall,
                                color = FractalTheme.colors.textSecondary,
                            )
                        } else {
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                            Text(
                                formatBytes(s.downloadedBytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = FractalTheme.colors.textSecondary,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        downloadJob?.cancel()
                        downloadJob = null
                        AppUpdater.dismissDialog()
                    }) { Text(tr("Cancel")) }
                },
            )
        }

        is UpdateUiState.ReadyToInstall -> {
            FractalAlertDialog(
                onDismissRequest = { AppUpdater.dismissDialog() },
                title = { Text(tr("Ready to install")) },
                text = {
                    Text(tr("{0} has been downloaded. Tap Install to update Fractal directly.", s.update.title))
                },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismissDialog() }) { Text(tr("Later")) }
                },
                confirmButton = {
                    TextButton(onClick = {
                        AppUpdater.installApk(context, s.apkFile)
                    }) { Text(tr("Install")) }
                },
            )
        }

        is UpdateUiState.Error -> {
            FractalAlertDialog(
                onDismissRequest = { AppUpdater.dismissDialog() },
                title = { Text(tr("Update failed")) },
                text = { Text(s.message) },
                dismissButton = {
                    TextButton(onClick = { AppUpdater.dismissDialog() }) { Text(tr("Close")) }
                },
                confirmButton = {
                    TextButton(onClick = {
                        scope.launch {
                            val u = s.update
                            if (u != null) AppUpdater.downloadUpdate(context, u)
                            else AppUpdater.checkNow(context)
                        }
                    }) { Text(tr("Try again")) }
                },
            )
        }
    }
}

private fun formatBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format(Locale.ROOT, "%.1f MB", mb)
    else String.format(Locale.ROOT, "%.0f KB", bytes / 1024.0)
}
