package app.universal.patch.manager.ui.viewmodel

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.result.ActivityResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.universal.patch.manager.BuildConfig
import app.universal.patch.manager.R
import app.universal.patch.manager.data.platform.Filesystem
import app.universal.patch.manager.data.room.apps.installed.InstallType
import app.universal.patch.manager.data.room.apps.installed.InstalledApp
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.domain.installer.InstallCancelledException
import app.universal.patch.manager.domain.installer.InstallResult as PackageInstallResult
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.installer.SessionDeadException
import app.universal.patch.manager.domain.installer.SessionInstaller
import app.universal.patch.manager.domain.installer.ShizukuInstaller
import app.universal.patch.manager.domain.repository.InstalledAppRepository
import app.universal.patch.manager.domain.repository.PendingHistoricalSavedEntry
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.domain.repository.resolveSavedSelection
import app.universal.patch.manager.data.room.profile.PatchProfilePayload
import app.universal.patch.manager.domain.repository.repairDisplacedSource
import app.universal.patch.manager.domain.repository.repairAppliedSource
import app.universal.patch.manager.domain.repository.toPayload
import app.universal.patch.manager.domain.repository.toSignatureMap
import app.universal.patch.manager.domain.repository.profileSignature
import app.universal.patch.manager.domain.batch.batchOriginalPackageName
import app.universal.patch.manager.domain.batch.hasBatchShortcutTarget
import app.universal.patch.manager.util.PM
import app.universal.patch.manager.util.PLAY_STORE_INSTALLER_PACKAGE
import app.universal.patch.manager.util.PatchSelection
import app.universal.patch.manager.util.buildSavedAppEntryKey
import app.universal.patch.manager.util.buildSavedAppVariantIdentity
import app.universal.patch.manager.util.isSavedAppEntryForPackage
import app.universal.patch.manager.util.savedAppBasePackage
import app.universal.patch.manager.util.savedApkAbiLabel
import app.universal.patch.manager.util.savedAppLauncherShortcutCapacity
import app.universal.patch.manager.util.simpleMessage
import app.universal.patch.manager.util.tag
import app.universal.patch.manager.util.awaitUserConfirmation
import app.universal.patch.manager.domain.storage.CacheCleanupGuard
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.util.showInstallProgressToast
import app.universal.patch.manager.util.versionCodeFor
import app.universal.patch.manager.util.withRepeatingToast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import app.universal.patch.manager.patcher.split.SplitApkPreparer
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject
import ru.solrudev.ackpine.session.Session
import ru.solrudev.ackpine.session.await
import ru.solrudev.ackpine.session.parameters.Confirmation
import ru.solrudev.ackpine.uninstaller.PackageUninstaller
import ru.solrudev.ackpine.uninstaller.UninstallFailure
import ru.solrudev.ackpine.uninstaller.createSession

class InstalledAppInfoViewModel(
    packageName: String
) : ViewModel(), KoinComponent {

    private val context: Application by inject()
    private val pm: PM by inject()
    private val installedAppRepository: InstalledAppRepository by inject()
    private val patchBundleRepository: PatchBundleRepository by inject()
    private val prefs: PreferencesManager by inject()
    private val installerManager: InstallerManager by inject()
    private val sessionInstaller: SessionInstaller by inject()
    private val ackpineUninstaller: PackageUninstaller = get()
    private val shizukuInstaller: ShizukuInstaller by inject()
    private val filesystem: Filesystem by inject()
    private var launchedActivity: CompletableDeferred<ActivityResult>? = null
    private val launchActivityChannel = Channel<Intent>()
    val launchActivityFlow = launchActivityChannel.receiveAsFlow()
    private var expectedInstallSignature: ByteArray? = null
    private var baselineInstallSignature: ByteArray? = null
    private var pendingExternalInstall: InstallerManager.InstallPlan.External? = null
    private var externalInstallFinalizationJob: Job? = null
    private var externalInstallTimeoutJob: Job? = null
    private var internalInstallTimeoutJob: Job? = null
    private var installPreparationJob: Job? = null
    private var externalInstallBaseline: Pair<Long?, Long?>? = null
    private var externalInstallStartTime: Long? = null
    private var externalPackageWasPresentAtStart: Boolean = false
    private var installProgressToast: Toast? = null
    private var uninstallProgressToast: Toast? = null
    private var deferInstallProgressToasts = false
    private var deferUninstallProgressToasts = false
    private var pendingInstallToken: InstallerManager.Token? = null
    private var pendingSignatureMismatchPackage: String? = null
    var isInstalling by mutableStateOf(false)
        private set

    lateinit var onBackClick: () -> Unit

    var installedApp: InstalledApp? by mutableStateOf(null)
        private set
    var appInfo: PackageInfo? by mutableStateOf(null)
        private set
    var hasLoadedAppInfo by mutableStateOf(false)
        private set
    var appLabel: String? by mutableStateOf(null)
        private set
    var customInstallerLabel: String? by mutableStateOf(null)
        private set
    var appliedPatches: PatchSelection? by mutableStateOf(null)
    var isPlayStoreInstallerSource by mutableStateOf(false)
        private set
    var isInstalledOnDevice by mutableStateOf(false)
        private set
    var hasSavedCopy by mutableStateOf(false)
        private set
    var savedFileExtension by mutableStateOf("apk")
        private set
    var displayedVersionCode by mutableStateOf<Long?>(null)
        private set
    var savedApkAbiLabel by mutableStateOf<String?>(null)
        private set
    var installResult: InstallResult? by mutableStateOf(null)
        private set
    var signatureMismatchPackage by mutableStateOf<String?>(null)
        private set

    val primaryInstallerToken: InstallerManager.Token
        get() = installerManager.getPrimaryToken()

    init {
        viewModelScope.launch {
            val app = installedAppRepository.get(packageName)
            installedApp = app
            try {
                if (app != null) {
                    refreshAppState(app)
                    currentAppliedSelection(app)
                }
            } finally {
                hasLoadedAppInfo = true
            }
        }
    }

    fun cancelOngoingInstall() {
        if (externalInstallFinalizationJob != null) return
        installPreparationJob?.cancel()
        pendingExternalInstall?.let(installerManager::cleanup)
        pendingExternalInstall = null
        pendingInstallToken = null
        pendingSignatureMismatchPackage = null
        signatureMismatchPackage = null
        externalInstallTimeoutJob?.cancel()
        internalInstallTimeoutJob?.cancel()
        externalInstallBaseline = null
        externalInstallStartTime = null
        stopInstallProgressToasts()
        installResult = null
        isInstalling = false
    }

    private suspend fun resolveAppliedSelection(app: InstalledApp) = withContext(Dispatchers.IO) {
        val storedSelection = installedAppRepository.getAppliedPatches(app.currentPackageName)
        val payload = app.selectionPayload ?: return@withContext app to storedSelection
        val sources = patchBundleRepository.sources.first()
        val signatures = patchBundleRepository.allBundlesInfoFlow.first().toSignatureMap()
        // A read must not replace the saved app or require a retained Repatch input.
        val (recordedPayload, mergedSelection) = payload.resolveSavedSelection(storedSelection, sources, signatures)
        app.copy(selectionPayload = recordedPayload) to mergedSelection
    }

    private suspend fun currentAppliedSelection(app: InstalledApp) = withContext(Dispatchers.Main) {
        val current = installedApp?.takeIf { it.currentPackageName == app.currentPackageName }
        if (current != null) appliedPatches?.let { return@withContext current to it }
        val resolved = resolveAppliedSelection(current ?: app)
        if (current != null && installedApp === current) {
            installedApp = resolved.first
            appliedPatches = resolved.second
        }
        resolved
    }

    suspend fun getRepatchSelection(): PatchSelection? {
        val app = installedApp ?: return null
        return currentAppliedSelection(app).second
    }

    fun setAutoPatchEnabledForApp(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.Default) {
            val app = installedApp ?: return@launch
            installedAppRepository.setAutoPatchTarget(app, enabled)
        }

    fun setLauncherShortcutEnabledForApp(enabled: Boolean) =
        viewModelScope.launch(Dispatchers.Default) {
            val app = installedApp ?: return@launch
            prefs.setSavedAppLauncherShortcutEnabled(
                packageName = batchOriginalPackageName(app),
                enabled = enabled,
                capacity = savedAppLauncherShortcutCapacity(context)
            )
        }

    private suspend fun resolveDevicePackageName(
        app: InstalledApp,
        savedApk: File? = null
    ): String {
        if (app.installType != InstallType.SAVED) return app.currentPackageName
        val resolvedFromApk = (savedApk ?: savedApkFile(app))
            ?.let(pm::getPackageInfo)
            ?.packageName
            ?.takeIf { it.isNotBlank() }
        return resolvedFromApk
            ?: app.originalPackageName.takeIf { it.isNotBlank() }
            ?: savedAppBasePackage(app.currentPackageName)
    }

    private fun resolveDevicePackageNameFromState(app: InstalledApp): String {
        if (app.installType != InstallType.SAVED) return app.currentPackageName
        return appInfo?.packageName
            ?.takeIf { it.isNotBlank() }
            ?: app.originalPackageName.takeIf { it.isNotBlank() }
            ?: savedAppBasePackage(app.currentPackageName)
    }

    fun launch() {
        val app = installedApp ?: return
        if (!isInstalledOnDevice) {
            context.toast(context.getString(R.string.saved_app_launch_unavailable))
        } else {
            pm.launch(resolveDevicePackageNameFromState(app))
        }
    }

    private fun markInstallSuccess(message: String) {
        stopInstallProgressToasts()
        internalInstallTimeoutJob?.cancel()
        installResult = InstallResult.Success(message)
        isInstalling = false
    }

    private suspend fun persistInstallMetadata(
        installType: InstallType,
        versionName: String? = null,
        packageNameOverride: String? = null,
        customInstallerPackageName: String? = null
    ) {
        val (app, selection) = currentAppliedSelection(installedApp ?: return)
        val sourceEntryKey = app.currentPackageName
        val sourceInstallType = app.installType
        val selectionPayload = app.selectionPayload?.withPatchTimeIfMissing(app.createdAt)
        val targetPackage = packageNameOverride ?: resolveDevicePackageName(app)
        val installedInfo = pm.getPackageInfo(targetPackage)
        val resolvedVersion = versionName ?: installedInfo?.versionName ?: app.version
        val resolvedVersionCode = app.versionCode?.takeIf { resolvedVersion == app.version }
            ?: savedApkFile(app)?.let(pm::getPackageInfo)?.versionCodeFor(resolvedVersion)
            ?: installedInfo?.versionCodeFor(resolvedVersion)
        val newVariantIdentity = buildSavedAppVariantIdentity(
            appVersion = resolvedVersion,
            selectionPayload = selectionPayload,
            patchSelection = selection,
            useMount = app.useMount
        )
        val matchingSavedEntries = installedAppRepository
            .getByInstallType(InstallType.SAVED)
            .filter { savedEntry ->
                savedEntry.currentPackageName != targetPackage &&
                    isSavedAppEntryForPackage(savedEntry.currentPackageName, targetPackage) &&
                    savedVariantIdentity(savedEntry) == newVariantIdentity &&
                    installedAppRepository.savedApkMatchesPackage(savedEntry, targetPackage)
            }

        val pendingHistoricalEntry = if (sourceInstallType == InstallType.SAVED) {
            prepareReplacedInstalledVariant(
                targetPackage = targetPackage,
                newVariantIdentity = newVariantIdentity
            )
        } else {
            null
        }

        val persistReplacement: suspend () -> Unit = {
            installedAppRepository.addOrUpdate(
                currentPackageName = targetPackage,
                originalPackageName = app.originalPackageName,
                version = resolvedVersion,
                installType = installType,
                patchSelection = selection,
                selectionPayload = selectionPayload,
                useMount = app.useMount,
                updateUseMount = true,
                customInstallerPackageName = customInstallerPackageName,
                repatchSourcePath = app.repatchSourcePath,
                updateRepatchSource = true,
                versionCode = resolvedVersionCode,
                updateVersionCode = true
            )
        }
        if (pendingHistoricalEntry != null) {
            pendingHistoricalEntry.commitWith(targetPackage, persistReplacement)
        } else {
            persistReplacement()
            installedAppRepository.pruneRepatchInputs()
        }

        val targetHasRetainedRepatchInput = installedAppRepository.get(targetPackage)
            ?.repatchSourcePath
            ?.takeIf(String::isNotBlank)
            ?.let(::File)
            ?.isFile == true
        val preservedSavedEntry = if (!targetHasRetainedRepatchInput) {
            sequenceOf(app.takeIf { sourceInstallType == InstallType.SAVED })
                .plus(matchingSavedEntries.asSequence())
                .filterNotNull()
                .distinctBy(InstalledApp::currentPackageName)
                .firstOrNull { savedEntry ->
                    savedEntry.currentPackageName != targetPackage &&
                        savedEntry.repatchSourcePath
                            ?.takeIf(String::isNotBlank)
                            ?.let(::File)
                            ?.isFile == true
                }
        } else {
            null
        }
        val preservedSavedEntryKey = preservedSavedEntry?.currentPackageName
        if (preservedSavedEntryKey != null) {
            Log.w(
                tag,
                "Keeping saved entry $preservedSavedEntryKey because its Repatch input was not retained for $targetPackage"
            )
        }
        val savedEntryCleanupTarget = preservedSavedEntryKey ?: targetPackage

        // Installing from a saved entry can migrate from a synthetic key
        // (for example, package__saved_<bundle-hash>) to the real package name.
        // Remove the old saved row only after its Repatch source is safely transferred.
        if (
            sourceInstallType == InstallType.SAVED &&
            sourceEntryKey != targetPackage &&
            sourceEntryKey != preservedSavedEntryKey
        ) {
            installedAppRepository.migrateAutoPatchTarget(
                sourceEntryKey,
                savedEntryCleanupTarget
            )
            installedAppRepository.delete(app)
        }
        if (installType != InstallType.SAVED) {
            collapseMatchingSavedEntriesForInstalledVariant(
                packageName = targetPackage,
                installedPackageName = targetPackage,
                variantIdentity = newVariantIdentity,
                preservedEntryKey = preservedSavedEntryKey
            )
        }
        try {
            installedAppRepository.pruneRetainedOriginals()
        } catch (error: Exception) {
            Log.w(tag, "Failed to prune retained original APKs", error)
        }

        val updatedApp = installedAppRepository.get(targetPackage) ?: app.copy(
            currentPackageName = targetPackage,
            version = resolvedVersion,
            installType = installType
        )
        installedApp = updatedApp
        refreshAppState(updatedApp)
    }

    private suspend fun prepareReplacedInstalledVariant(
        targetPackage: String,
        newVariantIdentity: String
    ): PendingHistoricalSavedEntry? {
        val savedEntriesForPackage = installedAppRepository.getByInstallType(InstallType.SAVED).filter { savedApp ->
            isSavedAppEntryForPackage(savedApp.currentPackageName, targetPackage)
        }
        val savedEntryIdentities = mutableMapOf<String, String>()
        savedEntriesForPackage.forEach { savedApp ->
            savedEntryIdentities[savedApp.currentPackageName] = savedVariantIdentity(savedApp)
        }

        val existingTargetEntry = installedAppRepository.get(targetPackage) ?: return null
        val existingInstalledEntry = existingTargetEntry.takeIf { it.installType != InstallType.SAVED }
        val existingInstalledIdentity = existingInstalledEntry?.let { savedVariantIdentity(it) }
        if (
            existingInstalledEntry != null &&
            existingInstalledIdentity != null &&
            existingInstalledIdentity != newVariantIdentity &&
            existingInstalledIdentity !in savedEntryIdentities.values
        ) {
            return installedAppRepository.prepareHistoricalSavedEntry(
                sourceApp = existingInstalledEntry,
                targetPackageName = buildSavedAppEntryKey(targetPackage, existingInstalledIdentity)
            )
        }

        val existingSavedEntryAtBaseKey = existingTargetEntry.takeIf { it.installType == InstallType.SAVED }
        val existingSavedEntryIdentity = existingSavedEntryAtBaseKey?.let { savedVariantIdentity(it) }
        return if (
            existingSavedEntryAtBaseKey != null &&
            existingSavedEntryIdentity != null &&
            existingSavedEntryIdentity != newVariantIdentity &&
            existingSavedEntryIdentity !in savedEntryIdentities
                .filterKeys { it != existingSavedEntryAtBaseKey.currentPackageName }
                .values
        ) {
            installedAppRepository.prepareHistoricalSavedEntry(
                sourceApp = existingSavedEntryAtBaseKey,
                targetPackageName = buildSavedAppEntryKey(targetPackage, existingSavedEntryIdentity)
            )
        } else {
            null
        }
    }

    private suspend fun savedVariantIdentity(app: InstalledApp): String {
        val (resolved, selection) = resolveAppliedSelection(app)
        return buildSavedAppVariantIdentity(
            appVersion = resolved.version,
            selectionPayload = resolved.selectionPayload,
            patchSelection = selection,
            useMount = resolved.useMount
        )
    }

    private suspend fun collapseMatchingSavedEntriesForInstalledVariant(
        packageName: String,
        installedPackageName: String,
        variantIdentity: String,
        preservedEntryKey: String? = null
    ) {
        val cleanupTargetPackageName = preservedEntryKey ?: installedPackageName
        installedAppRepository.getByInstallType(InstallType.SAVED)
            .filter { savedEntry ->
                savedEntry.currentPackageName != installedPackageName &&
                    savedEntry.currentPackageName != preservedEntryKey &&
                    isSavedAppEntryForPackage(savedEntry.currentPackageName, packageName)
            }
            .forEach { savedEntry ->
                if (savedVariantIdentity(savedEntry) != variantIdentity ||
                    !installedAppRepository.savedApkMatchesPackage(savedEntry, packageName)
                ) return@forEach
                installedAppRepository.migrateAutoPatchTarget(
                    savedEntry.currentPackageName,
                    cleanupTargetPackageName
                )
                installedAppRepository.delete(savedEntry)
                filesystem.getPatchedAppFile(
                    savedEntry.currentPackageName,
                    savedEntry.version
                ).takeIf { it.exists() }?.delete()
            }
    }

    private fun markInstallFailure(message: String) {
        stopInstallProgressToasts()
        stopUninstallProgressToasts()
        internalInstallTimeoutJob?.cancel()
        installResult = InstallResult.Failure(message)
        isInstalling = false
    }

    private fun markUninstallFailure(message: String) {
        stopInstallProgressToasts()
        stopUninstallProgressToasts()
        internalInstallTimeoutJob?.cancel()
        installResult = InstallResult.UninstallError(message)
        isInstalling = false
    }

    private fun showSignatureMismatchPrompt(packageName: String) {
        stopInstallProgressToasts()
        installResult = null
        isInstalling = false
        installerManager.retainedPackageHint(packageName)?.let { hint ->
            markInstallFailure(hint)
            return
        }
        pendingSignatureMismatchPackage = packageName
        signatureMismatchPackage = packageName
    }

    private fun startInstallProgressToasts() {
        if (deferInstallProgressToasts) return
        if (installProgressToast != null) return
        isInstalling = true
        installProgressToast = context.showInstallProgressToast(context.getString(R.string.installing_ellipsis))
    }

    private fun stopInstallProgressToasts() {
        installProgressToast?.cancel()
        installProgressToast = null
        internalInstallTimeoutJob?.cancel()
        deferInstallProgressToasts = false
        if (pendingExternalInstall == null) {
            isInstalling = false
        }
    }

    private fun enableInstallProgressToasts() {
        if (!deferInstallProgressToasts) return
        deferInstallProgressToasts = false
        startInstallProgressToasts()
    }

    private fun startUninstallProgressToasts() {
        if (deferUninstallProgressToasts) return
        if (uninstallProgressToast != null) return
        uninstallProgressToast = context.showInstallProgressToast(context.getString(R.string.uninstalling_ellipsis))
    }

    private fun stopUninstallProgressToasts() {
        uninstallProgressToast?.cancel()
        uninstallProgressToast = null
        deferUninstallProgressToasts = false
    }

    private fun enableUninstallProgressToasts() {
        if (!deferUninstallProgressToasts) return
        deferUninstallProgressToasts = false
        startUninstallProgressToasts()
    }

    private fun launchUninstallConfirmationToast(session: Session<*>): Job =
        viewModelScope.launch {
            if (session.awaitUserConfirmation()) {
                enableUninstallProgressToasts()
            }
        }

    private suspend fun runAckpineUninstall(
        packageName: String
    ): Session.State.Completed<UninstallFailure> {
        val session = ackpineUninstaller.createSession(packageName) {
            confirmation = Confirmation.IMMEDIATE
        }
        val toastJob = launchUninstallConfirmationToast(session)
        return try {
            withContext(Dispatchers.IO) {
                session.await()
            }
        } finally {
            toastJob.cancel()
        }
    }

    fun handleActivityResult(result: ActivityResult) {
        launchedActivity?.complete(result)
    }

    fun installSavedApp(token: InstallerManager.Token? = null) = viewModelScope.launch {
        if (isInstalling || installPreparationJob != null) return@launch
        val app = installedApp ?: return@launch

        val apk = savedApkFile(app)
        if (apk == null) {
            markInstallFailure(context.getString(R.string.saved_app_install_missing))
            return@launch
        }
        isInstalling = true
        val targetPackage: String
        val sourceLabel: String?
        installPreparationJob = currentCoroutineContext()[Job]
        val (plan, signatureMismatch) = try {
            pendingInstallToken = token

            pendingExternalInstall?.let(installerManager::cleanup)
            pendingExternalInstall = null
            externalInstallTimeoutJob?.cancel()
            externalInstallBaseline = null
            externalInstallStartTime = null
            val label = appLabel
            val (resolvedPackage, resolvedLabel) = withContext(Dispatchers.IO) {
                resolveDevicePackageName(app, apk) to (label ?: pm.getArchiveLabel(apk))
            }
            targetPackage = resolvedPackage
            sourceLabel = resolvedLabel
            val resolvedPlan = if (token != null) {
                installerManager.resolvePlanForToken(
                    token = token,
                    target = InstallerManager.InstallTarget.SAVED_APP,
                    sourceFile = apk,
                    expectedPackage = targetPackage,
                    sourceLabel = sourceLabel
                ) ?: run {
                    markInstallFailure(context.getString(R.string.install_app_fail, context.getString(R.string.installer_status_not_supported)))
                    return@launch
                }
            } else {
                installerManager.resolvePlan(
                    InstallerManager.InstallTarget.SAVED_APP,
                    apk,
                    targetPackage,
                    sourceLabel
                )
            }
            val signatureMismatch = isInstalledOnDevice &&
                installerManager.inspectPreparedPlan(resolvedPlan) { hasSignatureMismatch(targetPackage, apk) }
            resolvedPlan to signatureMismatch
        } catch (cancelled: CancellationException) {
            isInstalling = false
            throw cancelled
        } catch (error: Exception) {
            markInstallFailure(context.getString(R.string.install_app_fail, error.simpleMessage()))
            return@launch
        } finally {
            installPreparationJob = null
        }
        if (signatureMismatch) {
            if (plan is InstallerManager.InstallPlan.External) installerManager.cleanup(plan)
            showSignatureMismatchPrompt(targetPackage)
            return@launch
        }
        deferInstallProgressToasts = plan is InstallerManager.InstallPlan.Internal
        startInstallProgressToasts()
        when (plan) {
            is InstallerManager.InstallPlan.Internal -> {
                if (!pm.requestInstallPackagesPermission()) {
                    val hint = installerManager.formatFailureHint(PackageInstaller.STATUS_FAILURE_BLOCKED, null)
                        ?: context.getString(R.string.installer_hint_blocked)
                    markInstallFailure(context.getString(R.string.install_app_fail, hint))
                    return@launch
                }
                val result = try {
                    sessionInstaller.install(apk, targetPackage, ::enableInstallProgressToasts)
                } catch (_: InstallCancelledException) {
                    stopInstallProgressToasts()
                    isInstalling = false
                    return@launch
                } catch (_: SessionDeadException) {
                    launchExternalInstaller {
                        installerManager.createSystemFallbackPlan(
                            target = InstallerManager.InstallTarget.SAVED_APP,
                            sourceFile = apk,
                            expectedPackage = targetPackage,
                            sourceLabel = sourceLabel
                        )
                    }
                    return@launch
                }
                when (result) {
                    PackageInstallResult.Success -> {
                        persistInstallMetadata(InstallType.DEFAULT, app.version)
                        markInstallSuccess(context.getString(R.string.saved_app_install_success))
                    }

                    is PackageInstallResult.Conflict -> {
                        if (installerManager.isSignatureMismatch(result.message)
                        ) {
                            showSignatureMismatchPrompt(targetPackage)
                        } else {
                            val hint = installerManager.formatFailureHint(
                                PackageInstaller.STATUS_FAILURE_CONFLICT,
                                result.message
                            )
                            val message = hint
                                ?: result.message
                                ?: context.getString(R.string.installer_hint_conflict_generic)
                            markInstallFailure(context.getString(R.string.install_app_fail, message))
                        }
                    }

                    is PackageInstallResult.Failure -> {
                        val hint = installerManager.formatFailureHint(
                            result.status,
                            result.message
                        )
                        val message = hint
                            ?: result.message
                            ?: context.getString(R.string.installer_hint_generic)
                        markInstallFailure(context.getString(R.string.install_app_fail, message))
                    }
                }
            }

            // Code adapted from Morphe, see third-party/NOTICE for more information
            // https://github.com/MorpheApp/morphe-manager/commit/7e24461c1454b712da4df21440db6f417c94ce58

            is InstallerManager.InstallPlan.Shizuku -> {
                try {
                    shizukuInstaller.install(apk, targetPackage, plan.installerPackageNameOverride)
                    val installType = if (
                        plan.installerPackageNameOverride == ShizukuInstaller.GOOGLE_PLAY_PACKAGE
                    ) InstallType.SHIZUKU_PLAY_STORE else InstallType.SHIZUKU
                    persistInstallMetadata(installType, app.version)
                    markInstallSuccess(context.getString(R.string.saved_app_install_success))
                } catch (error: ShizukuInstaller.InstallerOperationException) {
                    val message = error.message ?: context.getString(R.string.installer_hint_generic)
                    Log.e(tag, "Failed to install saved app with Shizuku", error)
                    markInstallFailure(context.getString(R.string.install_app_fail, message))
                } catch (error: Exception) {
                    Log.e(tag, "Failed to install saved app with Shizuku", error)
                    markInstallFailure(context.getString(R.string.install_app_fail, error.simpleMessage().orEmpty()))
                }
            }

            is InstallerManager.InstallPlan.External -> launchExternalInstaller { plan }
        }
    }

    private suspend fun launchExternalInstaller(preparePlan: suspend () -> InstallerManager.InstallPlan.External) {
        val plan: InstallerManager.InstallPlan.External
        installPreparationJob = currentCoroutineContext()[Job]
        val (baselineInfo, installedSignature, archiveSignature) = try {
            plan = preparePlan()
            try {
            } catch (error: Exception) {
                installerManager.cleanup(plan)
                throw error
            }
            pendingExternalInstall?.let(installerManager::cleanup)
            pendingExternalInstall = null
            externalInstallTimeoutJob?.cancel()
            internalInstallTimeoutJob?.cancel()

            installerManager.inspectPreparedPlan(plan) {
                Triple(
                    pm.getPackageInfo(plan.expectedPackage),
                    readInstalledSignatureBytes(plan.expectedPackage),
                    readArchiveSignatureBytes(plan.sharedFile)
                )
            }
        } catch (cancelled: CancellationException) {
            isInstalling = false
            throw cancelled
        } catch (error: Exception) {
            markInstallFailure(context.getString(R.string.install_app_fail, error.simpleMessage()))
            return
        } finally {
            installPreparationJob = null
        }
        pendingExternalInstall = plan
        externalInstallStartTime = System.currentTimeMillis()
        externalPackageWasPresentAtStart = baselineInfo != null
        externalInstallBaseline = baselineInfo?.let { info ->
            pm.getVersionCode(info) to info.lastUpdateTime
        }
        baselineInstallSignature = installedSignature
        expectedInstallSignature = archiveSignature
        // Ensure the staged APK still exists; if not, fail fast.
        if (!plan.sharedFile.exists()) {
            installerManager.cleanup(plan)
            pendingExternalInstall = null
            externalPackageWasPresentAtStart = false
            markInstallFailure(context.getString(R.string.install_app_fail, context.getString(R.string.saved_app_install_missing)))
            return
        }
        startInstallProgressToasts()
        if (isInstallerX(plan) && launchedActivity == null) {
            val activityDeferred = CompletableDeferred<ActivityResult>()
            launchedActivity = activityDeferred
            val launchIntent = Intent(plan.intent).apply { removeFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            launchActivityChannel.send(launchIntent)
            monitorExternalInstall(plan)
            viewModelScope.launch {
                try {
                    activityDeferred.await()
                    delay(EXTERNAL_INSTALLER_RESULT_GRACE_MS)
                    if (pendingExternalInstall != plan) return@launch
                    val deadline = System.currentTimeMillis() + EXTERNAL_INSTALLER_POST_CLOSE_TIMEOUT_MS
                    while (pendingExternalInstall == plan && System.currentTimeMillis() < deadline) {
                        if (tryHandleExternalInstallSuccess(plan)) return@launch
                        delay(INSTALL_MONITOR_POLL_MS)
                    }
                    if (pendingExternalInstall != plan) return@launch
                    finishExternalInstallFailure(
                        plan,
                        context.getString(R.string.installer_external_finished_no_change, plan.installerLabel)
                    )
                } finally {
                    if (launchedActivity === activityDeferred) launchedActivity = null
                }
            }
            return
        }

        try {
            ContextCompat.startActivity(context, plan.intent, null)
        } catch (error: ActivityNotFoundException) {
            installerManager.cleanup(plan)
            pendingExternalInstall = null
            externalInstallTimeoutJob = null
            externalInstallBaseline = null
            internalInstallTimeoutJob = null
            externalInstallStartTime = null
            externalPackageWasPresentAtStart = false
            expectedInstallSignature = null
            baselineInstallSignature = null
            markInstallFailure(context.getString(R.string.install_app_fail, error.simpleMessage()))
            return
        }

        monitorExternalInstall(plan)
    }

    private fun finishExternalInstallFailure(
        plan: InstallerManager.InstallPlan.External,
        message: String,
        cleanupPlan: Boolean = true
    ) {
        if (pendingExternalInstall != plan) return
        if (cleanupPlan) installerManager.cleanup(plan)
        pendingExternalInstall = null
        externalInstallTimeoutJob?.cancel()
        externalInstallTimeoutJob = null
        externalInstallBaseline = null
        externalInstallStartTime = null
        externalPackageWasPresentAtStart = false
        expectedInstallSignature = null
        baselineInstallSignature = null
        markInstallFailure(message)
    }

    private fun tryHandleExternalInstallSuccess(plan: InstallerManager.InstallPlan.External): Boolean {
        val info = pm.getPackageInfo(plan.expectedPackage)
        val baseline = externalInstallBaseline
        val updatedSinceStart = info?.let { isUpdatedSinceBaseline(it, baseline, externalInstallStartTime) } ?: false
        val signatureChangedToExpected =
            shouldTreatAsInstalledBySignature(plan.expectedPackage, externalPackageWasPresentAtStart)
        if (info != null && (updatedSinceStart || signatureChangedToExpected)) {
            handleExternalInstallSuccess(plan.expectedPackage)
            return true
        }
        return false
    }

    private fun shouldTreatAsInstalledBySignature(packageName: String, packageWasPresentAtStart: Boolean): Boolean {
        val expected = expectedInstallSignature ?: return false
        val current = readInstalledSignatureBytes(packageName) ?: return false
        if (!current.contentEquals(expected)) return false
        val baseline = baselineInstallSignature
        if (packageWasPresentAtStart && baseline == null) return false
        return baseline == null || !baseline.contentEquals(current)
    }

    private fun readInstalledSignatureBytes(packageName: String): ByteArray? = runCatching {
        pm.getSignature(packageName).toByteArray()
    }.getOrNull()

    private fun readArchiveSignatureBytes(file: File): ByteArray? = runCatching {
        val pkgInfo = pm.getPackageInfo(file, includeSigning = true) ?: return null

        val signature: Signature? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.signingInfo?.apkContentsSigners?.firstOrNull()
                    ?: pkgInfo.signatures?.firstOrNull()
            } else {
                pkgInfo.signatures?.firstOrNull()
            }

        signature?.toByteArray()
    }.getOrNull()

    private fun hasSignatureMismatch(packageName: String, file: File): Boolean {
        val installed = readInstalledSignatureBytes(packageName) ?: return false
        val expected = readArchiveSignatureBytes(file) ?: return false
        return !installed.contentEquals(expected)
    }

    private fun isInstallerX(plan: InstallerManager.InstallPlan.External): Boolean {
        fun normalize(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }
        val label = normalize(plan.installerLabel)
        val tokenPkg = (plan.token as? InstallerManager.Token.Component)?.componentName?.packageName.orEmpty()
        val componentPkg = plan.intent.component?.packageName.orEmpty()
        val pkg = normalize(if (tokenPkg.isNotBlank()) tokenPkg else componentPkg)
        return "installerx" in label || "installerx" in pkg || pkg.startsWith("comrosaninstaller")
    }

    private fun monitorExternalInstall(plan: InstallerManager.InstallPlan.External) {
        externalInstallTimeoutJob?.cancel()
        externalInstallTimeoutJob = viewModelScope.launch {
            val timeoutAt = System.currentTimeMillis() + EXTERNAL_INSTALL_TIMEOUT_MS
            while (isActive) {
                if (pendingExternalInstall != plan) return@launch

                val info = pm.getPackageInfo(plan.expectedPackage)
                if (info != null) {
                    val baseline = externalInstallBaseline
                    val updatedSinceStart = isUpdatedSinceBaseline(
                        info,
                        baseline,
                        externalInstallStartTime
                    )
                    val signatureChangedToExpected =
                        shouldTreatAsInstalledBySignature(plan.expectedPackage, externalPackageWasPresentAtStart)
                    if (updatedSinceStart || signatureChangedToExpected) {
                        handleExternalInstallSuccess(plan.expectedPackage)
                        return@launch
                    }
                }

                val remaining = timeoutAt - System.currentTimeMillis()
                if (remaining <= 0L) break
                delay(INSTALL_MONITOR_POLL_MS)
            }

            if (pendingExternalInstall == plan) {
                val baseline = externalInstallBaseline
                val startTime = externalInstallStartTime
                val info = pm.getPackageInfo(plan.expectedPackage)
                val updatedSinceStart = info?.let {
                    isUpdatedSinceBaseline(it, baseline, startTime)
                } ?: false
                val signatureChangedToExpected =
                    shouldTreatAsInstalledBySignature(plan.expectedPackage, externalPackageWasPresentAtStart)

                if (info != null && (updatedSinceStart || signatureChangedToExpected)) {
                    handleExternalInstallSuccess(plan.expectedPackage)
                } else {
                    installerManager.cleanup(plan)
                    pendingExternalInstall = null
                    externalInstallBaseline = null
                    externalInstallStartTime = null
                    internalInstallTimeoutJob = null
                    externalPackageWasPresentAtStart = false
                    expectedInstallSignature = null
                    baselineInstallSignature = null
                    markInstallFailure(context.getString(R.string.installer_external_timeout, plan.installerLabel))
                }
                externalInstallTimeoutJob = null
            }
        }
    }

    private fun handleExternalInstallSuccess(packageName: String) {
        val plan = pendingExternalInstall ?: return
        if (plan.expectedPackage != packageName) return

        pendingExternalInstall = null
        externalInstallTimeoutJob?.cancel()
        internalInstallTimeoutJob?.cancel()
        externalInstallTimeoutJob = null
        externalInstallBaseline = null
        externalInstallStartTime = null
        externalPackageWasPresentAtStart = false
        expectedInstallSignature = null
        baselineInstallSignature = null

        when (plan.target) {
            InstallerManager.InstallTarget.SAVED_APP -> {
                if (installedApp == null) {
                    installerManager.cleanup(plan)
                    isInstalling = false
                    return
                }
                val customInstallerPackageName =
                    (plan.token as? InstallerManager.Token.Component)
                        ?.componentName
                        ?.packageName
                val finalizationJob = viewModelScope.launch(start = CoroutineStart.LAZY) {
                    try {
                        withContext(NonCancellable) {
                            val installType =
                                if (plan.token is InstallerManager.Token.Component) InstallType.CUSTOM
                                else InstallType.DEFAULT
                            persistInstallMetadata(
                                installType,
                                customInstallerPackageName = customInstallerPackageName
                            )
                            markInstallSuccess(
                                context.getString(
                                    R.string.installer_external_success,
                                    plan.installerLabel
                                )
                            )
                        }
                    } finally {
                        installerManager.cleanup(plan)
                        if (externalInstallFinalizationJob === this.coroutineContext[Job]) {
                            externalInstallFinalizationJob = null
                        }
                        isInstalling = false
                    }
                }
                externalInstallFinalizationJob = finalizationJob
                finalizationJob.start()
            }

            else -> {
                installerManager.cleanup(plan)
                isInstalling = false
            }
        }
    }

    private fun isUpdatedSinceBaseline(
        info: PackageInfo,
        baseline: Pair<Long?, Long?>?,
        startTime: Long?
    ): Boolean {
        val vc = pm.getVersionCode(info)
        val updated = info.lastUpdateTime
        val baseVc = baseline?.first
        val baseUpdated = baseline?.second
        val versionChanged = baseVc != null && vc != baseVc
        val timestampChanged = baseUpdated != null && updated > baseUpdated
        val started = startTime ?: 0L
        val updatedSinceStart = updated >= started && started > 0L
        return versionChanged || timestampChanged || updatedSinceStart
    }

    fun uninstallSavedInstallation() = viewModelScope.launch {
        val app = installedApp ?: return@launch
        if (!isInstalledOnDevice) return@launch
        val targetPackage = resolveDevicePackageName(app)
        deferUninstallProgressToasts = true
        startUninstallProgressToasts()
        when (val result = runAckpineUninstall(targetPackage)) {
            is Session.State.Failed<UninstallFailure> -> {
                stopUninstallProgressToasts()
                if (result.failure is UninstallFailure.Aborted) return@launch
                val message = result.failure.message.orEmpty()
                context.toast(context.getString(R.string.uninstall_app_fail, message))
            }

            Session.State.Succeeded -> {
                stopUninstallProgressToasts()
                handleUninstallSuccess(app)
            }
        }
    }

    private suspend fun handleUninstallSuccess(currentApp: InstalledApp) {
        if (currentApp.installType == InstallType.SAVED) {
            refreshAppState(currentApp)
            return
        }

        val hasLocalCopy = withContext(Dispatchers.IO) {
            savedApkFile(currentApp) != null
        }

        if (!hasLocalCopy) {
            installedAppRepository.delete(currentApp)
            onBackClick()
            return
        }

        val (resolved, selection) = currentAppliedSelection(currentApp)

        withContext(Dispatchers.IO) {
            val sourcesSnapshot = patchBundleRepository.sources.first()
            val availableIds = sourcesSnapshot.map { it.uid }.toSet()
            val persistableSelection = selection.filterKeys { it in availableIds }
            val payload = resolved.selectionPayload
                ?: patchBundleRepository.snapshotSelection(selection)
            installedAppRepository.addOrUpdate(
                currentApp.currentPackageName,
                currentApp.originalPackageName,
                currentApp.version,
                InstallType.SAVED,
                persistableSelection,
                payload,
            )
        }

        val updatedApp = resolved.copy(installType = InstallType.SAVED)
        installedApp = updatedApp
        appliedPatches = selection
        hasSavedCopy = true
        refreshAppState(updatedApp)
    }

    fun uninstall() {
        val app = installedApp ?: return
        when (app.installType) {
            InstallType.DEFAULT,
            InstallType.CUSTOM,
            InstallType.SHIZUKU,
            InstallType.SHIZUKU_PLAY_STORE -> viewModelScope.launch {
                deferUninstallProgressToasts = true
                startUninstallProgressToasts()
                when (val result = runAckpineUninstall(app.currentPackageName)) {
                    is Session.State.Failed<UninstallFailure> -> {
                        stopUninstallProgressToasts()
                        if (result.failure is UninstallFailure.Aborted) return@launch
                        val message = result.failure.message.orEmpty()
                        context.toast(context.getString(R.string.uninstall_app_fail, message))
                    }

                    Session.State.Succeeded -> {
                        stopUninstallProgressToasts()
                        handleUninstallSuccess(app)
                    }
                }
            }

            InstallType.SAVED -> uninstallSavedInstallation()
        }
    }

    fun exportSavedApp(uri: Uri?) = viewModelScope.launch {
        if (uri == null) return@launch
        val file = savedApkFile()
        if (file == null) {
            context.toast(context.getString(R.string.saved_app_export_failed))
            return@launch
        }

        val success = runCatching {
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)
                    ?.use { output ->
                        file.inputStream().use { input -> input.copyTo(output) }
                    } ?: throw IOException("Could not open output stream for saved app export")
            }
        }.isSuccess

        context.toast(
            context.getString(
                if (success) R.string.saved_app_export_success else R.string.saved_app_export_failed
            )
        )
    }

    fun exportSavedAppToPath(
        target: Path,
        onResult: (Boolean) -> Unit = {}
    ) = viewModelScope.launch {
        val file = savedApkFile()
        if (file == null) {
            context.toast(context.getString(R.string.saved_app_export_failed))
            onResult(false)
            return@launch
        }

        val success = runCatching {
            withContext(Dispatchers.IO) {
                target.parent?.let { Files.createDirectories(it) }
                Files.copy(file.toPath(), target, StandardCopyOption.REPLACE_EXISTING)
            }
        }.isSuccess

        context.toast(
            context.getString(
                if (success) R.string.saved_app_export_success else R.string.saved_app_export_failed
            )
        )
        onResult(success)
    }

    fun removeSavedApp() = viewModelScope.launch {
        val app = installedApp ?: return@launch
        if (app.installType != InstallType.SAVED) return@launch
        if (!clearSavedData(app, deleteRecord = true)) return@launch
        installedApp = null
        appInfo = null
        appliedPatches = null
        isInstalledOnDevice = false
        context.toast(context.getString(R.string.saved_app_removed_toast))
        onBackClick()
    }

    fun deleteSavedEntry() = viewModelScope.launch {
        val app = installedApp ?: return@launch
        if (!clearSavedData(app, deleteRecord = true)) return@launch
        installedApp = null
        appInfo = null
        appliedPatches = null
        isInstalledOnDevice = false
        context.toast(context.getString(R.string.saved_app_removed_toast))
        onBackClick()
    }

    fun deleteSavedCopy() = viewModelScope.launch {
        val app = installedApp ?: return@launch
        if (!clearSavedData(app, deleteRecord = false)) return@launch
        context.toast(context.getString(R.string.saved_app_copy_removed_toast))
    }

    private suspend fun clearSavedData(app: InstalledApp, deleteRecord: Boolean): Boolean {
        return try {
            if (deleteRecord) {
                installedAppRepository.delete(app)
            }
            withContext(Dispatchers.IO) {
                savedApkFile(app)?.delete()
            }
            val shortcutPackageName = batchOriginalPackageName(app)
            val shortcutPackages = prefs.savedAppLauncherShortcutPackages.get()
            val hasRemainingShortcutTarget = withContext(Dispatchers.IO) {
                hasBatchShortcutTarget(
                    records = installedAppRepository.getAll().first(),
                    originalPackageName = shortcutPackageName,
                    hasSavedCopy = { record ->
                        filesystem.getPatchedAppFile(
                            record.currentPackageName,
                            record.version
                        ).isFile
                    }
                )
            }
            if (
                shortcutPackageName in shortcutPackages &&
                !hasRemainingShortcutTarget
            ) {
                prefs.savedAppLauncherShortcutPackages.update(
                    shortcutPackages - shortcutPackageName
                )
            }
            hasSavedCopy = false
            savedApkAbiLabel = null
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.e(tag, "Failed to delete saved app", error)
            context.toast(
                context.getString(R.string.saved_app_delete_failed, error.simpleMessage())
            )
            false
        }
    }

    private fun savedApkFile(app: InstalledApp? = this.installedApp): File? {
        val target = app ?: return null
        return filesystem.getPatchedAppFile(
            target.currentPackageName,
            target.version
        ).takeIf(File::isFile)
    }

    private suspend fun refreshAppState(app: InstalledApp) {
        val devicePackageName = resolveDevicePackageName(app)
        val savedFile = withContext(Dispatchers.IO) {
            savedApkFile(app)
        }
        val savedInfo = withContext(Dispatchers.IO) {
            savedFile?.let(pm::getPackageInfo)
        }
        savedFileExtension = withContext(Dispatchers.IO) {
            if (SplitApkPreparer.isSplitArchive(savedFile)) "apks" else "apk"
        }
        val archiveLabel = withContext(Dispatchers.IO) {
            savedFile?.let { pm.getArchiveLabel(it, savedInfo) }
        }
        val displayInfo = if (app.installType == InstallType.SAVED) {
            savedInfo
        } else {
            null
        }
        val installedInfo = withContext(Dispatchers.IO) {
            pm.getPackageInfo(devicePackageName)
        }
        displayedVersionCode = withContext(Dispatchers.IO) {
            app.versionCode
                ?: installedAppRepository.get(app.currentPackageName)
                    ?.takeIf { it.version == app.version }?.versionCode
                ?: savedInfo?.versionCodeFor(app.version)
                ?: installedInfo?.versionCodeFor(app.version)
                ?: app.repatchSourcePath?.let(::File)?.takeIf(File::isFile)
                    ?.let(pm::getPackageInfo)
                    ?.takeIf { info ->
                        info.packageName == app.originalPackageName ||
                            info.packageName == devicePackageName
                    }?.versionCodeFor(app.version)
        }
        displayedVersionCode?.let { code ->
            installedAppRepository.rememberVersionCode(app, code)
        }
        customInstallerLabel = if (
            app.installType == InstallType.CUSTOM && installedInfo != null
        ) {
            withContext(Dispatchers.IO) {
                pm.getInstallerLabel(
                    devicePackageName,
                    app.customInstallerPackageName
                )
            }
        } else {
            null
        }
        hasSavedCopy = savedFile != null
        savedApkAbiLabel = withContext(Dispatchers.IO) {
            savedFile?.savedApkAbiLabel(context)
        }

        val installedLabel = installedInfo?.let { info ->
            runCatching { with(pm) { info.label() } }.getOrNull()
        }
        val fallbackPackageName = if (app.installType == InstallType.SAVED) {
            app.originalPackageName.takeIf { it.isNotBlank() }
                ?: savedAppBasePackage(app.currentPackageName)
        } else {
            app.currentPackageName
        }
        appLabel = archiveLabel
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: installedLabel
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
            ?: fallbackPackageName

        if (installedInfo != null) {
            isInstalledOnDevice = true
            appInfo = displayInfo ?: installedInfo
        } else {
            isInstalledOnDevice = false
            appInfo = savedInfo
        }
    }

    private val packageChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_PACKAGE_ADDED,
                Intent.ACTION_PACKAGE_REPLACED -> {
                    val pkg = intent.data?.schemeSpecificPart ?: return
                    val currentApp = installedApp ?: return
                    if (pkg != resolveDevicePackageNameFromState(currentApp)) return

                    if (pendingExternalInstall != null) {
                        handleExternalInstallSuccess(pkg)
                    } else {
                        viewModelScope.launch { refreshAppState(currentApp) }
                    }
                }

                Intent.ACTION_PACKAGE_REMOVED -> {
                    if (intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return
                    val pkg = intent.data?.schemeSpecificPart ?: return
                    val currentApp = installedApp ?: return
                    if (pkg != resolveDevicePackageNameFromState(currentApp)) return
                    viewModelScope.launch {
                        refreshAppState(currentApp)
                    }
                }
            }
        }
    }.also {
        ContextCompat.registerReceiver(
            context,
            it,
            IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addDataScheme("package")
            },
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onCleared() {
        super.onCleared()
        context.unregisterReceiver(packageChangeReceiver)
        pendingExternalInstall?.let(installerManager::cleanup)
        pendingExternalInstall = null
        launchedActivity = null
        internalInstallTimeoutJob?.cancel()
        externalInstallTimeoutJob?.cancel()
        externalInstallTimeoutJob = null
        internalInstallTimeoutJob = null
        externalInstallBaseline = null
        externalInstallStartTime = null
        expectedInstallSignature = null
        baselineInstallSignature = null
        stopInstallProgressToasts()
    }

    fun clearInstallResult() {
        installResult = null
    }

    enum class ReplaceSavedBundleResult {
        SUCCESS,
        APP_NOT_FOUND,
        TARGET_NOT_FOUND,
        INCOMPATIBLE,
        FAILED
    }

    suspend fun replaceSavedBundle(
        currentUid: Int,
        targetUid: Int,
        requiredPatchesLowercase: Set<String>,
        allowIncompatible: Boolean = false,
        displaced: PatchProfilePayload.Bundle? = null,
    ): ReplaceSavedBundleResult = withContext(Dispatchers.Default) {
        val entryKey = installedApp?.takeIf { it.installType == InstallType.SAVED }?.currentPackageName
            ?: return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND
        if (requiredPatchesLowercase.isEmpty() && !allowIncompatible) {
            return@withContext ReplaceSavedBundleResult.INCOMPATIBLE
        }

        if (!allowIncompatible) {
            val bundleInfoSnapshot = patchBundleRepository.bundleInfoFlow.first()
            val targetInfo = bundleInfoSnapshot[targetUid]
                ?: return@withContext ReplaceSavedBundleResult.INCOMPATIBLE
            val availablePatches = targetInfo.patches.profileSignature().acceptedKeys
            if (!requiredPatchesLowercase.all { it in availablePatches }) {
                return@withContext ReplaceSavedBundleResult.INCOMPATIBLE
            }
        }

        val sourcesList = patchBundleRepository.sources.first()
        val targetSource = sourcesList.firstOrNull { it.uid == targetUid }
            ?: return@withContext ReplaceSavedBundleResult.TARGET_NOT_FOUND

        // Resolve the stored pair again. The screen holds remapped IDs, not database IDs.
        val bundleInfoSnapshot = patchBundleRepository.allBundlesInfoFlow.first()
        val app = installedAppRepository.get(entryKey)?.takeIf { it.installType == InstallType.SAVED }
            ?: return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND
        val stored = installedAppRepository.getAppliedPatches(entryKey)
        val (payload, selection) = app.selectionPayload?.resolveSavedSelection(
            stored, sourcesList, bundleInfoSnapshot.toSignatureMap()
        ) ?: (null to stored)
        val updatedSelection = selection.toMutableMap()
        // A displaced record does not own its old UID. Another live bundle may now own that row.
        val repairedPayload = if (displaced == null) null else {
            payload?.repairDisplacedSource(displaced, targetSource, sourcesList)
                ?: return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND
        }
        val removedPatches = displaced?.patches?.toSet() ?: updatedSelection.remove(currentUid).orEmpty()
        if (removedPatches.isEmpty()) {
            return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND
        }
        val merged = updatedSelection[targetUid]?.toMutableSet() ?: mutableSetOf()
        merged.addAll(removedPatches)
        if (merged.isNotEmpty()) {
            updatedSelection[targetUid] = merged
        } else {
            updatedSelection.remove(targetUid)
        }

        val updatedPayload = repairedPayload ?: payload?.repairAppliedSource(currentUid, targetSource, sourcesList)
            ?: updatedSelection.toPayload(sourcesList, bundleInfoSnapshot)
            ?: return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND
        val sourceIds = sourcesList.mapTo(mutableSetOf()) { it.uid }
        val saved = installedAppRepository.repairSavedSelection(
            app, stored, updatedPayload, updatedSelection.filterKeys { it in sourceIds }
        )
        if (!saved) return@withContext ReplaceSavedBundleResult.APP_NOT_FOUND

        withContext(Dispatchers.Main) {
            if (installedApp?.currentPackageName == entryKey) {
                installedApp = app.copy(selectionPayload = updatedPayload)
                appliedPatches = updatedSelection
            }
        }

        ReplaceSavedBundleResult.SUCCESS
    }

    fun setSignatureInjectionEnabled(enabled: Boolean) {
        val entryKey = installedApp?.currentPackageName ?: return
        viewModelScope.launch {
            val updated = installedAppRepository.updateSignatureWorkflow(entryKey, enabled)
            if (updated != null && installedApp?.currentPackageName == entryKey) {
                // The repository returned the original IDs. Do not pair them with a cached UID swap.
                appliedPatches = null
                installedApp = updated
                currentAppliedSelection(updated)
            }
        }
    }

    fun dismissSignatureMismatchPrompt() {
        signatureMismatchPackage = null
        pendingSignatureMismatchPackage = null
        pendingInstallToken = null
    }

    fun confirmSignatureMismatchInstall() {
        val targetPackage = pendingSignatureMismatchPackage ?: return
        val retryToken = pendingInstallToken
        signatureMismatchPackage = null
        pendingSignatureMismatchPackage = null
        pendingInstallToken = null
        stopInstallProgressToasts()
        deferUninstallProgressToasts = true
        startUninstallProgressToasts()
        viewModelScope.launch {
            when (val result = runAckpineUninstall(targetPackage)) {
                is Session.State.Failed<UninstallFailure> -> {
                    stopUninstallProgressToasts()
                    if (result.failure is UninstallFailure.Aborted) return@launch
                    val failureMessage = context.getString(
                        R.string.uninstall_app_fail,
                        result.failure.message.orEmpty()
                    )
                    context.toast(failureMessage)
                    markUninstallFailure(failureMessage)
                }

                Session.State.Succeeded -> {
                    stopUninstallProgressToasts()
                    installSavedApp(retryToken)
                }
            }
        }
    }

    companion object {
        private const val EXTERNAL_INSTALL_TIMEOUT_MS = 60_000L
        private const val EXTERNAL_INSTALLER_RESULT_GRACE_MS = 1500L
        private const val EXTERNAL_INSTALLER_POST_CLOSE_TIMEOUT_MS = 30_000L
        private const val INSTALL_MONITOR_POLL_MS = 1000L
    }
}

sealed class InstallResult {
    data class Success(val message: String) : InstallResult()
    data class Failure(val message: String) : InstallResult()
    data class UninstallError(val message: String) : InstallResult()
}
