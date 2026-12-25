package com.mochyy.mochymusic.modules.skin

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SkinArchiveTest {
    @get:Rule val folder = TemporaryFolder()
    private fun zip(name: String, data: ByteArray) = ByteArrayOutputStream().apply {
        ZipOutputStream(this).use {
            it.putNextEntry(ZipEntry(name))
            it.write(data)
            it.closeEntry()
        }
    }.toByteArray()

    @Test fun failedInstallRetainsPreviousAssets() {
        val dir = folder.newFolder("theme")
        val previous = File(dir, "old")
        previous.writeText("original")
        val good = zip("ok.png", byteArrayOf(1))
        for (bad in listOf(byteArrayOf(1), good.copyOf(34), zip("../outside", byteArrayOf(1)),
            zip("empty", byteArrayOf()), zip("large", ByteArray(2_000_000)), zip("invalid", byteArrayOf(1)))) {
            assertTrue(runCatching {
                SkinArchive.install(dir, bad.inputStream(), "", { true }) { require(it.name != "invalid") }
            }.isFailure)
            assertEquals("original", previous.readText())
            assertFalse(File(dir.parentFile, "outside").exists())
        }
        SkinArchive.install(dir, good.inputStream(), "", { true }) {}
        assertFalse(previous.exists())
        assertArrayEquals(byteArrayOf(1), File(dir, "ok.png").readBytes())
    }
}
