// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.updater

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import dev.dfd.fractal.BuildConfig
import dev.dfd.fractal.MainActivity
import dev.dfd.fractal.R
import dev.dfd.fractal.common.ui.localization.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.coroutineContext

@Serializable
private data class ReleaseAsset(
    val name: String,
    val size: Long = 0,
    @SerialName("browser_download_url") val downloadUrl: String,
)

@Serializable
private data class ReleaseInfo(
    @SerialName("tag_name") val tagName: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<ReleaseAsset> = emptyList(),
)

data class AvailableUpdate(
    val tag: String,
    val title: String,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(val update: AvailableUpdate) : UpdateUiState
    data class Downloading(val update: AvailableUpdate, val downloadedBytes: Long, val totalBytes: Long) : UpdateUiState
    data class ReadyToInstall(val update: AvailableUpdate, val apkFile: File) : UpdateUiState
    data class Error(val message: String, val update: AvailableUpdate? = null) : UpdateUiState
}

object AppUpdater {
    const val EXTRA_OPEN_UPDATE = "dev.dfd.fractal.OPEN_UPDATE"

    private const val REPO_RELEASES_URL = "https://api.github.com/repos/dfdx047/Fractal/releases?per_page=10"
    private const val USER_AGENT = "Fractal-Android/${BuildConfig.VERSION_NAME}"
    private const val CHANNEL_ID = "fractal_updates"
    private const val NOTIFICATION_ID = 4701
    private const val PREFS_NAME = "fractal_updater"
    private const val KEY_LAST_CHECK_MS = "last_check_ms"
    private const val KEY_NOTIFIED_TAG = "notified_tag"
    private const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L

    private val json = Json { ignoreUnknownKeys = true }

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state = _state.asStateFlow()

    private val _dialogVisible = MutableStateFlow(false)
    val dialogVisible = _dialogVisible.asStateFlow()

    fun showDialog() {
        _dialogVisible.value = true
    }

    fun dismissDialog() {
        _dialogVisible.value = false
    }

    /** Background check on app start (throttled to once every 6 hours). Posts an Android notification if newer. */
    suspend fun checkSilentlyIfDue(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val last = prefs.getLong(KEY_LAST_CHECK_MS, 0L)
        if (now - last < CHECK_INTERVAL_MS) return

        val latest = runCatching { fetchLatestRelease() }.getOrNull() ?: return
        prefs.edit().putLong(KEY_LAST_CHECK_MS, now).apply()

        if (isNewerVersion(latest.tag, BuildConfig.VERSION_NAME)) {
            _state.value = UpdateUiState.Available(latest)
            val alreadyNotified = prefs.getString(KEY_NOTIFIED_TAG, null)
            if (alreadyNotified != latest.tag) {
                postUpdateNotification(context, latest)
                prefs.edit().putString(KEY_NOTIFIED_TAG, latest.tag).apply()
            }
        }
    }

    /** Manual check from Settings (always hits GitHub and shows the dialog with the result). */
    suspend fun checkNow(context: Context) {
        _dialogVisible.value = true
        _state.value = UpdateUiState.Checking
        val result = runCatching { fetchLatestRelease() }
        val latest = result.getOrNull()
        if (latest == null) {
            val msg = result.exceptionOrNull()?.message ?: tr("Could not check for updates")
            _state.value = UpdateUiState.Error(msg)
            return
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

        if (isNewerVersion(latest.tag, BuildConfig.VERSION_NAME)) {
            val cached = updateFileFor(context, latest)
            if (cached.exists() && (latest.apkSize <= 0L || cached.length() == latest.apkSize)) {
                _state.value = UpdateUiState.ReadyToInstall(latest, cached)
            } else {
                _state.value = UpdateUiState.Available(latest)
            }
            postUpdateNotification(context, latest)
            prefs.edit().putString(KEY_NOTIFIED_TAG, latest.tag).apply()
        } else {
            _state.value = UpdateUiState.UpToDate
        }
    }

    /** Downloads the APK into app cache and transitions to [UpdateUiState.ReadyToInstall]. */
    suspend fun downloadUpdate(context: Context, update: AvailableUpdate) {
        _state.value = UpdateUiState.Downloading(update, 0L, update.apkSize)
        try {
            val target = withContext(Dispatchers.IO) {
                val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                // Clean old APKs to save storage
                dir.listFiles()?.forEach { old -> if (old.name != update.apkName) old.delete() }
                val part = File(dir, "${update.apkName}.part")
                val dest = File(dir, update.apkName)
                val conn = (URL(update.apkUrl).openConnection() as HttpURLConnection).apply {
                    setRequestProperty("User-Agent", USER_AGENT)
                    instanceFollowRedirects = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                }
                try {
                    if (conn.responseCode !in 200..299) {
                        throw IOException("HTTP ${conn.responseCode}")
                    }
                    val total = conn.contentLengthLong.takeIf { it > 0L } ?: update.apkSize
                    var downloaded = 0L
                    var lastEmit = 0L
                    conn.inputStream.use { input ->
                        part.outputStream().use { output ->
                            val buf = ByteArray(32 * 1024)
                            while (true) {
                                coroutineContext.ensureActive()
                                val read = input.read(buf)
                                if (read < 0) break
                                output.write(buf, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmit >= 120L) {
                                    lastEmit = now
                                    _state.value = UpdateUiState.Downloading(update, downloaded, total)
                                }
                            }
                        }
                    }
                    if (downloaded <= 0L) throw IOException(tr("Downloaded file is empty"))
                    if (dest.exists()) dest.delete()
                    if (!part.renameTo(dest)) {
                        part.copyTo(dest, overwrite = true)
                        part.delete()
                    }
                    dest
                } finally {
                    conn.disconnect()
                }
            }
            _state.value = UpdateUiState.ReadyToInstall(update, target)
            installApk(context, target)
        } catch (e: kotlinx.coroutines.CancellationException) {
            _state.value = UpdateUiState.Available(update)
            throw e
        } catch (e: Exception) {
            _state.value = UpdateUiState.Error(e.message ?: tr("Download failed"), update)
        }
    }

    /** Launches the system installer for [apkFile], requesting unknown-sources permission first if needed. */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(permIntent)
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.updateprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return true
    }

    private fun updateFileFor(context: Context, update: AvailableUpdate): File =
        File(File(context.cacheDir, "updates"), update.apkName)

    private suspend fun fetchLatestRelease(): AvailableUpdate? = withContext(Dispatchers.IO) {
        val conn = (URL(REPO_RELEASES_URL).openConnection() as HttpURLConnection).apply {
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", USER_AGENT)
            connectTimeout = 10_000
            readTimeout = 15_000
        }
        try {
            if (conn.responseCode != 200) throw IOException("HTTP ${conn.responseCode}")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val releases = json.decodeFromString<List<ReleaseInfo>>(body)
                .filter { !it.draft }
                .sortedByDescending { it.publishedAt.orEmpty() }
            val release = releases.firstOrNull { r -> r.assets.any { it.name.endsWith(".apk", ignoreCase = true) } }
                ?: return@withContext null
            val apk = release.assets.firstOrNull {
                it.name.endsWith(".apk", ignoreCase = true) && "debug" !in it.name.lowercase()
            } ?: release.assets.first { it.name.endsWith(".apk", ignoreCase = true) }
            AvailableUpdate(
                tag = release.tagName,
                title = release.name?.takeIf { it.isNotBlank() } ?: release.tagName,
                notes = release.body?.trim().orEmpty(),
                apkName = apk.name,
                apkUrl = apk.downloadUrl,
                apkSize = apk.size,
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun postUpdateNotification(context: Context, update: AvailableUpdate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            tr("App updates"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = tr("Notifies when a new version of Fractal is available")
        }
        manager.createNotificationChannel(channel)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(EXTRA_OPEN_UPDATE, true)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(tr("Update available: {0}", update.title))
            .setContentText(tr("Tap to download and install inside Fractal"))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * Compares release tag (e.g. "v0.3-beta", "v0.2.1") against [currentVersion] (e.g. "0.2-beta" or git hash).
     */
    internal fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val remote = parseVersion(remoteTag) ?: return false
        val current = parseVersion(currentVersion) ?: return false
        val maxLen = maxOf(remote.numbers.size, current.numbers.size)
        for (i in 0 until maxLen) {
            val r = remote.numbers.getOrElse(i) { 0 }
            val c = current.numbers.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        // Same numeric version: stable beats prerelease; different prerelease labels compare lexicographically
        return when {
            !remote.isPrerelease && current.isPrerelease -> true
            remote.isPrerelease && !current.isPrerelease -> false
            remote.isPrerelease && current.isPrerelease -> remote.prereleaseLabel > current.prereleaseLabel
            else -> false
        }
    }

    private data class ParsedVersion(val numbers: List<Int>, val isPrerelease: Boolean, val prereleaseLabel: String)

    private fun parseVersion(raw: String): ParsedVersion? {
        val trimmed = raw.trim().removePrefix("v").removePrefix("V")
        val parts = trimmed.split("-", limit = 2)
        val nums = parts[0].split(".").map { it.toIntOrNull() ?: return null }
        if (nums.isEmpty()) return null
        val pre = parts.getOrNull(1)?.lowercase().orEmpty()
        return ParsedVersion(nums, pre.isNotEmpty(), pre)
    }
}
