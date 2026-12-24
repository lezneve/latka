package app.universal.patch.manager.patcher.util

import app.universal.patch.manager.patcher.util.ApkSizeMap.Part
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApkSizeMapTest {
    private fun zip(entries: Map<String, ByteArray>): File {
        val file = File.createTempFile("map", ".apk").apply { deleteOnExit() }
        ZipOutputStream(file.outputStream()).use { out ->
            entries.forEach { (name, data) ->
                out.putNextEntry(ZipEntry(name))
                out.write(data)
                out.closeEntry()
            }
        }
        return file
    }

    private val apk = mapOf(
        "classes.dex" to ByteArray(100) { it.toByte() },
        "lib/arm64-v8a/a.so" to ByteArray(200) { it.toByte() },
        "res/x.png" to ByteArray(30) { it.toByte() },
        "resources.arsc" to ByteArray(40) { it.toByte() },
        "assets/data" to ByteArray(50) { it.toByte() },
        "AndroidManifest.xml" to ByteArray(10) { it.toByte() },
    )

    @Test
    fun partsAddUpToTheFile() {
        val file = zip(apk)
        val map = ApkSizeMap.of(file)
        assertEquals(file.length(), map.total)
        Part.entries.forEach { assertTrue(map[it] > 0, "$it is empty") }
        assertTrue(map[Part.NATIVE] > map[Part.CODE])
    }

    @Test
    fun splitArchiveSumsItsApks() {
        val base = zip(apk)
        val split = zip(mapOf("lib/arm64-v8a/b.so" to ByteArray(300) { it.toByte() }))
        val archive = zip(mapOf("base.apk" to base.readBytes(), "split_config.arm64_v8a.apk" to split.readBytes()))
        val map = ApkSizeMap.ofSplits(archive, setOf("base.apk", "split_config.arm64_v8a.apk"), base.parentFile!!)
        assertEquals(base.length() + split.length(), map.total)
        assertTrue(map[Part.NATIVE] > ApkSizeMap.of(base)[Part.NATIVE])
    }
}
