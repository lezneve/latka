package app.universal.patch.manager.patcher.util

import java.io.File
import java.util.zip.ZipFile

/** What takes the space inside an APK, measured as stored (compressed) bytes. */
data class ApkSizeMap(val bytes: Map<Part, Long>) {
    enum class Part { CODE, NATIVE, RESOURCES, ASSETS, OTHER }

    val total: Long get() = bytes.values.sum()

    operator fun get(part: Part): Long = bytes[part] ?: 0L

    companion object {
        /** A plain APK. Zip headers and signatures count as OTHER, so the parts add up to the file. */
        fun of(apk: File): ApkSizeMap {
            val bytes = Part.entries.associateWithTo(mutableMapOf()) { 0L }
            ZipFile(apk).use { zip ->
                zip.entries().asSequence().forEach { entry ->
                    val part = partOf(entry.name)
                    bytes[part] = bytes.getValue(part) + entry.compressedSize.coerceAtLeast(0L)
                }
            }
            val counted = bytes.values.sum()
            bytes[Part.OTHER] = (bytes.getValue(Part.OTHER) + apk.length() - counted).coerceAtLeast(0L)
            return ApkSizeMap(bytes)
        }

        /** A split archive: the sum of its APKs, each unpacked to [workspace] in turn. */
        fun ofSplits(archive: File, names: Set<String>, workspace: File): ApkSizeMap {
            require(names.isNotEmpty()) { "No APKs in the archive" }
            val part = File.createTempFile("size-", ".apk", workspace)
            try {
                ZipFile(archive).use { zip ->
                    return names.map { name ->
                        val entry = requireNotNull(zip.getEntry(name)) { "Missing $name" }
                        zip.getInputStream(entry).use { input ->
                            part.outputStream().use { input.copyTo(it) }
                        }
                        of(part)
                    }.reduce { sum, next ->
                        ApkSizeMap(Part.entries.associateWith { sum[it] + next[it] })
                    }
                }
            } finally {
                part.delete()
            }
        }

        private fun partOf(name: String): Part = when {
            !name.contains('/') && name.endsWith(".dex") -> Part.CODE
            name.startsWith("lib/") -> Part.NATIVE
            name == "resources.arsc" || name.startsWith("res/") -> Part.RESOURCES
            name.startsWith("assets/") -> Part.ASSETS
            else -> Part.OTHER
        }
    }
}
