package app.universal.patch.manager.domain.repository

import app.revanced.library.ApkSigner
import app.universal.patch.manager.domain.manager.InPlaceApkSigner
import app.universal.patch.manager.patcher.patch.CompatiblePackage
import com.reandroid.apk.ApkModule
import com.reandroid.archive.ByteInputSource
import com.reandroid.arsc.chunk.xml.AndroidManifestBlock
import java.io.File
import java.io.RandomAccessFile
import java.util.Date
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import kotlin.test.*

class VerifyOriginalTest {
    @get:Rule val temp = TemporaryFolder()
    private val target = AutoApk("test.app", "2", setOf("2"), listOf(
        CompatiblePackage("test.app", persistentSetOf("2"))
    ), false)

    private fun signed(split: Boolean = false): File {
        val apk = temp.newFile(if (split) "config.apk" else "base.apk")
        ApkModule().use { module ->
            module.setManifest(AndroidManifestBlock().apply {
                packageName = "test.app"
                versionName = "2"
                versionCode = 42
                setMinSdkVersion(26)
                if (split) setSplit("config.en", true)
            })
            module.add(ByteInputSource("payload".toByteArray(), "assets/payload.txt"))
            module.writeApk(apk)
        }
        val key = ApkSigner.newPrivateKeyCertificatePair("Test", Date(System.currentTimeMillis() + 86400000))
        InPlaceApkSigner("test", key.privateKey, listOf(key.certificate)).sign(apk, 26)
        return apk
    }

    @Test fun signerPolicy() = runBlocking {
        val files = listOf(signed())
        val hash = assertNotNull(checkOriginal(files, target, 42, 33, null))
        assertEquals(64, hash.length)
        assertNull(checkOriginal(files, target, 42, 33, hash))
        fun pinned(pin: String) = target.copy(targets = listOf(
            target.targets.single().copy(certificateSha256 = persistentSetOf(pin))))
        assertNull(checkOriginal(files, pinned(hash), 42, 33, null))
        assertFails { checkOriginal(files, pinned("ab".repeat(32)), 42, 33, hash) }
        Unit
    }

    @Test fun wrongIdentityAndTampering() = runBlocking {
        val apk = signed()
        val files = listOf(apk)
        assertFails { checkOriginal(files, target.copy(name = "other"), 42, 33, null) }
        assertFails { checkOriginal(files, target.copy(version = "3"), 42, 33, null) }
        RandomAccessFile(apk, "rw").use {
            it.seek(10)
            val changed = it.read() xor 1
            it.seek(10)
            it.write(changed)
        }
        assertFails { checkOriginal(files, target, 42, 33, null) }
        Unit
    }

    @Test fun missingBaseAndMixedSigners() = runBlocking {
        val split = signed(true)
        assertFails { checkOriginal(listOf(split), target, 42, 33, null) }
        assertFails { checkOriginal(listOf(signed(), split), target, 42, 33, null) }
        Unit
    }
}
