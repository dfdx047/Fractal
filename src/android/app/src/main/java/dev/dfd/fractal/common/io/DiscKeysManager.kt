// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.io

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.nativeinterface.NativeEmulation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object DiscKeysManager {
    const val DISC_KEYS_GIST_URL = "https://gist.github.com/MuTLY/7876de98811aac72b13b31c24c84b5be"
    private const val EXAMPLE_DUMMY_KEY = "541b9889519b27d363cd21604b97c67a"

    sealed class ImportResult {
        data class Success(val keyCount: Int) : ImportResult()
        data class Error(val message: String) : ImportResult()
    }

    fun getDiscKeysFile(context: Context): File {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        return File(baseDir, "keys.txt")
    }

    fun countValidKeysInText(text: String): Int {
        var count = 0
        for (rawLine in text.lineSequence()) {
            val noComment = rawLine.substringBefore('#').substringBefore(';')
            val cleaned = buildString(noComment.length) {
                for (c in noComment) {
                    if (c != ' ' && c != '\t' && c != '-' && c != '_' && c != '\r') append(c)
                }
            }
            if (cleaned.length == 32 && cleaned.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                if (!cleaned.equals(EXAMPLE_DUMMY_KEY, ignoreCase = true)) {
                    count++
                }
            }
        }
        return count
    }

    fun countInstalledKeys(context: Context): Int {
        val file = getDiscKeysFile(context)
        if (!file.exists() || !file.isFile) return 0
        return runCatching { countValidKeysInText(file.readText(Charsets.UTF_8)) }.getOrDefault(0)
    }

    suspend fun importDiscKeys(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                val bytes = stream.readBytes()
                if (bytes.size > 16 * 1024 * 1024) {
                    return@withContext ImportResult.Error(tr("Selected file is too large to be a valid keys.txt"))
                }
                bytes.toString(Charsets.UTF_8)
            } ?: return@withContext ImportResult.Error(tr("Could not read selected file"))

            val keyCount = countValidKeysInText(content)
            if (keyCount <= 0) {
                return@withContext ImportResult.Error(tr("No valid Wii U disc keys found in this file"))
            }

            val dest = getDiscKeysFile(context)
            dest.parentFile?.mkdirs()
            val tmp = File(dest.parentFile, "keys.txt.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (dest.exists()) dest.delete()
            if (!tmp.renameTo(dest)) {
                dest.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }

            runCatching { NativeEmulation.reloadDiscKeys() }
            ImportResult.Success(keyCount)
        } catch (e: Exception) {
            ImportResult.Error(e.message ?: tr("Failed to import keys.txt"))
        }
    }

    fun openDiscKeysGuide(context: Context) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DISC_KEYS_GIST_URL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            Toast.makeText(context, DISC_KEYS_GIST_URL, Toast.LENGTH_LONG).show()
        }
    }
}
