// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.common.titles

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import dev.dfd.fractal.common.android.contentresolver.DocumentEntry
import dev.dfd.fractal.common.android.contentresolver.walkDocumentTree
import dev.dfd.fractal.common.io.copyInputStreamToFile
import dev.dfd.fractal.common.string.urlDecode
import dev.dfd.fractal.nativeinterface.NativeActiveSettings
import dev.dfd.fractal.nativeinterface.NativeGameTitles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.file.Path
import java.util.Locale
import java.util.zip.ZipInputStream
import kotlin.io.path.Path
import kotlin.io.path.createDirectories

enum class AddonKind {
    BASE,
    UPDATE,
    DLC,
    OTHER,
}

data class ParsedMetaTitle(
    val titleId: Long,
    val version: Int,
    val name: String,
) {
    val titleIdHex: String get() = "%016x".format(Locale.ROOT, titleId)
    val highHex: String get() = titleIdHex.substring(0, 8)
    val lowHex: String get() = titleIdHex.substring(8, 16)
    val kind: AddonKind
        get() = when (highHex) {
            "00050000" -> AddonKind.BASE
            "0005000e" -> AddonKind.UPDATE
            "0005000c" -> AddonKind.DLC
            else -> AddonKind.OTHER
        }

    fun matchesBaseTitle(expectedBaseTitleId: Long): Boolean {
        val expectedLow = expectedBaseTitleId and 0xFFFFFFFFL
        val actualLow = titleId and 0xFFFFFFFFL
        return expectedLow == actualLow
    }

    fun mlcRelativePath(): String = "usr/title/$highHex/$lowHex"
}

sealed class ExternalInstallResult {
    data class Success(val installedTitles: List<ParsedMetaTitle>) : ExternalInstallResult()
    data class TitleMismatch(val foundTitleIds: List<String>, val expectedBaseTitleId: Long) : ExternalInstallResult()
    data object InvalidPackage : ExternalInstallResult()
    data object NotEnoughSpace : ExternalInstallResult()
    data class Error(val message: String) : ExternalInstallResult()
}

data class ExternalInstallProgress(
    val bytesWritten: Long,
    val totalBytes: Long,
    val currentTitleName: String = "",
)

object ExternalTitleInstaller {
    private val TITLE_ID_REGEX = Regex("""<title_id[^>]*>\s*([0-9a-fA-F]{16})\s*</title_id>""")
    private val TITLE_VER_REGEX = Regex("""<title_version[^>]*>\s*(\d+)\s*</title_version>""")
    private val LONGNAME_EN_REGEX = Regex("""<longname_en[^>]*>([^<]+)</longname_en>""")
    private val SHORTNAME_EN_REGEX = Regex("""<shortname_en[^>]*>([^<]+)</shortname_en>""")

    fun parseAppXmlTitleId(xml: String): Long? {
        val idHex = TITLE_ID_REGEX.find(xml)?.groupValues?.get(1) ?: return null
        return idHex.toULongOrNull(16)?.toLong()
    }

    fun parseMetaXml(xml: String, appXml: String? = null): ParsedMetaTitle? {
        val idHex = TITLE_ID_REGEX.find(xml)?.groupValues?.get(1) ?: return null
        val metaTitleId = idHex.toULongOrNull(16)?.toLong() ?: return null
        // Wii U Updates keep the base TitleId (00050000...) in meta/meta.xml and store the authoritative
        // update TitleId (0005000E...) in code/app.xml. Prefer code/app.xml whenever present!
        val titleId = appXml?.let { parseAppXmlTitleId(it) } ?: metaTitleId
        val version = TITLE_VER_REGEX.find(xml)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val rawName = LONGNAME_EN_REGEX.find(xml)?.groupValues?.get(1)
            ?: SHORTNAME_EN_REGEX.find(xml)?.groupValues?.get(1)
            ?: idHex
        return ParsedMetaTitle(
            titleId = titleId,
            version = version,
            name = rawName.replace('\n', ' ').trim(),
        )
    }

    private fun normalizeZipEntryName(raw: String): String? {
        val norm = raw.replace('\\', '/').trimStart('/')
        if (norm.isEmpty() || norm.contains("..")) return null
        return norm
    }

    /**
     * Pure streaming installer from a ZIP [InputStream] provider (used both on Android SAF URIs and in JVM unit tests).
     * Supports single Update/DLC zips as well as multi-title zips containing Update + DLC in separate subdirectories.
     */
    suspend fun installFromZipStream(
        openStream: () -> InputStream?,
        mlcRoot: File,
        expectedBaseTitleId: Long? = null,
        registerInstalledPath: (String) -> Unit = { NativeGameTitles.addTitleFromPath(it) },
        onProgress: (ExternalInstallProgress) -> Unit = {},
    ): ExternalInstallResult = withContext(Dispatchers.IO) {
        data class DiscoveredRoot(val prefix: String, val meta: ParsedMetaTitle)

        // Pass 1: discover every meta/meta.xml (and optional code/app.xml) inside the archive + measure uncompressed size
        val metaXmlByPrefix = LinkedHashMap<String, String>()
        val appXmlByPrefix = HashMap<String, String>()
        var totalUncompressed = 0L
        try {
            val stream = openStream() ?: return@withContext ExternalInstallResult.InvalidPackage
            stream.use { raw ->
                ZipInputStream(BufferedInputStream(raw, 65536)).use { zis ->
                    while (true) {
                        yield()
                        val entry = zis.nextEntry ?: break
                        val name = normalizeZipEntryName(entry.name) ?: continue
                        if (!entry.isDirectory) {
                            if (entry.size > 0) totalUncompressed += entry.size
                            if (name.endsWith("/meta/meta.xml", ignoreCase = true) || name.equals("meta/meta.xml", ignoreCase = true)) {
                                val prefix = if (name.equals("meta/meta.xml", ignoreCase = true)) ""
                                else name.substring(0, name.length - "meta/meta.xml".length)
                                if (prefix !in metaXmlByPrefix) {
                                    metaXmlByPrefix[prefix] = zis.readBytes().toString(Charsets.UTF_8)
                                }
                            } else if (name.endsWith("/code/app.xml", ignoreCase = true) || name.equals("code/app.xml", ignoreCase = true)) {
                                val prefix = if (name.equals("code/app.xml", ignoreCase = true)) ""
                                else name.substring(0, name.length - "code/app.xml".length)
                                if (prefix !in appXmlByPrefix) {
                                    appXmlByPrefix[prefix] = zis.readBytes().toString(Charsets.UTF_8)
                                }
                            }
                        }
                        zis.closeEntry()
                    }
                }
            }
        } catch (e: Exception) {
            return@withContext ExternalInstallResult.Error(e.message ?: "Failed reading zip")
        }

        val roots = metaXmlByPrefix.mapNotNull { (prefix, metaXml) ->
            parseMetaXml(metaXml, appXmlByPrefix[prefix])?.let { DiscoveredRoot(prefix, it) }
        }
        if (roots.isEmpty()) return@withContext ExternalInstallResult.InvalidPackage

        if (expectedBaseTitleId != null) {
            val mismatch = roots.any { !it.meta.matchesBaseTitle(expectedBaseTitleId) }
            if (mismatch) {
                return@withContext ExternalInstallResult.TitleMismatch(
                    foundTitleIds = roots.map { it.meta.titleIdHex },
                    expectedBaseTitleId = expectedBaseTitleId,
                )
            }
        }

        mlcRoot.mkdirs()
        if (totalUncompressed > 0 && totalUncompressed + 16L * 1024 * 1024 > mlcRoot.usableSpace) {
            return@withContext ExternalInstallResult.NotEnoughSpace
        }

        // Prepare staging directories so existing installs stay intact on error/cancel
        val targets = roots.associateWith { File(mlcRoot, it.meta.mlcRelativePath()) }
        val stagings = roots.associateWith { root ->
            val t = targets.getValue(root)
            File(t.parentFile, "${t.name}.staging").apply {
                deleteRecursively()
                mkdirs()
            }
        }

        // Pass 2: stream files directly to disk (constant 64 KB buffer, zero RAM spike)
        var bytesWritten = 0L
        val buffer = ByteArray(65536)
        try {
            val stream = openStream() ?: return@withContext ExternalInstallResult.InvalidPackage
            stream.use { raw ->
                ZipInputStream(BufferedInputStream(raw, 65536)).use { zis ->
                    while (true) {
                        yield()
                        val entry = zis.nextEntry ?: break
                        val name = normalizeZipEntryName(entry.name) ?: continue
                        val matched = roots.firstOrNull { root ->
                            root.prefix.isEmpty() || name.startsWith(root.prefix)
                        }
                        if (matched != null) {
                            val rel = name.substring(matched.prefix.length).trimStart('/')
                            val topDir = rel.substringBefore('/').lowercase(Locale.ROOT)
                            if (topDir == "meta" || topDir == "content" || topDir == "code") {
                                val outFile = File(stagings.getValue(matched), rel)
                                if (entry.isDirectory) {
                                    outFile.mkdirs()
                                } else {
                                    outFile.parentFile?.mkdirs()
                                    FileOutputStream(outFile).use { fos ->
                                        while (true) {
                                            val n = zis.read(buffer)
                                            if (n <= 0) break
                                            fos.write(buffer, 0, n)
                                            bytesWritten += n
                                        }
                                    }
                                    onProgress(ExternalInstallProgress(bytesWritten, maxOf(totalUncompressed, bytesWritten, 1L), matched.meta.name))
                                }
                            }
                        }
                        zis.closeEntry()
                    }
                }
            }

            // Atomically swap staging -> final MLC target
            for (root in roots) {
                val target = targets.getValue(root)
                val staging = stagings.getValue(root)
                val backup = File(target.parentFile, "${target.name}.backup")
                backup.deleteRecursively()
                if (target.exists() && !target.renameTo(backup)) {
                    target.deleteRecursively()
                }
                if (!staging.renameTo(target)) {
                    if (backup.exists()) backup.renameTo(target)
                    throw IllegalStateException("Failed to move staged title to ${target.path}")
                }
                backup.deleteRecursively()
                registerInstalledPath(target.absolutePath)
            }

            ExternalInstallResult.Success(roots.map { it.meta })
        } catch (e: Exception) {
            stagings.values.forEach { it.deleteRecursively() }
            ExternalInstallResult.Error(e.message ?: "Failed extracting zip")
        }
    }

    suspend fun installFromZipUri(
        context: Context,
        zipUri: Uri,
        expectedBaseTitleId: Long? = null,
        onProgress: (ExternalInstallProgress) -> Unit = {},
    ): ExternalInstallResult {
        val mlcRoot = File(NativeActiveSettings.getMLCPath())
        val result = installFromZipStream(
            openStream = { context.contentResolver.openInputStream(zipUri) },
            mlcRoot = mlcRoot,
            expectedBaseTitleId = expectedBaseTitleId,
            onProgress = onProgress,
        )
        if (result is ExternalInstallResult.Success) {
            NativeGameTitles.refreshCafeTitleList()
            NativeGameTitles.reloadGameTitles()
        }
        return result
    }

    /**
     * Installs an Update or DLC from a SAF directory (either Loadiine meta/+content/[+code/] OR encrypted NUS/WUP title.tmd + *.app).
     */
    suspend fun installFromSafFolder(
        context: Context,
        treeUri: Uri,
        expectedBaseTitleId: Long? = null,
        onProgress: (ExternalInstallProgress) -> Unit = {},
    ): ExternalInstallResult = withContext(Dispatchers.IO) {
        val rootDoc = DocumentFile.fromTreeUri(context, treeUri)
            ?: return@withContext ExternalInstallResult.InvalidPackage
        val mlcRoot = File(NativeActiveSettings.getMLCPath())
        val cr = context.contentResolver

        // Case A: Encrypted NUS/WUP folder (title.tmd + title.tik + *.app)
        val tmdDoc = rootDoc.findFile("title.tmd")
        if (tmdDoc != null && tmdDoc.isFile) {
            val stagingNus = File(mlcRoot, "tmp_nus_install")
            stagingNus.deleteRecursively()
            stagingNus.mkdirs()
            try {
                val files = rootDoc.listFiles().filter { it.isFile }
                val total = files.sumOf { it.length() }.coerceAtLeast(1L)
                var copied = 0L
                val buf = ByteArray(65536)
                for (doc in files) {
                    yield()
                    val name = doc.name ?: continue
                    cr.openInputStream(doc.uri)?.use { input ->
                        copyInputStreamToFile(input, File(stagingNus, name).toPath(), buf)
                        copied += doc.length()
                        onProgress(ExternalInstallProgress(copied, total, name))
                    }
                }
                val installedPath = NativeGameTitles.installNusTitleFromFolder(
                    stagingNus.absolutePath,
                    expectedBaseTitleId ?: 0L,
                )
                stagingNus.deleteRecursively()
                if (installedPath.isNullOrEmpty()) {
                    return@withContext ExternalInstallResult.Error("Failed to decrypt/install NUS package (check title.tik/keys.txt and TitleId)")
                }
                val metaFile = File(installedPath, "meta/meta.xml")
                val parsed = if (metaFile.isFile) parseMetaXml(metaFile.readText()) else null
                NativeGameTitles.refreshCafeTitleList()
                NativeGameTitles.reloadGameTitles()
                return@withContext ExternalInstallResult.Success(listOfNotNull(parsed))
            } catch (e: Exception) {
                stagingNus.deleteRecursively()
                return@withContext ExternalInstallResult.Error(e.message ?: "NUS install error")
            }
        }

        // Case B: Loadiine folder (meta/meta.xml + content/ + optional code/)
        val metaDir = rootDoc.findFile("meta") ?: return@withContext ExternalInstallResult.InvalidPackage
        val metaXmlDoc = metaDir.findFile("meta.xml") ?: return@withContext ExternalInstallResult.InvalidPackage
        val xml = cr.openInputStream(metaXmlDoc.uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
            ?: return@withContext ExternalInstallResult.InvalidPackage
        val appXmlDoc = rootDoc.findFile("code")?.findFile("app.xml")
        val appXml = appXmlDoc?.let { cr.openInputStream(it.uri)?.use { s -> s.readBytes().toString(Charsets.UTF_8) } }
        val parsed = parseMetaXml(xml, appXml) ?: return@withContext ExternalInstallResult.InvalidPackage

        if (expectedBaseTitleId != null && !parsed.matchesBaseTitle(expectedBaseTitleId)) {
            return@withContext ExternalInstallResult.TitleMismatch(listOf(parsed.titleIdHex), expectedBaseTitleId)
        }

        val targetDir = File(mlcRoot, parsed.mlcRelativePath())
        val stagingDir = File(targetDir.parentFile, "${targetDir.name}.staging")
        stagingDir.deleteRecursively()
        stagingDir.mkdirs()

        try {
            val baseLen = treeUri.toString().length
            val toCopy = ArrayList<Pair<Uri, Path>>()
            var totalBytes = 0L
            for (sub in arrayOf("meta", "content", "code")) {
                val subDoc = rootDoc.findFile(sub) ?: continue // code/ is legitimately absent on DLCs!
                Path(stagingDir.absolutePath, sub).createDirectories()
                cr.walkDocumentTree(subDoc.uri) { entry ->
                    when (entry) {
                        is DocumentEntry.Directory -> {
                            val rel = entry.uri.toString().substring(baseLen).urlDecode().trimStart('/')
                            Path(stagingDir.absolutePath, rel).createDirectories()
                        }
                        is DocumentEntry.File -> {
                            val rel = entry.uri.toString().substring(baseLen).urlDecode().trimStart('/')
                            val dst = Path(stagingDir.absolutePath, rel)
                            totalBytes += entry.size
                            toCopy += entry.uri to dst
                        }
                    }
                }
            }
            if (totalBytes + 16L * 1024 * 1024 > mlcRoot.usableSpace) {
                stagingDir.deleteRecursively()
                return@withContext ExternalInstallResult.NotEnoughSpace
            }
            var written = 0L
            val buf = ByteArray(65536)
            for ((uri, dst) in toCopy) {
                yield()
                dst.parent?.createDirectories()
                cr.openInputStream(uri)?.use { input ->
                    copyInputStreamToFile(input, dst, buf)
                    written += dst.toFile().length()
                    onProgress(ExternalInstallProgress(written, maxOf(totalBytes, written, 1L), parsed.name))
                }
            }
            val backup = File(targetDir.parentFile, "${targetDir.name}.backup")
            backup.deleteRecursively()
            if (targetDir.exists()) targetDir.renameTo(backup)
            if (!stagingDir.renameTo(targetDir)) {
                if (backup.exists()) backup.renameTo(targetDir)
                throw IllegalStateException("Failed moving staged folder")
            }
            backup.deleteRecursively()
            NativeGameTitles.addTitleFromPath(targetDir.absolutePath)
            NativeGameTitles.refreshCafeTitleList()
            NativeGameTitles.reloadGameTitles()
            ExternalInstallResult.Success(listOf(parsed))
        } catch (e: Exception) {
            stagingDir.deleteRecursively()
            ExternalInstallResult.Error(e.message ?: "Folder install failed")
        }
    }
}
