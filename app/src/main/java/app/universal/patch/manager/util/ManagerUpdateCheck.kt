package app.universal.patch.manager.util

import java.io.File
import java.security.MessageDigest

/** Compares the dotted numbers of two versions; anything after them, such as a build suffix, is ignored. */
internal fun isNewerManagerVersion(candidate: String, installed: String): Boolean {
    fun parts(version: String) = version.trim().removePrefix("v").substringBefore('-')
        .split('.').map { it.toIntOrNull() ?: 0 }
    val new = parts(candidate)
    val old = parts(installed)
    for (i in 0 until maxOf(new.size, old.size)) {
        val difference = new.getOrElse(i) { 0 }.compareTo(old.getOrElse(i) { 0 })
        if (difference != 0) return difference > 0
    }
    return false
}

/** True only when [file] has the GitHub asset [digest], written as `sha256:<hex>`. */
internal fun matchesSha256Digest(file: File, digest: String?): Boolean {
    if (digest == null || !digest.startsWith("sha256:")) return false
    val sha = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(1 shl 16)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            sha.update(buffer, 0, read)
        }
    }
    return sha.digest().joinToString("") { "%02x".format(it) }.equals(digest.removePrefix("sha256:"), true)
}
