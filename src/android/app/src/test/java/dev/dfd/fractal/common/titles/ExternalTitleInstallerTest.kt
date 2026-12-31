// SPDX-License-Identifier: MPL-2.0
// Copyright (c) 2026 DFD (dfdx047)

package dev.dfd.fractal.common.titles

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExternalTitleInstallerTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private fun metaXml(titleIdHex: String, version: Int, name: String) = """
        <?xml version="1.0" encoding="utf-8"?>
        <menu type="complex" access="777">
          <title_id type="hexBinary" length="8">$titleIdHex</title_id>
          <title_version type="unsignedInt" length="2">$version</title_version>
          <longname_en type="string" length="512">$name</longname_en>
        </menu>
    """.trimIndent()

    private fun buildZip(entries: Map<String, ByteArray>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            for ((path, data) in entries) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(data)
                zos.closeEntry()
            }
        }
        return baos.toByteArray()
    }

    @Test
    fun `parses meta xml for update and dlc and matches base title id`() {
        val update = ExternalTitleInstaller.parseMetaXml(metaXml("0005000E1010EC00", 64, "MARIO KART 8"))
        assertNotNull(update)
        assertEquals(AddonKind.UPDATE, update!!.kind)
        assertEquals(64, update.version)
        assertEquals("usr/title/0005000e/1010ec00", update.mlcRelativePath())
        assertTrue(update.matchesBaseTitle(0x000500001010EC00L))
        assertFalse(update.matchesBaseTitle(0x00050000101C9400L))

        val dlc = ExternalTitleInstaller.parseMetaXml(metaXml("0005000c1010ec00", 80, "MK8 DLC"))
        assertNotNull(dlc)
        assertEquals(AddonKind.DLC, dlc!!.kind)
        assertEquals("usr/title/0005000c/1010ec00", dlc.mlcRelativePath())
        assertTrue(dlc.matchesBaseTitle(0x000500001010EC00L))
    }

    @Test
    fun `installs combined update and dlc without code folder from zip stream`() = runBlocking {
        val zipBytes = buildZip(
            mapOf(
                "update_0005000e10101d00_v64/meta/meta.xml" to metaXml("0005000e10101d00", 64, "NSMBU Update").toByteArray(),
                "update_0005000e10101d00_v64/code/red-pro2.rpx" to byteArrayOf(1, 2, 3, 4),
                "update_0005000e10101d00_v64/content/patch.bin" to byteArrayOf(5, 6),
                // DLC legitimately has NO code/ folder
                "dlc_0005000c10101d00_v16/meta/meta.xml" to metaXml("0005000c10101d00", 16, "New Super Luigi U").toByteArray(),
                "dlc_0005000c10101d00_v16/content/0010/luigi.szs" to byteArrayOf(9, 8, 7),
            )
        )
        val mlcRoot = tmp.newFolder("mlc01")
        val registered = mutableListOf<String>()

        val result = ExternalTitleInstaller.installFromZipStream(
            openStream = { ByteArrayInputStream(zipBytes) },
            mlcRoot = mlcRoot,
            expectedBaseTitleId = 0x0005000010101d00L,
            registerInstalledPath = { registered += it },
        )

        assertTrue(result is ExternalInstallResult.Success)
        val installed = (result as ExternalInstallResult.Success).installedTitles
        assertEquals(2, installed.size)
        assertEquals(2, registered.size)
        assertTrue(File(mlcRoot, "usr/title/0005000e/10101d00/code/red-pro2.rpx").isFile)
        assertTrue(File(mlcRoot, "usr/title/0005000c/10101d00/content/0010/luigi.szs").isFile)
        assertFalse(File(mlcRoot, "usr/title/0005000c/10101d00/code").exists())
    }

    @Test
    fun `rejects zip belonging to a different game`() = runBlocking {
        val zipBytes = buildZip(
            mapOf(
                "meta/meta.xml" to metaXml("0005000c1010ec00", 80, "MK8 DLC").toByteArray(),
                "content/course.szs" to byteArrayOf(1, 2),
            )
        )
        val mlcRoot = tmp.newFolder("mlc01_mismatch")
        val result = ExternalTitleInstaller.installFromZipStream(
            openStream = { ByteArrayInputStream(zipBytes) },
            mlcRoot = mlcRoot,
            expectedBaseTitleId = 0x0005000010101d00L, // NSMBU != MK8
            registerInstalledPath = {},
        )
        assertTrue(result is ExternalInstallResult.TitleMismatch)
        assertFalse(File(mlcRoot, "usr/title/0005000c/1010ec00").exists())
    }

    @Test
    fun `prefers code app_xml 0005000E title id over meta_xml 00050000 for Wii U updates`() = runBlocking {
        val appXml = """<?xml version="1.0" encoding="utf-8"?><app><title_id type="hexBinary" length="8">0005000E1010EC00</title_id></app>"""
        val zipBytes = buildZip(
            mapOf(
                "meta/meta.xml" to metaXml("000500001010EC00", 64, "MARIO KART 8").toByteArray(),
                "code/app.xml" to appXml.toByteArray(),
                "code/Turbo.rpx" to byteArrayOf(9, 8, 7),
                "content/patch.bin" to byteArrayOf(1, 2, 3),
            )
        )
        val mlcRoot = tmp.newFolder("mlc01_update_appxml")
        val result = ExternalTitleInstaller.installFromZipStream(
            openStream = { ByteArrayInputStream(zipBytes) },
            mlcRoot = mlcRoot,
            expectedBaseTitleId = 0x000500001010ec00L,
            registerInstalledPath = {},
        )
        assertTrue(result is ExternalInstallResult.Success)
        val installed = (result as ExternalInstallResult.Success).installedTitles.single()
        assertEquals(AddonKind.UPDATE, installed.kind)
        assertEquals("0005000e1010ec00", installed.titleIdHex)
        assertTrue(File(mlcRoot, "usr/title/0005000e/1010ec00/code/Turbo.rpx").isFile)
        assertFalse(File(mlcRoot, "usr/title/00050000/1010ec00").exists())
    }
}
