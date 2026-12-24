package app.universal.patch.manager.domain.batch

import app.universal.patch.manager.domain.installer.InstallCancelledException
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.installer.SessionDeadException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BatchInstallerRoutingContractTest {
    @Test
    fun `cancelling an install confirmation suppresses fallback but a dead session does not`() {
        val cancellation = InstallCancelledException()
        val cancelled = BatchInstallAttempt(cancellation)
        assertFalse(cancelled.succeeded)
        assertEquals(cancellation.message, cancelled.failure)
        assertFalse(cancelled.allowFallback)

        val failed = BatchInstallAttempt(SessionDeadException(cancellation.message))
        assertFalse(failed.succeeded)
        assertTrue(failed.allowFallback)
        assertFalse(BatchInstallAttempt(SessionDeadException(null)).succeeded)
    }

    @Test
    fun `interactive default install can offer the configured fallback`() {
        assertTrue(
            shouldOfferBatchFallback(
                scheduled = false,
                explicitInstaller = false,
                attemptedToken = InstallerManager.Token.Shizuku,
                primaryToken = InstallerManager.Token.Shizuku,
                fallbackToken = InstallerManager.Token.Internal
            )
        )
    }

    @Test
    fun `automatic and explicit installs never offer the global fallback`() {
        assertFalse(
            shouldOfferBatchFallback(
                scheduled = true,
                explicitInstaller = false,
                attemptedToken = InstallerManager.Token.Shizuku,
                primaryToken = InstallerManager.Token.Shizuku,
                fallbackToken = InstallerManager.Token.Internal
            )
        )
        assertFalse(
            shouldOfferBatchFallback(
                scheduled = false,
                explicitInstaller = true,
                attemptedToken = InstallerManager.Token.Shizuku,
                primaryToken = InstallerManager.Token.Shizuku,
                fallbackToken = InstallerManager.Token.Internal
            )
        )

    }
}
