package app.universal.patch.manager.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagerUpdateIdentityTest {
    private val arm64 = "latka-v0.1.0-arm64-v8a.apk"
    private val emulator = "latka-v0.1.0-x86_64.apk"

    @Test
    fun picksTheApkForTheDeviceAbi() {
        assertEquals(arm64, pickManagerReleaseAssetName(listOf(emulator, arm64), listOf("arm64-v8a")))
        assertNull(pickManagerReleaseAssetName(listOf(emulator), listOf("arm64-v8a")))
    }

    @Test
    fun acceptsPreReleaseVersions() {
        val name = "latka-v0.2.0-dev.1-arm64-v8a.apk"

        assertEquals(name, pickManagerReleaseAssetName(listOf(name), listOf("arm64-v8a")))
    }

    @Test
    fun ignoresEnginesAndOtherManagers() {
        assertTrue(isManagerReleaseAssetName(arm64))
        assertFalse(isManagerReleaseAssetName("morphe-plugin.apk"))
        assertFalse(isManagerReleaseAssetName("universal-patch-manager-v1.10.0-universal.apk"))
    }
}
