package app.universal.patch.manager.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.installer.RootInstaller
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.domain.manager.SearchForUpdatesBackgroundInterval
import app.universal.patch.manager.patcher.worker.AutoPatchWorker
import app.universal.patch.manager.patcher.worker.reconcileAutoPatchNotificationPermission
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AdvancedSettingsViewModel(
    val prefs: PreferencesManager,
    private val app: Application,
    private val installerManager: InstallerManager,
    private val rootInstaller: RootInstaller
) : ViewModel() {
    fun setRemoveGmsCoreForPrimaryMount(enabled: Boolean) = viewModelScope.launch(Dispatchers.Default) {
        prefs.removeGmsCoreForPrimaryMount.update(enabled)
    }

    fun setPrimaryInstaller(token: InstallerManager.Token) = viewModelScope.launch(Dispatchers.Default) {
        // Code adapted from Morphe, see third-party/NOTICE for more information
        // https://github.com/MorpheApp/morphe-manager/commit/7e24461c1454b712da4df21440db6f417c94ce58
        if (token == InstallerManager.Token.AutoSaved ||
            token == InstallerManager.Token.RootPlayStore
        ) {
            // Request/verify root in background when user explicitly selects the rooted mount installer.
            runCatching { withContext(Dispatchers.IO) { rootInstaller.hasRootAccess() } }
        }
        installerManager.updatePrimaryToken(token)
        val fallback = installerManager.getFallbackToken()
        if (fallback != InstallerManager.Token.None && tokensEqual(fallback, token)) {
            installerManager.updateFallbackToken(InstallerManager.Token.None)
        }
    }

    fun setFallbackInstaller(token: InstallerManager.Token) = viewModelScope.launch(Dispatchers.Default) {
        if (token == InstallerManager.Token.AutoSaved ||
            token == InstallerManager.Token.RootPlayStore
        ) {
            runCatching { withContext(Dispatchers.IO) { rootInstaller.hasRootAccess() } }
        }
        val primary = installerManager.getPrimaryToken()
        val target = if (token != InstallerManager.Token.None && tokensEqual(primary, token)) {
            InstallerManager.Token.None
        } else token
        installerManager.updateFallbackToken(target)
    }

    // Code adapted from Morphe, see third-party/NOTICE for more information
    // https://github.com/MorpheApp/morphe-manager/pull/795
    fun setAutoPatchEnabled(enabled: Boolean) = viewModelScope.launch(Dispatchers.Default) {
        if (enabled && !reconcileAutoPatchNotificationPermission(app, prefs)) {
            return@launch
        }
        prefs.updateAutoPatchEnabled(enabled)
        if (enabled) {
            AutoPatchWorker.schedule(
                app,
                prefs,
                prefs.autoPatchInterval.get(),
                prefs.autoPatchRequiresCharging.get()
            )
        } else {
            AutoPatchWorker.cancel(app)
        }
    }

    fun setAutoPatchInstallWithShizuku(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.Default) {
            prefs.edit {
                if (!enabled || prefs.autoPatchEnabled.value) {
                    prefs.autoPatchInstallWithShizuku.value = enabled
                }
            }
        }

    fun setAutoPatchUninstallOnConflictWithShizuku(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.Default) {
            prefs.edit {
                if (
                    !enabled ||
                    (prefs.autoPatchEnabled.value &&
                        prefs.autoPatchInstallWithShizuku.value)
                ) {
                    prefs.autoPatchUninstallOnConflictWithShizuku.value = enabled
                }
            }
        }

    fun setAutoPatchRequiresCharging(enabled: Boolean) = viewModelScope.launch(Dispatchers.Default) {
        prefs.autoPatchRequiresCharging.update(enabled)
        if (prefs.autoPatchEnabled.get()) {
            AutoPatchWorker.schedule(
                app,
                prefs,
                prefs.autoPatchInterval.get(),
                enabled
            )
        }
    }

    fun setAutoPatchInterval(interval: SearchForUpdatesBackgroundInterval) =
        viewModelScope.launch(Dispatchers.Default) {
            prefs.autoPatchInterval.update(interval)
            if (prefs.autoPatchEnabled.get()) {
                AutoPatchWorker.schedule(
                    app,
                    prefs,
                    interval,
                    prefs.autoPatchRequiresCharging.get()
                )
            }
        }

    fun setAllowExternalBatchActions(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.Default) {
            prefs.allowExternalBatchActions.update(enabled)
        }
}

private fun tokensEqual(a: InstallerManager.Token, b: InstallerManager.Token): Boolean = when {
    a === b -> true
    a is InstallerManager.Token.Component && b is InstallerManager.Token.Component ->
        a.componentName == b.componentName
    a.baseInstallerVariant() == b.baseInstallerVariant() -> true
    else -> false
}

private fun InstallerManager.Token.baseInstallerVariant(): InstallerManager.Token = when (this) {
    InstallerManager.Token.PlayStore -> InstallerManager.Token.Internal
    InstallerManager.Token.RootPlayStore -> InstallerManager.Token.AutoSaved
    InstallerManager.Token.ShizukuGooglePlay -> InstallerManager.Token.Shizuku
    else -> this
}
