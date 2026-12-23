package app.universal.patch.manager.domain.repository

import app.universal.patch.manager.patcher.patch.CompatiblePackage
import kotlinx.collections.immutable.persistentSetOf
import kotlin.test.*

class AutoApkTest {
    private fun rows(vararg versions: String) = listOf(CompatiblePackage("app", persistentSetOf(*versions)))
    private fun resolve(vararg patches: List<CompatiblePackage>) =
        autoApk("app", "MOBILE", patches.toList(), true, null) { "2" }

    @Test fun intersection() {
        assertEquals("2", resolve(rows("1", "2"), rows("2"), rows()).version)
        assertTrue(resolve(rows("1"), rows("2")).conflict)
    }

    @Test fun preferredMustBeSupported() {
        val patches = listOf(rows("1", "2"), rows("2", "3"))
        assertNull(autoApk("app", "MOBILE", patches, true, "3") { "2" }.version)
        assertEquals("3", autoApk("app", "MOBILE", patches, false, "3") { "2" }.version)
    }

    @Test fun installedRequiresMatchingVersionAndBuild() {
        val row = rows("2").single().copy(
            versionCodes = kotlinx.collections.immutable.persistentMapOf("2" to persistentSetOf(10L))
        )
        val target = resolve(listOf(row))
        assertTrue(target.supportsInstalled("2", 10L))
        assertFalse(target.supportsInstalled("2", 11L))
        assertFalse(target.supportsInstalled("1", 10L))
        assertFalse(resolve(rows("1"), rows("2")).supportsInstalled("1", 10L))
        assertTrue(resolve(rows()).supportsInstalled("1", 10L))
    }

    @Test fun noGuess() {
        assertNull(resolve(rows()).version)
        assertNull(resolve(rows("1")).version)
        assertTrue(resolve(rows("2").map { it.copy(formFactor = "TV") }).conflict)
    }
}
