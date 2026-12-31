// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.titles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.common.ui.components.FractalAlertDialog
import dev.dfd.fractal.common.ui.extensions.formatBytes
import dev.dfd.fractal.common.ui.localization.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AddonInstallActions(
    val installZip: (expectedBaseTitleId: Long?) -> Unit,
    val installFolder: (expectedBaseTitleId: Long?) -> Unit,
)

@Composable
fun rememberAddonInstallActions(
    snackbar: SnackbarHostState,
    onInstalled: () -> Unit = {},
): AddonInstallActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingExpectedTitleId by remember { mutableStateOf<Long?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableStateOf<ExternalInstallProgress?>(null) }

    fun notify(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg)
        }
    }

    fun handleResult(res: ExternalInstallResult) {
        when (res) {
            is ExternalInstallResult.Success -> {
                val summary = res.installedTitles.joinToString(", ") { t ->
                    when (t.kind) {
                        AddonKind.UPDATE -> "Update v${t.version}"
                        AddonKind.DLC -> "DLC v${t.version}"
                        else -> "${t.name} v${t.version}"
                    }
                }
                notify(tr("Installed: {0}", summary.ifEmpty { tr("Update / DLC") }))
                onInstalled()
            }
            is ExternalInstallResult.TitleMismatch -> {
                notify(tr("This package belongs to another game ({0})", res.foundTitleIds.joinToString()))
            }
            ExternalInstallResult.InvalidPackage -> {
                notify(tr("No valid Update or DLC found in the selected file or folder"))
            }
            ExternalInstallResult.NotEnoughSpace -> {
                notify(tr("Not enough space"))
            }
            is ExternalInstallResult.Error -> {
                notify(tr("Install failed: {0}", res.message))
            }
        }
    }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val expected = pendingExpectedTitleId
        progress = ExternalInstallProgress(0L, 1L, tr("Inspecting archive…"))
        activeJob = scope.launch {
            try {
                val res = ExternalTitleInstaller.installFromZipUri(context, uri, expected) { p ->
                    progress = p
                }
                handleResult(res)
            } catch (_: CancellationException) {
                notify(tr("Installation canceled"))
            } finally {
                progress = null
                activeJob = null
            }
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val expected = pendingExpectedTitleId
        progress = ExternalInstallProgress(0L, 1L, tr("Scanning folder…"))
        activeJob = scope.launch {
            try {
                val res = ExternalTitleInstaller.installFromSafFolder(context, uri, expected) { p ->
                    progress = p
                }
                handleResult(res)
            } catch (_: CancellationException) {
                notify(tr("Installation canceled"))
            } finally {
                progress = null
                activeJob = null
            }
        }
    }

    progress?.let { p ->
        FractalAlertDialog(
            title = { Text(tr("Installing Update / DLC")) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (p.currentTitleName.isNotEmpty()) {
                        Text(p.currentTitleName)
                    }
                    if (p.totalBytes > 1L && p.bytesWritten > 0L) {
                        val frac = (p.bytesWritten.toFloat() / p.totalBytes.toFloat()).coerceIn(0f, 1f)
                        LinearProgressIndicator(progress = { frac }, modifier = Modifier.fillMaxWidth())
                        Text("${p.bytesWritten.formatBytes()} / ${p.totalBytes.formatBytes()}")
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            onDismissRequest = {},
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { activeJob?.cancel() }) {
                    Text(tr("Cancel"))
                }
            },
        )
    }

    return remember {
        AddonInstallActions(
            installZip = { expected ->
                pendingExpectedTitleId = expected
                zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
            },
            installFolder = { expected ->
                pendingExpectedTitleId = expected
                folderPicker.launch(null)
            },
        )
    }
}
