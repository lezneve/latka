package app.universal.patch.manager.domain.repository

import android.content.pm.PackageManager
import android.os.Build
import app.universal.patch.manager.domain.batch.verifiedBatchSigner
import app.universal.patch.manager.domain.installer.packageInfoIsCompleteSingleApk
import app.universal.patch.manager.domain.installer.withInstallApkFiles
import app.universal.patch.manager.patcher.split.SplitApkPreparer
import app.universal.patch.manager.patcher.split.SplitManifestInspector
import app.universal.patch.manager.ui.model.SelectedApp
import app.universal.patch.manager.util.PM
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import java.io.File
import java.security.MessageDigest
import java.util.zip.ZipFile
import kotlinx.coroutines.*

internal data class VerifiedOriginal(val local: SelectedApp.Local, val confirm: String?)

@Suppress("DEPRECATION")
private fun installedSigner(pm: PM, name: String): String? {
    val signature = if (Build.VERSION.SDK_INT >= 28) {
        pm.getPackageInfo(name, PackageManager.GET_SIGNING_CERTIFICATES)?.signingInfo?.apkContentsSigners
    } else pm.getPackageInfo(name, PackageManager.GET_SIGNATURES)?.signatures
    val cert = signature?.singleOrNull() ?: return null
    return MessageDigest.getInstance("SHA-256").digest(cert.toByteArray()).joinToString("") { "%02x".format(it) }
}

internal suspend fun verifyOriginal(pm: PM, file: File, target: AutoApk) =
    withInstallApkFiles(file, pm.application.cacheDir) { parts ->
        val info = requireNotNull(pm.getPackageInfo(parts.first()))
        require(info.packageName == target.name && info.versionName == target.version)
        if (parts.size == 1) require(packageInfoIsCompleteSingleApk(info))
        if (SplitApkPreparer.isSplitArchive(file)) {
            ZipFile(file).use { zip ->
                require(zip.entries().asSequence().count { it.name.endsWith(".apk", true) } == parts.size)
            }
        } else require(file.extension == "apk")
        val code = pm.getVersionCode(info)
        val confirm = checkOriginal(parts, target, code, Build.VERSION.SDK_INT, installedSigner(pm, target.name))
        VerifiedOriginal(SelectedApp.Local(target.name, requireNotNull(target.version), file,
            temporary = true, versionCode = code), confirm)
    }

internal suspend fun checkOriginal(
    parts: List<File>, target: AutoApk, code: Long, sdk: Int, installed: String?
): String? {
    val context = currentCoroutineContext()
    val base = SplitManifestInspector.fileOrder(parts, context::ensureActive).first()
    val signers = parts.map { part ->
        context.ensureActive()
        val signer = requireNotNull(verifiedBatchSigner(part, sdk))
        ZipFile(part).use { zip ->
            val manifest = zip.getInputStream(zip.getEntry("AndroidManifest.xml")).use { AndroidManifestBlock.load(it) }
            require(manifest.packageName == target.name && manifest.versionCode == code.toInt())
            if (part.name == base) require(manifest.versionName == target.version)
        }
        signer
    }
    val signer = signers.distinct().single()
    val matching = target.targets.filter { it.packageName == target.name &&
        (it.versions.isNullOrEmpty() || target.version in it.versions) }
    require(matching.isNotEmpty())
    val builds = matching.filter { it.versionCodes?.get(target.version)?.contains(code) != false }
    require(builds.isNotEmpty())
    require(matching.none { it.certificateSha256?.isEmpty() == true })
    val pins = builds.mapNotNull { it.certificateSha256?.takeIf { pins -> pins.isNotEmpty() } }
    if (matching.any { !it.certificateSha256.isNullOrEmpty() }) {
        require(pins.isNotEmpty() && pins.all { signer in it })
        return null
    }
    return signer.takeUnless { it == installed }
}
