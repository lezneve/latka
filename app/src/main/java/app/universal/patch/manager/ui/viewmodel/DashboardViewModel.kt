package app.universal.patch.manager.ui.viewmodel

import android.annotation.SuppressLint
import android.app.Application
import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.universal.patch.manager.BuildConfig
import app.universal.patch.manager.R
import app.universal.patch.manager.data.platform.NetworkInfo
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.domain.repository.AnnouncementRepository
import app.universal.patch.manager.domain.repository.DownloaderPluginRepository
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.domain.repository.PatcherRuntimePluginRepository
import app.universal.patch.manager.network.api.UpmAPI
import app.universal.patch.manager.network.dto.ReVancedAnnouncement
import app.universal.patch.manager.network.dto.ReVancedAsset
import app.universal.patch.manager.patcher.patch.ReseamBundleFormat
import app.universal.patch.manager.util.PM
import app.universal.patch.manager.util.PatchBundleFileIntent
import app.universal.patch.manager.util.PatchBundleFileIntentParser
import app.universal.patch.manager.util.PatchBundleFileManifest
import app.universal.patch.manager.util.announcementTagKey
import app.universal.patch.manager.util.uiSafe
import app.universal.patch.manager.util.withRepeatingToast
import java.io.File
import java.io.FileInputStream
import java.io.FileNotFoundException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal enum class NewPluginNotification {
    DOWNLOADER,
    PATCHER_RUNTIME
}

private data class NewPluginNotificationOrder(
    val notification: NewPluginNotification,
    val firstInstallTime: Long
)

data class PatchBundleFileImportState(
    val fileIntent: PatchBundleFileIntent,
    val manifest: PatchBundleFileManifest? = null
)

class DashboardViewModel(
    private val app: Application,
    private val patchBundleRepository: PatchBundleRepository,
    private val downloaderPluginRepository: DownloaderPluginRepository,
    private val patcherRuntimePluginRepository: PatcherRuntimePluginRepository,
    private val announcementRepository: AnnouncementRepository,
    private val reVancedAPI: UpmAPI,
    private val networkInfo: NetworkInfo,
    val prefs: PreferencesManager,
    private val pm: PM,
) : ViewModel() {
    val availablePatches =
        patchBundleRepository.enabledBundlesInfoFlow.map { it.values.sumOf { bundle -> bundle.patches.size } }
    val patchBundlesLoading = patchBundleRepository.reloadInProgress
    val bundleUpdateProgress = patchBundleRepository.bundleUpdateProgress
    val bundleImportProgress = patchBundleRepository.bundleImportProgress
    private val contentResolver: ContentResolver = app.contentResolver

    internal val newPluginNotifications = combine(
        downloaderPluginRepository.newPluginPackageNames,
        patcherRuntimePluginRepository.newPluginPackageNames
    ) { downloaderPackageNames, patcherRuntimePackageNames ->
        listOfNotNull(
            newPluginNotificationOrder(
                notification = NewPluginNotification.DOWNLOADER,
                packageNames = downloaderPackageNames
            ),
            newPluginNotificationOrder(
                notification = NewPluginNotification.PATCHER_RUNTIME,
                packageNames = patcherRuntimePackageNames
            )
        )
            .sortedWith(
                compareBy<NewPluginNotificationOrder> { it.firstInstallTime }
                    .thenBy { it.notification.ordinal }
            )
            .map { it.notification }
    }.flowOn(Dispatchers.IO)

    /**
     * Android 11 kills the app process after granting the "install apps" permission, which is a problem for the patcher screen.
     * This value is true when the conditions that trigger the bug are met.
     *
     * See: https://github.com/ReVanced/revanced-manager/issues/2138
     */
    val android11BugActive get() = Build.VERSION.SDK_INT == Build.VERSION_CODES.R && !pm.canInstallPackages()

    var updatedManagerRelease: ReVancedAsset? by mutableStateOf(null)
        private set
    val updatedManagerVersion: String?
        get() = updatedManagerRelease?.version
    var unreadAnnouncement: ReVancedAnnouncement? by mutableStateOf(null)
        private set
    var pendingPatchBundleFileImport: PatchBundleFileImportState? by mutableStateOf(null)
        private set
    private var patchBundleFileManifestJob: Job? = null

    private val bundleListEventsChannel = Channel<BundleListViewModel.Event>()
    val bundleListEventsFlow = bundleListEventsChannel.receiveAsFlow()

    private val openSourcesTabChannel = Channel<Unit>(Channel.BUFFERED)
    val openSourcesTabFlow = openSourcesTabChannel.receiveAsFlow()

    init {
        viewModelScope.launch { observeManagerUpdates() }
        viewModelScope.launch {
            prefs.announcementSystemEnabled.flow.collect { enabled ->
                if (!enabled) {
                    unreadAnnouncement = null
                }
            }
        }
    }

    fun requestOpenSourcesTab() {
        openSourcesTabChannel.trySend(Unit)
    }

    private fun newPluginNotificationOrder(
        notification: NewPluginNotification,
        packageNames: Set<String>
    ): NewPluginNotificationOrder? {
        if (packageNames.isEmpty()) return null

        val firstInstallTime = packageNames
            .mapNotNull { packageName ->
                pm.getPackageInfo(packageName)
                    ?.firstInstallTime
                    ?.takeIf { it > 0L }
            }
            .minOrNull()
            ?: Long.MAX_VALUE
        return NewPluginNotificationOrder(notification, firstInstallTime)
    }

    fun ignoreNewDownloaderPlugins() = viewModelScope.launch {
        downloaderPluginRepository.acknowledgeAllNewPlugins()
    }

    fun ignoreNewPatcherRuntimePlugins() = viewModelScope.launch {
        patcherRuntimePluginRepository.acknowledgeAllNewPlugins()
    }

    private suspend fun observeManagerUpdates() {
        prefs.enableManagerPrereleasesForVersion(BuildConfig.VERSION_NAME)
        observeManagerUpdateChannel(
            prefs.useManagerPrereleases.flow, prefs.managerAutoUpdates.flow,
            invalidate = { updatedManagerRelease = null },
            check = { channel ->
                if (networkInfo.isConnected()) runCatching { reVancedAPI.getAppUpdate(channel) } else null
            },
            publish = { result ->
                if (result != null) uiSafe(app, R.string.failed_to_check_updates, "Failed to check for updates") {
                    updatedManagerRelease = result.getOrThrow()
                    if (updatedManagerRelease == null && prefs.viewedManagerUpdateVersion.get().isNotEmpty()) {
                        prefs.viewedManagerUpdateVersion.update("")
                    }
                }
            }
        )
    }

    fun refreshAnnouncements(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            checkForAnnouncements(forceRefresh)
        }
    }

    private suspend fun checkForAnnouncements(forceRefresh: Boolean = false) {
        if (!prefs.announcementSystemEnabled.get() || !networkInfo.isConnected()) {
            unreadAnnouncement = null
            return
        }

        uiSafe(app, R.string.failed_to_check_announcements, "Failed to check for announcements") {
            val announcements = withContext(Dispatchers.IO) {
                announcementRepository.getAnnouncements(forceRefresh = forceRefresh)
            } ?: return@uiSafe

            if (!prefs.announcementSystemEnabled.get()) {
                unreadAnnouncement = null
                return@uiSafe
            }

            val readAnnouncements = prefs.readAnnouncements.get()
            if (readAnnouncements.isEmpty()) {
                prefs.readAnnouncements.update(announcements.mapTo(mutableSetOf()) { it.id.toString() })
                return@uiSafe
            }

            unreadAnnouncement = announcements.firstOrNull { announcement ->
                val notArchived = announcement.archivedAt
                    ?.toEpochMilliseconds()
                    ?.let { it > System.currentTimeMillis() }
                    ?: true
                val relevantTag = announcement.tags.any { tag ->
                    val normalized = announcementTagKey(tag)
                    normalized.contains("revanced") || normalized.contains("manager")
                }
                val unread = announcement.id.toString() !in readAnnouncements
                notArchived && relevantTag && unread
            }
        }
    }

    fun markUnreadAnnouncementRead() {
        viewModelScope.launch {
            unreadAnnouncement?.let { announcement ->
                prefs.edit {
                    prefs.readAnnouncements += announcement.id.toString()
                }
            }
            unreadAnnouncement = null
        }
    }

    fun markAnnouncementRead(id: Long) {
        viewModelScope.launch {
            prefs.edit {
                prefs.readAnnouncements += id.toString()
            }
            if (unreadAnnouncement?.id == id) {
                unreadAnnouncement = null
            }
        }
    }

    fun setShowManagerUpdateDialogOnLaunch(value: Boolean) {
        viewModelScope.launch {
            prefs.showManagerUpdateDialogOnLaunch.update(value)
        }
    }

    private fun sendEvent(event: BundleListViewModel.Event) {
        viewModelScope.launch { bundleListEventsChannel.send(event) }
    }

    fun cancelSourceSelection() = sendEvent(BundleListViewModel.Event.CANCEL)
    fun updateSources() = sendEvent(BundleListViewModel.Event.UPDATE_SELECTED)
    fun deleteSources() = sendEvent(BundleListViewModel.Event.DELETE_SELECTED)
    fun disableSources() = sendEvent(BundleListViewModel.Event.DISABLE_SELECTED)

    private suspend fun <T> withPersistentImportToast(block: suspend () -> T): T =
        app.withRepeatingToast(R.string.import_patch_bundles_in_progress, repeatIntervalMillis = 1_750L, block = block)

    // Code adapted from Morphe, see third-party/NOTICE for more information
    // https://github.com/MorpheApp/morphe-manager/blob/6688aa17ea35b5ab398a3c1922be13626290cbf1/app/src/main/java/app/morphe/manager/ui/viewmodel/HomeViewModel.kt#L201-L226
    fun preparePatchBundleFileImport(fileIntent: PatchBundleFileIntent) {
        patchBundleFileManifestJob?.cancel()
        pendingPatchBundleFileImport = PatchBundleFileImportState(fileIntent)
        patchBundleFileManifestJob = viewModelScope.launch {
            val manifest = withContext(Dispatchers.IO) {
                PatchBundleFileIntentParser.readManifest(contentResolver, fileIntent.uri)
            }
            if (pendingPatchBundleFileImport?.fileIntent == fileIntent) {
                pendingPatchBundleFileImport = PatchBundleFileImportState(fileIntent, manifest)
            }
        }
    }

    fun confirmPatchBundleFileImport() {
        val fileIntent = pendingPatchBundleFileImport?.fileIntent ?: return
        dismissPatchBundleFileImport()
        createLocalSource(fileIntent.uri)
    }

    fun dismissPatchBundleFileImport() {
        patchBundleFileManifestJob?.cancel()
        patchBundleFileManifestJob = null
        pendingPatchBundleFileImport = null
    }

    @SuppressLint("Recycle")
    fun createLocalSource(patchBundle: Uri) = viewModelScope.launch {
        withContext(NonCancellable) {
            withPersistentImportToast {
                val permissionFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                var persistedPermission = false
                val size = runCatching {
                    contentResolver.openFileDescriptor(patchBundle, "r")?.use { it.statSize.takeIf { sz -> sz > 0 } }
                        ?: contentResolver.query(patchBundle, arrayOf(OpenableColumns.SIZE), null, null, null)
                            ?.use { cursor ->
                                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                                if (index != -1 && cursor.moveToFirst()) cursor.getLong(index) else null
                            }
                }.getOrNull()?.takeIf { it > 0L }
                try {
                    contentResolver.takePersistableUriPermission(patchBundle, permissionFlags)
                    persistedPermission = true
                } catch (_: SecurityException) {
                    // Provider may not support persistable permissions; fall back to transient grant.
                }

                try {
                    val displayName = runCatching {
                        contentResolver.query(patchBundle, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                            ?.use { cursor ->
                                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                if (index != -1 && cursor.moveToFirst()) cursor.getString(index) else null
                            }
                    }.getOrNull() ?: patchBundle.lastPathSegment
                    val sourceNameHint = if (runCatching { contentResolver.getType(patchBundle) }.getOrNull() ==
                        ReseamBundleFormat.MIME_TYPE
                    ) "bundle.reseam" else displayName
                    patchBundleRepository.createLocal(size, sourceNameHint) {
                        contentResolver.openInputStream(patchBundle)
                            ?: throw FileNotFoundException("Unable to open $patchBundle")
                    }
                } finally {
                    if (persistedPermission) {
                        try {
                            contentResolver.releasePersistableUriPermission(patchBundle, permissionFlags)
                        } catch (_: SecurityException) {
                            // Ignore if provider revoked or already released.
                        }
                    }
                }
            }
        }
    }

    fun createRemoteSource(apiUrl: String, autoUpdate: Boolean, searchUpdate: Boolean) = viewModelScope.launch {
        withContext(NonCancellable) {
            patchBundleRepository.createRemote(
                apiUrl,
                searchUpdate,
                autoUpdate,
                showInAppProgress = true,
            )
        }
    }

    fun setPatchBundleImportAutoUpdate(value: Boolean) =
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                prefs.patchBundleImportAutoUpdate.update(value)
            }
        }

    fun setPatchBundleImportSearchUpdate(value: Boolean) =
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) {
                prefs.patchBundleImportSearchUpdate.update(value)
            }
        }

    fun createLocalSourceFromFile(path: String) = viewModelScope.launch {
        withContext(NonCancellable) {
            withPersistentImportToast {
                val file = File(path)
                val length = file.length().takeIf { it > 0L }
                patchBundleRepository.createLocal(length, file.name) {
                    FileInputStream(file)
                }
            }
        }
    }
}
