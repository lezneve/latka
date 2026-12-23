package app.universal.patch.manager.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MicroGTest {
    @Test
    fun readsDeclaredPackage() {
        val metaData = mapOf("app.revanced.MICROG_PACKAGE_NAME" to "app.revanced.android.gms")

        assertEquals("app.revanced.android.gms", requiredMicroG(metaData))
    }

    @Test
    fun fallsBackToSpoofedIdentityKey() {
        val metaData = mapOf("app.revanced.android.gms.SPOOFED_PACKAGE_NAME" to "com.google.android.youtube")

        assertEquals("app.revanced.android.gms", requiredMicroG(metaData))
    }

    @Test
    fun appsWithoutGmsCorePatchNeedNothing() {
        assertNull(requiredMicroG(mapOf("com.google.android.gms.version" to "1")))
    }
}
