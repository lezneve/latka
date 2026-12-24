package app.universal.patch.manager.patcher.util

import app.universal.patch.manager.patcher.runtime.RuntimeDevice
import app.universal.patch.manager.patcher.runtime.RuntimeLog as Log
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.zip.ZipFile

/**
 * Removes from a patched APK what this phone never loads: native libraries for other processors
 * and translations for other languages. It runs before signing.
 */
object ApkSlimmer {
    private const val TAG = "ApkSlimmer"
    private const val TABLE = "resources.arsc"

    class Result(val before: Long, val after: Long)

    /** Returns null when nothing was removed. The APK is only replaced by a complete rewrite. */
    fun slim(
        apk: File,
        abis: List<String> = RuntimeDevice.supportedAbis,
        languages: Set<String> = userLanguages(),
        checkCancelled: () -> Unit = {}
    ): Result? {
        val before = apk.length()
        val keptAbi: String?
        val table: ByteArray?
        ZipFile(apk).use { zip ->
            val present = zip.entries().asSequence().mapNotNull { abiOf(it.name) }.toSet()
            keptAbi = if (present.size > 1) abis.firstOrNull { it in present } else null
            table = zip.getEntry(TABLE)?.let { entry ->
                zip.getInputStream(entry).use { it.readBytes() }
            }?.let { ArscLocaleStripper.strip(it, languages) }
        }
        if (keptAbi == null && table == null) return null

        val output = File.createTempFile("slim-", ".apk", apk.absoluteFile.parentFile)
        try {
            NativeLibRawCopy.rewrite(
                apk, output,
                keep = { name -> keptAbi == null || abiOf(name).let { it == null || it == keptAbi } },
                checkCancelled = checkCancelled,
                replaceStored = table?.let { mapOf(TABLE to it) }.orEmpty()
            )
            Files.move(output.toPath(), apk.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } finally {
            output.delete()
        }
        Log.i(TAG, "Slimmed ${before} -> ${apk.length()} bytes, abi=${keptAbi ?: "unchanged"}")
        return Result(before, apk.length())
    }

    /** The phone's languages and English, the usual language of an app's fallbacks. */
    private fun userLanguages(): Set<String> =
        (RuntimeDevice.locales + Locale.getDefault()).mapTo(mutableSetOf("en")) { it.language }

    private fun abiOf(name: String): String? {
        if (!name.startsWith("lib/")) return null
        val slash = name.indexOf('/', startIndex = 4)
        return if (slash == -1) null else name.substring(4, slash)
    }
}
