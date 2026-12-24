package app.universal.patch.manager.util

import java.io.File
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ManagerUpdateCheckTest {
    @Test
    fun offersOnlyStrictlyNewerVersions() {
        assertTrue(isNewerManagerVersion("v0.1.10", "0.1.9"))
        assertTrue(isNewerManagerVersion("v0.2.0", "0.1.9"))
        assertFalse(isNewerManagerVersion("v0.1.3", "0.1.3"))
        assertFalse(isNewerManagerVersion("v0.1.2", "0.1.3"))
    }

    @Test
    fun checksTheDigest() {
        val file = File.createTempFile("digest", null).apply { deleteOnExit(); writeText("abc") }
        val digest = "sha256:ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertTrue(matchesSha256Digest(file, digest))
        assertFalse(matchesSha256Digest(file, digest.replace('a', 'b')))
        assertFalse(matchesSha256Digest(file, null))
    }
}
