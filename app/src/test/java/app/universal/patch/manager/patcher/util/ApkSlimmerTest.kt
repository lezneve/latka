package app.universal.patch.manager.patcher.util

import com.reandroid.arsc.chunk.TableBlock
import java.io.ByteArrayInputStream
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkSlimmerTest {
    private fun table(): ByteArray {
        val table = TableBlock()
        val pkg = table.newPackage(0x7f, "test.app")
        fun put(qualifier: String, name: String, value: String) {
            pkg.getOrCreate(qualifier, "string", name).setDataAsString(value)
        }
        put("", "hello", "Hello")
        put("-uk", "hello", "Привіт")
        put("-de-rAT", "hello", "Servus")
        put("-he", "hello", "שלום")
        put("", "shared", "OK")
        put("-fr", "shared", "OK")
        put("-fr", "only_french", "Bonjour")
        table.refresh()
        return table.bytes
    }

    private fun load(bytes: ByteArray) = TableBlock.load(ByteArrayInputStream(bytes))

    private fun TableBlock.text(qualifier: String, name: String) =
        pickOne().getEntry(qualifier, "string", name)?.dataAsString

    @Test
    fun keepsDefaultAndWantedLanguages() {
        val original = table()
        val stripped = load(ArscLocaleStripper.strip(original, setOf("uk", "iw"))!!)
        assertEquals("Hello", stripped.text("", "hello"))
        assertEquals("Привіт", stripped.text("-uk", "hello"))
        assertEquals("שלום", stripped.text("-he", "hello"))
        assertEquals("OK", stripped.text("", "shared"))
        assertNull(stripped.text("-de-rAT", "hello"))
        assertNull(stripped.text("-fr", "shared"))
        val strings = stripped.tableStringPool.let { pool -> (0 until pool.size()).map { pool[it].get() } }
        assertTrue(strings.none { it == "Servus" || it == "Bonjour" })
    }

    @Test
    fun leavesATableWithNothingToDrop() {
        assertNull(ArscLocaleStripper.strip(table(), setOf("uk", "de", "he", "fr")))
    }

    @Test
    fun rewritesTheApk() {
        val apk = File.createTempFile("slim-test", ".apk")
        try {
            ZipOutputStream(apk.outputStream()).use { zip ->
                fun stored(name: String, data: ByteArray) {
                    zip.putNextEntry(ZipEntry(name).apply {
                        method = ZipEntry.STORED
                        size = data.size.toLong()
                        crc = CRC32().apply { update(data) }.value
                    })
                    zip.write(data)
                    zip.closeEntry()
                }
                stored("resources.arsc", table())
                stored("lib/arm64-v8a/a.so", ByteArray(100_000) { 1 })
                stored("lib/x86/a.so", ByteArray(100_000) { 2 })
                stored("classes.dex", ByteArray(10) { 3 })
            }
            val result = ApkSlimmer.slim(apk, listOf("arm64-v8a"), setOf("uk"))!!
            assertTrue(result.after < result.before)
            ZipFile(apk).use { zip ->
                assertEquals(
                    listOf("resources.arsc", "lib/arm64-v8a/a.so", "classes.dex"),
                    zip.entries().asSequence().map { it.name }.toList()
                )
                val bytes = zip.getInputStream(zip.getEntry("resources.arsc")).readBytes()
                assertEquals("Привіт", load(bytes).text("-uk", "hello"))
            }
        } finally {
            apk.delete()
        }
    }
}
