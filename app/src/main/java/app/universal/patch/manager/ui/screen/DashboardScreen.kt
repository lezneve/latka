package app.universal.patch.manager.ui.screen

import app.universal.patch.manager.ui.theme.withClassicCorner
import app.universal.patch.manager.ui.theme.restingShadow
import app.universal.patch.manager.ui.component.design.LinearProgressIndicator
import app.universal.patch.manager.ui.component.design.CircularProgressIndicator
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.theme.LocalExpressiveDesign
import app.universal.patch.manager.util.withHapticFeedback
import app.universal.patch.manager.ui.component.persistentControls
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DeviceHub
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.universal.patch.manager.R
import app.universal.patch.manager.data.platform.Filesystem
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.domain.batch.selectedBatchTargetIdentifiers
import app.universal.patch.manager.patcher.aapt.Aapt
import app.universal.patch.manager.ui.model.navigation.Announcement
import app.universal.patch.manager.ui.component.AlertDialogExtended
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.AppLabel
import app.universal.patch.manager.ui.component.AppTopBar
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Source
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import app.universal.patch.manager.domain.repository.PatcherRuntimePluginRepository
import app.universal.patch.manager.network.runtime.PatcherRuntimeKind
import app.universal.patch.manager.ui.component.AppVersion
import app.universal.patch.manager.ui.component.AvailableUpdateDialog
import app.universal.patch.manager.ui.screen.dashboard.FlatSearchField
import app.universal.patch.manager.ui.screen.dashboard.HomeTabScreen
import app.universal.patch.manager.ui.screen.dashboard.PatchProfilesDialog
import app.universal.patch.manager.ui.component.CheckedFilterChip
import app.universal.patch.manager.ui.component.DownloadProgressBanner
import app.universal.patch.manager.ui.component.FullscreenDialog
import app.universal.patch.manager.ui.component.InterceptBackHandler
import app.universal.patch.manager.ui.component.LoadingIndicator
import app.universal.patch.manager.ui.component.NotificationCard
import app.universal.patch.manager.ui.component.ConfirmDialog
import app.universal.patch.manager.ui.component.ExportSavedApkFileNameDialog
import app.universal.patch.manager.ui.component.NonSuggestedVersionDialog
import app.universal.patch.manager.ui.component.TransparentLoadingDialog
import app.universal.patch.manager.ui.component.UniversalFallbackVersionDialog
import app.universal.patch.manager.ui.component.bundle.BundleTopBar
import app.universal.patch.manager.ui.component.bundle.ImportPatchBundleDialog
import app.universal.patch.manager.ui.component.bundle.PatchBundleFileImportDialog
import app.universal.patch.manager.ui.component.haptics.HapticFloatingActionButton
import app.universal.patch.manager.ui.component.haptics.HapticTab
import app.universal.patch.manager.ui.component.patches.PathSelectorDialog
import app.universal.patch.manager.ui.component.RememberedCreateDocument
import app.universal.patch.manager.ui.component.RememberedGetContent
import app.universal.patch.manager.ui.component.RememberedOpenDocumentTree
import app.universal.patch.manager.ui.component.toPickerDirectoryUri
import app.universal.patch.manager.ui.viewmodel.DashboardViewModel
import app.universal.patch.manager.ui.viewmodel.InstalledAppInfoViewModel
import app.universal.patch.manager.ui.viewmodel.MainViewModel
import app.universal.patch.manager.ui.model.SelectedApp
import app.universal.patch.manager.ui.viewmodel.PatchProfileLaunchData
import app.universal.patch.manager.ui.viewmodel.PatchProfilesViewModel
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.domain.repository.PatchBundleRepository.BundleUpdatePhase
import app.universal.patch.manager.domain.repository.PatchBundleRepository.BundleImportPhase
import app.universal.patch.manager.ui.viewmodel.InstalledAppsViewModel
import app.universal.patch.manager.data.room.apps.installed.InstalledApp
import app.universal.patch.manager.network.downloader.LoadedDownloaderPlugin
import app.universal.patch.manager.ui.viewmodel.AppSelectorViewModel
import app.universal.patch.manager.ui.viewmodel.BundleListViewModel
import app.universal.patch.manager.ui.model.InstalledAppAction
import app.universal.patch.manager.ui.viewmodel.InstallResult
import app.universal.patch.manager.ui.viewmodel.MountWarningAction
import app.universal.patch.manager.ui.viewmodel.MountWarningReason
import app.universal.patch.manager.ui.viewmodel.NewPluginNotification
import app.universal.patch.manager.util.RequestInstallAppsContract
import app.universal.patch.manager.util.AppInfo
import app.universal.patch.manager.util.BundleDeepLink
import app.universal.patch.manager.util.PatchBundleFileIntent
import app.universal.patch.manager.util.EventEffect
import app.universal.patch.manager.util.ExportNameFormatter
import app.universal.patch.manager.util.FilenameUtils
import app.universal.patch.manager.util.PatchBundleExportData
import app.universal.patch.manager.util.PatchedAppExportData
import app.universal.patch.manager.util.isAllowedApkFile
import app.universal.patch.manager.util.isAllowedPatchBundleFile
import app.universal.patch.manager.util.isAllowedSplitArchiveFile
import app.universal.patch.manager.util.PM
import app.universal.patch.manager.util.savedAppBasePackage
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.data.room.apps.installed.InstallType
import java.io.File
import java.nio.file.Files
import java.nio.file.Path
import java.util.Locale
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.math.abs
import app.universal.patch.manager.ui.component.CenteredDialogTitle

enum class DashboardPage(
    val titleResId: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector
) {
    HOME(R.string.tab_home, Icons.Outlined.Home, Icons.Filled.Home),
    APPS(R.string.tab_apps, Icons.Outlined.Apps, Icons.Filled.Apps),
    SOURCES(R.string.tab_sources, Icons.Outlined.Source, Icons.Filled.Source),
}

private enum class BundleProgressBannerType {
    IMPORT,
    UPDATE,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: DashboardViewModel = koinViewModel(),
    mainVm: MainViewModel = koinViewModel(),
    onAppSelectorClick: () -> Unit,
    onBatchQueueClick: () -> Unit,
    onStorageSelect: (SelectedApp.Local) -> Unit,
    onSettingsClick: () -> Unit,
    onUpdateClick: () -> Unit,
    onAnnouncementsClick: () -> Unit,
    onDownloaderPluginClick: () -> Unit,
    onPatcherRuntimePluginClick: () -> Unit,
    onBundleDiscoveryClick: () -> Unit,
    onAppClick: (String, InstalledAppAction?) -> Unit,
    onBatchPatch: (List<String>) -> Unit,
    onUpdatePatchedApp: (List<String>) -> Unit,
    onAnnouncementClick: (Announcement.Payload) -> Unit,
    onProfileLaunch: (PatchProfileLaunchData) -> Unit,
    bundleDeepLink: BundleDeepLink? = null,
    onBundleDeepLinkConsumed: () -> Unit = {},
    patchBundleFileIntent: PatchBundleFileIntent? = null,
    onPatchBundleFileIntentConsumed: () -> Unit = {}
) {
    val installedAppsViewModel: InstalledAppsViewModel = koinViewModel()
    val patchProfilesViewModel: PatchProfilesViewModel = koinViewModel()
    val patchBundleRepository: PatchBundleRepository = koinInject()
    val runtimeRepository: PatcherRuntimePluginRepository = koinInject()
    val pm: PM = koinInject()
    val installedApps by installedAppsViewModel.apps.collectAsStateWithLifecycle(initialValue = emptyList())
    val loadedRuntimes by runtimeRepository.loadedRuntimes.collectAsStateWithLifecycle(initialValue = emptyMap())
    val hasBundleSources by patchBundleRepository.hasSources.collectAsStateWithLifecycle(false)
    var appsSearchQuery by rememberSaveable { mutableStateOf("") }
    var bundlesSearchActive by rememberSaveable { mutableStateOf(false) }
    var bundlesSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSourceCount by rememberSaveable { mutableIntStateOf(0) }
    var selectedSourcesHasEnabled by rememberSaveable { mutableStateOf(true) }
    var showPatchProfilesDialog by rememberSaveable { mutableStateOf(false) }
    var showAppsOverflowMenu by remember { mutableStateOf(false) }
    var showSourcesOverflowMenu by remember { mutableStateOf(false) }
    val storageVm: AppSelectorViewModel = koinViewModel()
    val bundleListViewModel: BundleListViewModel = koinViewModel()
    val fs = koinInject<Filesystem>()
    val prefs: PreferencesManager = koinInject()
    val savedAppsEnabled by prefs.enableSavedApps.getAsState()
    val viewedManagerUpdateVersion by prefs.viewedManagerUpdateVersion.getAsState()
    val showManagerUpdateChangelog by prefs.showManagerUpdateChangelog.getAsState()
    val useCustomFilePicker by prefs.useCustomFilePicker.getAsState()
    val announcementSystemEnabled by prefs.announcementSystemEnabled.getAsState()
    val exportFormat by prefs.patchedAppExportFormat.getAsState()
    val dashboardApkInputDirectory by prefs.dashboardApkInputLastDirectory.getAsState()
    val dashboardQuickExportDirectory by prefs.dashboardQuickExportLastDirectory.getAsState()
    val rootMountDiagnosticsExportDirectory by
        prefs.rootMountDiagnosticsExportLastDirectory.getAsState()
    val dashboardBundleInputDirectory by prefs.dashboardBundleInputLastDirectory.getAsState()
    val dashboardSavedAppsExportDirectory by
        prefs.dashboardSavedAppsExportLastDirectory.getAsState()
    val patchBundleImportAutoUpdate by prefs.patchBundleImportAutoUpdate.getAsState()
    val patchBundleImportSearchUpdate by prefs.patchBundleImportSearchUpdate.getAsState()
    val bundleImportBannerCollapsed by prefs.dashboardBundleImportBannerCollapsed.getAsState()
    val bundleUpdateBannerCollapsed by prefs.dashboardBundleUpdateBannerCollapsed.getAsState()
    val installerManager: InstallerManager = koinInject()
    val bundlesSelectable by remember { derivedStateOf { selectedSourceCount > 0 } }
    val availablePatches by vm.availablePatches.collectAsStateWithLifecycle(0)
    val patchBundlesLoading by vm.patchBundlesLoading.collectAsStateWithLifecycle()
    val manualBundleUpdates by bundleListViewModel.manualUpdateInfo.collectAsStateWithLifecycle(emptyMap())
    val newPluginNotifications by vm.newPluginNotifications.collectAsStateWithLifecycle(emptyList())
    val storageRoots = remember { fs.storageRoots() }
    val appInputEnabled = !patchBundlesLoading
    EventEffect(flow = storageVm.storageSelectionFlow) { selected ->
        storageVm.consumeStorageSelectionResult()
        onStorageSelect(selected)
    }
    var showStorageDialog by rememberSaveable { mutableStateOf(false) }
    val pickerScope = rememberCoroutineScope()
    val (permissionContract, permissionName) = remember { fs.permissionContract() }
    val permissionLauncher =
        rememberLauncherForActivityResult(permissionContract) { granted ->
            if (granted) {
                showStorageDialog = true
            }
        }
    val openStorageDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedGetContent {
            dashboardApkInputDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        if (uri != null) {
            pickerScope.launch {
                prefs.dashboardApkInputLastDirectory.update(uri.toPickerDirectoryUri().toString())
                storageVm.handleStorageResult(uri)
            }
        }
    }
    val openStoragePicker = {
        if (useCustomFilePicker) {
            if (fs.hasStoragePermission()) {
                showStorageDialog = true
            } else {
                permissionLauncher.launch(permissionName)
            }
        } else {
            openStorageDocumentLauncher.launch("application/*")
        }
    }
    val androidContext = LocalContext.current
    val composableScope = rememberCoroutineScope()
    var showBundleOrderDialog by rememberSaveable { mutableStateOf(false) }
    var showAppsOrderDialog by rememberSaveable { mutableStateOf(false) }
    var activeDashboardPage by rememberSaveable { mutableStateOf(DashboardPage.HOME) }
    val uiPage = activeDashboardPage

    var highlightBundleUid by rememberSaveable { mutableStateOf<Int?>(null) }
    val appsSelectionActive = installedAppsViewModel.selectedApps.isNotEmpty()
    val selectedAppCount = installedAppsViewModel.selectedApps.size
    fun clearSelectionForPage(page: DashboardPage) {
        when (page) {
            DashboardPage.APPS -> {
                installedAppsViewModel.clearSelection()
                showAppsOrderDialog = false
            }
            DashboardPage.SOURCES -> {
                bundleListViewModel.handleEvent(BundleListViewModel.Event.CANCEL)
                selectedSourceCount = 0
                selectedSourcesHasEnabled = true
                showBundleOrderDialog = false
            }
            DashboardPage.HOME -> Unit
        }
    }
    fun selectPage(page: DashboardPage) {
        if (activeDashboardPage != page) {
            clearSelectionForPage(activeDashboardPage)
            bundlesSearchActive = false
            bundlesSearchQuery = ""
            activeDashboardPage = page
        }
    }
    EventEffect(flow = vm.openSourcesTabFlow) {
        selectPage(DashboardPage.SOURCES)
    }
    var quickActionPackage by remember { mutableStateOf<String?>(null) }
    var pendingQuickAction by remember { mutableStateOf<InstalledAppAction?>(null) }
    var showQuickExportPicker by remember { mutableStateOf(false) }
    var quickExportDialogState by remember { mutableStateOf<QuickExportDialogState?>(null) }
    var pendingQuickExportConfirmation by remember { mutableStateOf<PendingQuickExportConfirmation?>(null) }
    var quickExportInProgress by remember { mutableStateOf(false) }
    var showQuickDeleteDialog by remember { mutableStateOf(false) }
    var quickDeleteIsEntry by remember { mutableStateOf(false) }
    var quickDeleteApp by remember { mutableStateOf<InstalledApp?>(null) }
    var showQuickSavedUninstallDialog by remember { mutableStateOf(false) }
    var showQuickRootDiagnosticsActionsDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickRootDiagnosticsExportPicker by rememberSaveable { mutableStateOf(false) }
    var quickRootDiagnosticsExportFileDialogState by remember {
        mutableStateOf<QuickRootDiagnosticsExportDialogState?>(null)
    }
    var pendingQuickRootDiagnosticsExportConfirmation by remember {
        mutableStateOf<PendingQuickRootDiagnosticsExportConfirmation?>(null)
    }
    var quickRootDiagnosticsExportInProgress by rememberSaveable { mutableStateOf(false) }
    var pendingQuickRootDiagnosticsFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var showQuickMixedBundleDialog by remember { mutableStateOf(false) }
    var showQuickMixedRevancedPatcherDialog by remember { mutableStateOf(false) }
    var pendingRepatchSourceWarning by remember {
        mutableStateOf<Pair<String?, () -> Unit>?>(null)
    }

    // The batch patcher already reruns an app with its saved patches, so one tap needs no new flow.
    fun updatePatchedApp(app: InstalledApp) {
        val targets = selectedBatchTargetIdentifiers(installedApps, setOf(app.currentPackageName))
        if (targets.isNotEmpty()) onUpdatePatchedApp(targets)
    }

    fun runRepatchOrWarn(app: InstalledApp, action: () -> Unit) {
        val sourcePath = app.repatchSourcePath
        val sourceAvailable = sourcePath
            ?.takeIf(String::isNotBlank)
            ?.let(::File)
            ?.isFile == true
        if (sourceAvailable) {
            action()
        } else {
            pendingRepatchSourceWarning = sourcePath to action
        }
    }

    LaunchedEffect(announcementSystemEnabled) {
        if (announcementSystemEnabled) {
            vm.refreshAnnouncements(forceRefresh = true)
        }
    }

    InterceptBackHandler(
        enabled = activeDashboardPage != DashboardPage.HOME || appsSelectionActive || bundlesSelectable
    ) {
        when (activeDashboardPage) {
            DashboardPage.HOME -> (androidContext as? Activity)?.finish()
            DashboardPage.APPS -> {
                if (appsSelectionActive) {
                    installedAppsViewModel.clearSelection()
                } else {
                    selectPage(DashboardPage.HOME)
                }
            }
            DashboardPage.SOURCES -> {
                if (bundlesSelectable) {
                    vm.cancelSourceSelection()
                } else {
                    selectPage(DashboardPage.HOME)
                }
            }
        }
    }

    val quickActionApp = remember(quickActionPackage, installedApps) {
        quickActionPackage?.let { pkg -> installedApps.firstOrNull { it.currentPackageName == pkg } }
    }
    val quickActionViewModel = quickActionPackage?.let { pkg ->
        koinViewModel<InstalledAppInfoViewModel>(key = "quick-action-$pkg") { parametersOf(pkg) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(
        lifecycleOwner,
        installedAppsViewModel,
        announcementSystemEnabled,
        vm,
    ) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                installedAppsViewModel.refreshDeviceAndMountState()
                if (announcementSystemEnabled) {
                    vm.refreshAnnouncements(forceRefresh = true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    SideEffect {
        quickActionViewModel?.onBackClick = {}
    }

    val quickRootDiagnosticsPermissionLauncher =
        rememberLauncherForActivityResult(permissionContract) { granted ->
            if (granted) {
                showQuickRootDiagnosticsExportPicker = true
            }
        }
    val quickRootDiagnosticsDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedCreateDocument("text/plain") {
            rootMountDiagnosticsExportDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        val actionViewModel = quickActionViewModel
        if (uri != null && actionViewModel != null) {
            composableScope.launch {
                prefs.rootMountDiagnosticsExportLastDirectory.update(
                    uri.toPickerDirectoryUri().toString()
                )
            }
            quickRootDiagnosticsExportInProgress = true
            actionViewModel.exportRootMountDiagnosticsToUri(uri) { success ->
                quickRootDiagnosticsExportInProgress = false
                if (success) showQuickRootDiagnosticsExportPicker = false
            }
        }
        pendingQuickRootDiagnosticsFileName = null
    }
    fun openQuickRootDiagnosticsExportPicker() {
        val packageName = quickActionViewModel?.installedApp?.currentPackageName
            ?: quickActionPackage
            ?: "diagnostics"
        val fileName = FilenameUtils.timestampedLogFileName("root-mount-$packageName")
        pendingQuickRootDiagnosticsFileName = fileName
        if (useCustomFilePicker) {
            if (fs.hasStoragePermission()) {
                showQuickRootDiagnosticsExportPicker = true
            } else {
                quickRootDiagnosticsPermissionLauncher.launch(permissionName)
            }
        } else {
            quickRootDiagnosticsDocumentLauncher.launch(fileName)
        }
    }

    if (showQuickRootDiagnosticsActionsDialog) {
        quickActionViewModel?.let { actionViewModel ->
            RootMountDiagnosticsActionsDialog(
                onDismiss = { showQuickRootDiagnosticsActionsDialog = false },
                onCopy = {
                    showQuickRootDiagnosticsActionsDialog = false
                    composableScope.launch {
                        val content = actionViewModel.readRootMountDiagnostics() ?: return@launch
                        val clipboard = androidContext.getSystemService(ClipboardManager::class.java)
                        if (clipboard == null) {
                            androidContext.toast(
                                androidContext.getString(R.string.root_mount_diagnostics_copy_failed)
                            )
                            return@launch
                        }
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Root mount diagnostics", content)
                        )
                        androidContext.toast(
                            androidContext.getString(R.string.root_mount_diagnostics_copy_success)
                        )
                    }
                },
                onExport = {
                    showQuickRootDiagnosticsActionsDialog = false
                    openQuickRootDiagnosticsExportPicker()
                }
            )
        }
    }

    if (showQuickRootDiagnosticsExportPicker && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                if (path == null) {
                    showQuickRootDiagnosticsExportPicker = false
                    pendingQuickRootDiagnosticsFileName = null
                }
            },
            fileFilter = { false },
            allowDirectorySelection = true,
            fileTypeLabel = ".txt",
            confirmButtonText = stringResource(R.string.save),
            onConfirm = { directory ->
                quickRootDiagnosticsExportFileDialogState =
                    QuickRootDiagnosticsExportDialogState(
                        directory = directory,
                        fileName = pendingQuickRootDiagnosticsFileName
                            ?: FilenameUtils.timestampedLogFileName("root-mount")
                    )
            },
            lastDirectoryPreference = prefs.rootMountDiagnosticsExportLastDirectory
        )
    }

    quickRootDiagnosticsExportFileDialogState?.let { state ->
        ExportRootDiagnosticsFileNameDialog(
            initialName = state.fileName,
            onDismiss = {
                quickRootDiagnosticsExportFileDialogState = null
                pendingQuickRootDiagnosticsFileName = null
            },
            onConfirm = { fileName ->
                val trimmedName = fileName.trim()
                if (trimmedName.isBlank()) return@ExportRootDiagnosticsFileNameDialog
                val finalName = if (trimmedName.endsWith(".txt", ignoreCase = true)) {
                    trimmedName
                } else {
                    "$trimmedName.txt"
                }
                quickRootDiagnosticsExportFileDialogState = null
                pendingQuickRootDiagnosticsFileName = null
                val target = state.directory.resolve(finalName)
                if (Files.exists(target)) {
                    pendingQuickRootDiagnosticsExportConfirmation =
                        PendingQuickRootDiagnosticsExportConfirmation(
                            state.directory,
                            finalName
                        )
                } else {
                    val actionViewModel = quickActionViewModel
                    if (actionViewModel != null) {
                        quickRootDiagnosticsExportInProgress = true
                        actionViewModel.exportRootMountDiagnosticsToPath(target) { success ->
                            quickRootDiagnosticsExportInProgress = false
                            if (success) showQuickRootDiagnosticsExportPicker = false
                        }
                    }
                }
            }
        )
    }

    pendingQuickRootDiagnosticsExportConfirmation?.let { state ->
        ConfirmDialog(
            onDismiss = {
                pendingQuickRootDiagnosticsExportConfirmation = null
                quickRootDiagnosticsExportFileDialogState =
                    QuickRootDiagnosticsExportDialogState(state.directory, state.fileName)
            },
            onConfirm = {
                pendingQuickRootDiagnosticsExportConfirmation = null
                val actionViewModel = quickActionViewModel
                if (actionViewModel != null) {
                    quickRootDiagnosticsExportInProgress = true
                    actionViewModel.exportRootMountDiagnosticsToPath(
                        state.directory.resolve(state.fileName)
                    ) { success ->
                        quickRootDiagnosticsExportInProgress = false
                        if (success) showQuickRootDiagnosticsExportPicker = false
                    }
                }
            },
            title = stringResource(R.string.export_overwrite_title),
            description = stringResource(
                R.string.export_overwrite_description,
                state.fileName
            ),
            icon = Icons.Outlined.WarningAmber
        )
    }

    if (quickRootDiagnosticsExportInProgress) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    stringResource(R.string.root_mount_diagnostics_save_title),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.root_mount_diagnostics_exporting),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            },
            confirmButton = {},
            dismissButton = {},
            shape = MaterialTheme.shapes.extraLarge.withClassicCorner(28.dp)
        )
    }

    LaunchedEffect(
        quickActionViewModel?.installedApp?.currentPackageName,
        quickActionViewModel?.isMounted,
        quickActionViewModel?.supportsRootMount
    ) {
        val app = quickActionViewModel?.installedApp ?: return@LaunchedEffect
        val packageName = app.currentPackageName
        if (app.installType == InstallType.MOUNT && quickActionViewModel.supportsRootMount) {
            installedAppsViewModel.mountedOnDeviceMap[packageName] =
                quickActionViewModel.isMounted
        } else {
            installedAppsViewModel.mountedOnDeviceMap.remove(packageName)
        }
    }

    var showBundleFilePicker by rememberSaveable { mutableStateOf(false) }
    var selectedBundlePath by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedBundleUri by remember { mutableStateOf<Uri?>(null) }
    var showAddBundleDialog by rememberSaveable { mutableStateOf(false) }
    var initialAddBundleRemoteUrl by rememberSaveable { mutableStateOf("") }
    val (bundlePermissionContract, bundlePermissionName) = remember { fs.permissionContract() }
    val bundlePermissionLauncher =
        rememberLauncherForActivityResult(bundlePermissionContract) { granted ->
            if (granted) {
                showBundleFilePicker = true
            }
        }
    val bundleDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedGetContent {
            dashboardBundleInputDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        if (uri != null) {
            composableScope.launch {
                prefs.dashboardBundleInputLastDirectory.update(uri.toPickerDirectoryUri().toString())
            }
            selectedBundleUri = uri
            val displayName = runCatching {
                androidContext.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index != -1 && cursor.moveToFirst()) cursor.getString(index) else null
                }
            }.getOrNull()
            selectedBundlePath = displayName ?: uri.lastPathSegment ?: uri.toString()
        }
    }
    fun requestBundleFilePicker() {
        if (useCustomFilePicker) {
            if (fs.hasStoragePermission()) {
                showBundleFilePicker = true
            } else {
                bundlePermissionLauncher.launch(bundlePermissionName)
            }
        } else {
            // Bundle extensions can have different MIME types across document providers.
            bundleDocumentLauncher.launch("*/*")
        }
    }

    var showSavedAppsExportPicker by rememberSaveable { mutableStateOf(false) }
    var savedAppsExportInProgress by rememberSaveable { mutableStateOf(false) }
    val (exportPermissionContract, exportPermissionName) = remember { fs.permissionContract() }
    val exportPermissionLauncher =
        rememberLauncherForActivityResult(exportPermissionContract) { granted ->
            if (granted) {
                showSavedAppsExportPicker = true
            }
        }
    val savedAppsExportTreeLauncher = rememberLauncherForActivityResult(
        contract = RememberedOpenDocumentTree {
            dashboardSavedAppsExportDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        composableScope.launch {
            prefs.dashboardSavedAppsExportLastDirectory.update(uri.toString())
        }
        savedAppsExportInProgress = true
        installedAppsViewModel.exportSelectedSavedAppsToTreeUri(
            context = androidContext,
            treeUri = uri,
            exportTemplate = exportFormat
        ) { result ->
            savedAppsExportInProgress = false
            when {
                result.total == 0 -> androidContext.toast(
                    androidContext.getString(R.string.saved_apps_export_empty)
                )
                result.exported > 0 -> androidContext.toast(
                    androidContext.getString(
                        R.string.saved_apps_export_success,
                        result.exported
                    )
                )
                else -> androidContext.toast(
                    androidContext.getString(R.string.saved_apps_export_failed)
                )
            }
        }
    }
    fun requestSavedAppsExportPicker() {
        if (useCustomFilePicker) {
            if (fs.hasStoragePermission()) {
                showSavedAppsExportPicker = true
            } else {
                exportPermissionLauncher.launch(exportPermissionName)
            }
        } else {
            savedAppsExportTreeLauncher.launch(null)
        }
    }

    val dashboardSidePadding = 16.dp
    fun resolveQuickExportName(app: InstalledApp): String {
        val displayPackageName = if (app.installType == InstallType.SAVED) {
            app.originalPackageName.takeIf { it.isNotBlank() }
                ?: savedAppBasePackage(app.currentPackageName)
        } else {
            app.currentPackageName
        }
        val label = installedAppsViewModel.packageInfoMap[app.currentPackageName]
            ?.applicationInfo
            ?.loadLabel(androidContext.packageManager)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: displayPackageName
        val patchBundles = installedAppsViewModel.bundleSummaries[app.currentPackageName]
            .orEmpty()
            .mapNotNull { summary ->
                val name = summary.title.takeIf(String::isNotBlank)
                val version = summary.version?.takeIf(String::isNotBlank)
                if (name == null && version == null) {
                    null
                } else {
                    PatchBundleExportData(name = name, version = version)
                }
            }
        val exportData = PatchedAppExportData(
            appName = label,
            packageName = installedAppsViewModel.packageInfoMap[app.currentPackageName]?.packageName
                ?: displayPackageName,
            appVersion = app.version,
            patchBundles = patchBundles,
            fileExtension = quickActionViewModel?.savedFileExtension ?: "apk"
        )
        return ExportNameFormatter.format(exportFormat, exportData)
    }
    val quickExportDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedCreateDocument(if (quickActionViewModel?.savedFileExtension == "apks") "application/zip"
            else "application/vnd.android.package-archive") {
            dashboardQuickExportDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        val viewModel = quickActionViewModel
        if (uri != null && viewModel != null) {
            composableScope.launch {
                prefs.dashboardQuickExportLastDirectory.update(uri.toPickerDirectoryUri().toString())
            }
            viewModel.exportSavedApp(uri)
        }
        showQuickExportPicker = false
    }

    LaunchedEffect(useCustomFilePicker) {
        if (!useCustomFilePicker) {
            showStorageDialog = false
            showBundleFilePicker = false
            showSavedAppsExportPicker = false
            quickExportDialogState = null
            pendingQuickExportConfirmation = null
            showQuickRootDiagnosticsExportPicker = false
            quickRootDiagnosticsExportFileDialogState = null
            pendingQuickRootDiagnosticsExportConfirmation = null
            pendingQuickRootDiagnosticsFileName = null
        }
    }

    @Composable
    fun BundleProgressBanner(modifier: Modifier = Modifier) {
        val bundleUpdateProgress = vm.bundleUpdateProgress.collectAsStateWithLifecycle(null)
        val bundleImportProgress = vm.bundleImportProgress.collectAsStateWithLifecycle(null)
        val updateStartedOrder by remember(bundleUpdateProgress) {
            derivedStateOf { bundleUpdateProgress.value?.startedOrder }
        }
        val importStartedOrder by remember(bundleImportProgress) {
            derivedStateOf { bundleImportProgress.value?.startedOrder }
        }
        val bannerSizeSpec = tween<IntSize>(durationMillis = 260, easing = FastOutSlowInEasing)
        val bannerOffsetSpec = tween<IntOffset>(durationMillis = 260, easing = FastOutSlowInEasing)
        val bannerExitAlphaSpec = tween<Float>(durationMillis = 240, easing = FastOutSlowInEasing)
        var lastImportBannerOrder by remember { mutableStateOf(Long.MAX_VALUE) }
        var lastUpdateBannerOrder by remember { mutableStateOf(Long.MAX_VALUE) }
        val importBannerOrder = importStartedOrder ?: lastImportBannerOrder
        val updateBannerOrder = updateStartedOrder ?: lastUpdateBannerOrder
        val bannerOrder = remember(importBannerOrder, updateBannerOrder) {
            BundleProgressBannerType.entries.sortedWith(
                compareBy<BundleProgressBannerType> { bannerType ->
                    when (bannerType) {
                        BundleProgressBannerType.IMPORT -> importBannerOrder
                        BundleProgressBannerType.UPDATE -> updateBannerOrder
                    }
                }.thenBy { it.ordinal }
            )
        }
        SideEffect {
            importStartedOrder?.let { lastImportBannerOrder = it }
            updateStartedOrder?.let { lastUpdateBannerOrder = it }
        }

        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            bannerOrder.forEach { bannerType ->
                key(bannerType) {
                    when (bannerType) {
                        BundleProgressBannerType.IMPORT -> AnimatedVisibility(
                            visible = importStartedOrder != null,
                            enter = fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                                expandVertically(expandFrom = Alignment.Top, animationSpec = bannerSizeSpec) +
                                slideInVertically(
                                    initialOffsetY = { height -> -height / 3 },
                                    animationSpec = bannerOffsetSpec
                                ),
                            exit = fadeOut(animationSpec = bannerExitAlphaSpec) +
                                shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = bannerSizeSpec) +
                                slideOutVertically(
                                    targetOffsetY = { height -> -height / 3 },
                                    animationSpec = bannerOffsetSpec
                                )
                        ) {
                            bundleImportProgress.value?.let { progress ->
                                val context = LocalContext.current
                                val total = progress.total.coerceAtLeast(1)
                                val bundleCount = progress.bundleCount.coerceAtLeast(1)
                                val collapsedCount = if (progress.isStepBased) {
                                    (progress.processed + 1).coerceIn(1, total)
                                } else {
                                    progress.processed.coerceIn(0, total)
                                }
                                val subtitleParts = buildList {
                                    val stepLabel = if (progress.isStepBased) {
                                        val step = collapsedCount
                                        stringResource(R.string.import_patch_bundles_banner_steps, step, total)
                                    } else {
                                        pluralStringResource(R.plurals.bundle_update_progress_quantity, total, collapsedCount, total)
                                    }
                                    add(stepLabel)
                                    val name = progress.currentBundleName?.takeIf { it.isNotBlank() } ?: return@buildList
                                    val phaseText = if (progress.isStepBased) {
                                        when (progress.phase) {
                                            BundleImportPhase.Downloading ->
                                                stringResource(R.string.bundle_import_phase_copying)
                                            BundleImportPhase.Processing ->
                                                stringResource(R.string.bundle_import_phase_writing)
                                            BundleImportPhase.Finalizing ->
                                                stringResource(R.string.bundle_import_phase_finalizing)
                                        }
                                    } else {
                                        when (progress.phase) {
                                            BundleImportPhase.Processing ->
                                                stringResource(R.string.bundle_import_phase_processing)
                                            BundleImportPhase.Downloading ->
                                                stringResource(R.string.bundle_import_phase_downloading)
                                            BundleImportPhase.Finalizing ->
                                                stringResource(R.string.bundle_import_phase_finalizing_short)
                                        }
                                    }
                                    val detail = buildString {
                                        append(phaseText)
                                        append(": ")
                                        append(name)
                                        if (progress.bytesTotal?.takeIf { it > 0L } != null) {
                                            append(" (")
                                            append(Formatter.formatShortFileSize(context, progress.bytesRead))
                                            progress.bytesTotal?.takeIf { it > 0L }?.let { total ->
                                                append("/")
                                                append(Formatter.formatShortFileSize(context, total))
                                            }
                                            append(")")
                                        }
                                    }
                                    add(detail)
                                }
                                DownloadProgressBanner(
                                    title = pluralStringResource(
                                        R.plurals.import_patch_bundles_banner_title_quantity,
                                        bundleCount
                                    ),
                                    subtitle = subtitleParts.joinToString(" - "),
                                    progress = progress.ratio,
                                    collapsedLabel = pluralStringResource(
                                        R.plurals.import_patch_bundles_banner_collapsed_quantity,
                                        bundleCount,
                                        collapsedCount,
                                        total
                                    ),
                                    collapsed = bundleImportBannerCollapsed,
                                    onToggleCollapsed = {
                                        composableScope.launch {
                                            prefs.dashboardBundleImportBannerCollapsed.update(
                                                !bundleImportBannerCollapsed
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = dashboardSidePadding, vertical = 8.dp)
                                )
                            }
                        }

                        BundleProgressBannerType.UPDATE -> AnimatedVisibility(
                            visible = updateStartedOrder != null,
                            enter = fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)) +
                                expandVertically(expandFrom = Alignment.Top, animationSpec = bannerSizeSpec) +
                                slideInVertically(
                                    initialOffsetY = { height -> -height / 3 },
                                    animationSpec = bannerOffsetSpec
                                ),
                            exit = fadeOut(animationSpec = bannerExitAlphaSpec) +
                                shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = bannerSizeSpec) +
                                slideOutVertically(
                                    targetOffsetY = { height -> -height / 3 },
                                    animationSpec = bannerOffsetSpec
                                )
                        ) {
                            bundleUpdateProgress.value?.let { progress ->
                                val context = LocalContext.current
                                val perBundleFraction = progress.bytesTotal
                                    ?.takeIf { it > 0L }
                                    ?.let { total -> (progress.bytesRead.toFloat() / total).coerceIn(0f, 1f) }

                                val progressFraction: Float? = when {
                                    progress.total == 0 -> 0f
                                    progress.phase == BundleUpdatePhase.Downloading && perBundleFraction != null ->
                                        ((progress.completed.toFloat() + perBundleFraction) / progress.total).coerceIn(0f, 1f)
                                    progress.phase == BundleUpdatePhase.Downloading ->
                                        null

                                    else -> (progress.completed.toFloat() / progress.total).coerceIn(0f, 1f)
                                }

                                val subtitleParts = buildList {
                                    add(
                                        pluralStringResource(
                                            R.plurals.bundle_update_progress_quantity,
                                            progress.total,
                                            progress.completed,
                                            progress.total
                                        )
                                    )
                                    val name = progress.currentBundleName?.takeIf { it.isNotBlank() } ?: return@buildList
                                    val phaseText = when (progress.phase) {
                                        BundleUpdatePhase.Checking ->
                                            stringResource(R.string.bundle_update_phase_checking)
                                        BundleUpdatePhase.Downloading ->
                                            stringResource(R.string.bundle_update_phase_downloading)
                                        BundleUpdatePhase.Finalizing ->
                                            stringResource(R.string.bundle_update_phase_finalizing)
                                    }

                                    val detail = buildString {
                                        append(phaseText)
                                        append(": ")
                                        append(name)
                                        if (progress.phase == BundleUpdatePhase.Downloading && progress.bytesRead > 0L) {
                                            append(" (")
                                            append(Formatter.formatShortFileSize(context, progress.bytesRead))
                                            progress.bytesTotal?.takeIf { it > 0L }?.let { total ->
                                                append("/")
                                                append(Formatter.formatShortFileSize(context, total))
                                            }
                                            append(")")
                                        }
                                    }
                                    add(detail)
                                }
                                DownloadProgressBanner(
                                    title = pluralStringResource(
                                        R.plurals.bundle_update_banner_title_quantity,
                                        progress.total,
                                    ),
                                    subtitle = subtitleParts.joinToString(" - "),
                                    progress = progressFraction,
                                    collapsedLabel = pluralStringResource(
                                        R.plurals.bundle_update_banner_collapsed_quantity,
                                        progress.total,
                                        progress.completed.coerceAtMost(progress.total),
                                        progress.total
                                    ),
                                    collapsed = bundleUpdateBannerCollapsed,
                                    onToggleCollapsed = {
                                        composableScope.launch {
                                            prefs.dashboardBundleUpdateBannerCollapsed.update(
                                                !bundleUpdateBannerCollapsed
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = dashboardSidePadding, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(patchBundleFileIntent) {
        val fileIntent = patchBundleFileIntent ?: return@LaunchedEffect
        try {
            selectPage(DashboardPage.SOURCES)
            vm.preparePatchBundleFileImport(fileIntent)
        } finally {
            onPatchBundleFileIntentConsumed()
        }
    }

    LaunchedEffect(bundleDeepLink) {
        val deepLink = bundleDeepLink ?: return@LaunchedEffect
        highlightBundleUid = deepLink.bundleUid
        try {
            selectPage(DashboardPage.SOURCES)
            deepLink.importUrl?.trim()?.takeIf { it.isNotBlank() }?.let { url ->
                initialAddBundleRemoteUrl = url
                selectedBundlePath = null
                selectedBundleUri = null
                showAddBundleDialog = true
            }
        } finally {
            onBundleDeepLinkConsumed()
        }
    }

    LaunchedEffect(
        pendingQuickAction,
        quickActionViewModel?.installedApp,
        quickActionViewModel?.appliedPatches
    ) {
        val action = pendingQuickAction ?: return@LaunchedEffect
        val actionViewModel = quickActionViewModel ?: return@LaunchedEffect
        val actionApp = actionViewModel.installedApp ?: return@LaunchedEffect

        when (action) {
            InstalledAppAction.OPEN -> {
                actionViewModel.launch()
                pendingQuickAction = null
            }
            InstalledAppAction.EXPORT -> {
                showQuickExportPicker = true
                pendingQuickAction = null
            }
            InstalledAppAction.INSTALL_OR_UPDATE -> {
                if (
                    actionApp.installType == InstallType.MOUNT &&
                    actionViewModel.supportsRootMount
                ) {
                    if (!actionViewModel.primaryInstallerIsMount) {
                        val mountAction = if (actionViewModel.isMounted) {
                            MountWarningAction.UPDATE
                        } else {
                            MountWarningAction.INSTALL
                        }
                        actionViewModel.showMountWarning(
                            mountAction,
                            MountWarningReason.PRIMARY_NOT_MOUNT_FOR_MOUNT_APP
                        )
                    } else {
                        if (actionViewModel.isMounted) {
                            actionViewModel.remountSavedInstallation()
                        } else {
                            actionViewModel.mountOrUnmount()
                        }
                    }
                } else if (
                    actionViewModel.primaryInstallerIsMount &&
                    actionViewModel.supportsRootMount
                ) {
                    val mountAction = if (actionViewModel.isInstalledOnDevice) {
                        MountWarningAction.UPDATE
                    } else {
                        MountWarningAction.INSTALL
                    }
                    actionViewModel.showMountWarning(
                        mountAction,
                        MountWarningReason.PRIMARY_IS_MOUNT_FOR_NON_MOUNT_APP
                    )
                } else {
                    actionViewModel.installSavedApp()
                }
                pendingQuickAction = null
            }
            InstalledAppAction.REPAIR_ROOT_MOUNT -> {
                actionViewModel.repairRootMount()
                pendingQuickAction = null
            }
            InstalledAppAction.EXPORT_ROOT_MOUNT_DIAGNOSTICS -> {
                showQuickRootDiagnosticsActionsDialog = true
                pendingQuickAction = null
            }
            InstalledAppAction.UNINSTALL -> {
                if (
                    actionApp.installType == InstallType.MOUNT &&
                    actionViewModel.supportsRootMount
                ) {
                    actionViewModel.unmountSavedInstallation()
                } else if (
                    actionViewModel.primaryInstallerIsMount &&
                    actionViewModel.supportsRootMount
                ) {
                    actionViewModel.showMountWarning(
                        MountWarningAction.UNINSTALL,
                        MountWarningReason.PRIMARY_IS_MOUNT_FOR_NON_MOUNT_APP
                    )
                } else {
                    showQuickSavedUninstallDialog = true
                }
                pendingQuickAction = null
            }
            InstalledAppAction.DELETE -> {
                showQuickDeleteDialog = true
                pendingQuickAction = null
            }
            InstalledAppAction.REPATCH -> {
                val selection = actionViewModel.getRepatchSelection()
                    ?: installedAppsViewModel.getRepatchSelection(actionApp)
                if (selection == null) {
                    val hasPayload = actionApp.selectionPayload != null
                    if (!hasPayload) {
                        androidContext.toast(androidContext.getString(R.string.no_patches_selected))
                        pendingQuickAction = null
                    }
                    return@LaunchedEffect
                }
                if (patchBundleRepository.selectionHasMixedBundleTypes(selection)) {
                    showQuickMixedBundleDialog = true
                    pendingQuickAction = null
                    return@LaunchedEffect
                }
                if (patchBundleRepository.selectionHasMixedRevancedPatcherVersions(selection)) {
                    showQuickMixedRevancedPatcherDialog = true
                    pendingQuickAction = null
                    return@LaunchedEffect
                }
                val payload = actionApp.selectionPayload
                val persistConfiguration = actionApp.installType != InstallType.SAVED
                runRepatchOrWarn(actionApp) {
                    mainVm.selectApp(
                        packageName = actionApp.originalPackageName,
                        patches = selection,
                        selectionPayload = payload,
                        persistConfiguration = persistConfiguration,
                        returnToDashboard = true,
                        sourceEntryKey = actionApp.currentPackageName
                    )
                }
                pendingQuickAction = null
            }
        }
    }

    quickActionViewModel?.let { RootRestoreDowngradeDialog(it) }

    if (showPatchProfilesDialog) {
        PatchProfilesDialog(
            viewModel = patchProfilesViewModel,
            onDismissRequest = { showPatchProfilesDialog = false },
            onProfileLaunch = onProfileLaunch
        )
    }

    if (showStorageDialog && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                showStorageDialog = false
                path?.let { storageVm.handleStorageFile(File(it.toString())) }
            },
            fileFilter = ::isAllowedApkFile,
            allowDirectorySelection = false,
            lastDirectoryPreference = prefs.dashboardApkInputLastDirectory
        )
    }
    storageVm.universalFallbackDialogSubject?.let {
        UniversalFallbackVersionDialog(
            onContinue = storageVm::continueWithUniversalFallback,
            onDismiss = storageVm::dismissUniversalFallbackDialog
        )
    }
    storageVm.nonSuggestedVersionDialogSubject?.let { local ->
        NonSuggestedVersionDialog(
            suggestedVersion = storageVm.nonSuggestedVersionDialogSuggestedVersion
                ?.takeUnless { it.isBlank() }
                ?: local.version,
            suggestedVersionCodes = storageVm.nonSuggestedVersionDialogSuggestedVersionCodes,
            requiresUniversalPatchesEnabled = storageVm.nonSuggestedVersionDialogRequiresUniversalEnabled,
            onDismiss = storageVm::dismissNonSuggestedVersionDialog
        )
    }
    if (showBundleFilePicker && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                showBundleFilePicker = false
                selectedBundleUri = null
                path?.let { selectedBundlePath = it.toString() }
            },
            fileFilter = ::isAllowedPatchBundleFile,
            allowDirectorySelection = false,
            lastDirectoryPreference = prefs.dashboardBundleInputLastDirectory
        )
    }
    if (showSavedAppsExportPicker && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                if (path == null) {
                    showSavedAppsExportPicker = false
                }
            },
            fileFilter = ::isAllowedApkFile,
            allowDirectorySelection = true,
            confirmButtonText = stringResource(R.string.save),
            onConfirm = { selection ->
                val exportDirectory = if (Files.isDirectory(selection)) {
                    selection
                } else {
                    selection.parent ?: selection
                }
                savedAppsExportInProgress = true
                installedAppsViewModel.exportSelectedSavedAppsToDirectory(
                    androidContext,
                    exportDirectory,
                    exportFormat
                ) { result ->
                    savedAppsExportInProgress = false
                    showSavedAppsExportPicker = false
                    when {
                        result.total == 0 -> androidContext.toast(
                            androidContext.getString(R.string.saved_apps_export_empty)
                        )
                        result.exported > 0 -> androidContext.toast(
                            androidContext.getString(
                                R.string.saved_apps_export_success,
                                result.exported
                            )
                        )
                        else -> androidContext.toast(
                            androidContext.getString(R.string.saved_apps_export_failed)
                        )
                    }
                }
            },
            lastDirectoryPreference = prefs.dashboardSavedAppsExportLastDirectory
        )
    }
    if (savedAppsExportInProgress) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Outlined.Save,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    stringResource(R.string.export),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.patcher_step_group_saving),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .clip(RoundedCornerShape(999.dp))
                    )
                }
            },
            confirmButton = {},
            dismissButton = {},
            shape = MaterialTheme.shapes.extraLarge.withClassicCorner(28.dp)
        )
    }

    if (showAddBundleDialog) {
        ImportPatchBundleDialog(
            onDismiss = {
                showAddBundleDialog = false
                initialAddBundleRemoteUrl = ""
            },
            onLocalSubmit = { path ->
                showAddBundleDialog = false
                initialAddBundleRemoteUrl = ""
                selectedBundlePath = null
                val selectedUri = selectedBundleUri
                selectedBundleUri = null
                if (selectedUri != null) {
                    vm.createLocalSource(selectedUri)
                } else {
                    vm.createLocalSourceFromFile(path)
                }
            },
            onRemoteSubmit = { url, autoUpdate, searchUpdate ->
                showAddBundleDialog = false
                initialAddBundleRemoteUrl = ""
                vm.createRemoteSource(url, autoUpdate, searchUpdate)
            },
            onLocalPick = {
                requestBundleFilePicker()
            },
            selectedLocalPath = selectedBundlePath,
            initialAutoUpdate = patchBundleImportAutoUpdate,
            initialSearchUpdate = patchBundleImportSearchUpdate,
            onAutoUpdateChange = vm::setPatchBundleImportAutoUpdate,
            onSearchUpdateChange = vm::setPatchBundleImportSearchUpdate,
            initialRemoteUrl = initialAddBundleRemoteUrl
        )
    }

    vm.pendingPatchBundleFileImport?.let { pendingImport ->
        PatchBundleFileImportDialog(
            manifest = pendingImport.manifest,
            fileName = pendingImport.fileIntent.displayName,
            onConfirm = vm::confirmPatchBundleFileImport,
            onDismiss = vm::dismissPatchBundleFileImport
        )
    }

    var showUpdateDialog by rememberSaveable { mutableStateOf(vm.prefs.showManagerUpdateDialogOnLaunch.getBlocking()) }
    val availableUpdate by remember {
        derivedStateOf { vm.updatedManagerRelease.takeIf { showUpdateDialog } }
    }

    availableUpdate?.let { releaseInfo ->
        AvailableUpdateDialog(
            onDismiss = { showUpdateDialog = false },
            setShowManagerUpdateDialogOnLaunch = vm::setShowManagerUpdateDialogOnLaunch,
            onConfirm = onUpdateClick,
            releaseInfo = releaseInfo,
            showFullChangelog = showManagerUpdateChangelog
        )
    }

    var showAndroid11Dialog by rememberSaveable { mutableStateOf(false) }
    var pendingAppInputAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val installAppsPermissionLauncher =
        rememberLauncherForActivityResult(RequestInstallAppsContract) { granted ->
            showAndroid11Dialog = false
            if (granted) {
                (pendingAppInputAction ?: onAppSelectorClick)()
                pendingAppInputAction = null
            }
        }
    if (showAndroid11Dialog) Android11Dialog(
        onDismissRequest = {
            showAndroid11Dialog = false
            pendingAppInputAction = null
        },
        onContinue = {
            installAppsPermissionLauncher.launch(androidContext.packageName)
        }
    )

    fun attemptAppInput(action: () -> Unit) {
        pendingAppInputAction = null
        vm.cancelSourceSelection()
        installedAppsViewModel.clearSelection()
        patchProfilesViewModel.handleEvent(PatchProfilesViewModel.Event.CANCEL)

        if (loadedRuntimes.keys.none { it != PatcherRuntimeKind.SHARED_SUPPORT }) {
            androidContext.toast(androidContext.getString(R.string.runtime_none_installed_to_patch))
            onPatcherRuntimePluginClick()
            return
        }

        if (availablePatches < 1) {
            androidContext.toast(androidContext.getString(R.string.no_patch_found))
            selectPage(DashboardPage.SOURCES)
            return
        }

        if (vm.android11BugActive) {
            pendingAppInputAction = action
            showAndroid11Dialog = true
            return
        }

        action()
    }

    var showDeleteSavedAppsDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirmationDialog by rememberSaveable { mutableStateOf(false) }
    if (showDeleteSavedAppsDialog) {
        ConfirmDialog(
            onDismiss = { showDeleteSavedAppsDialog = false },
            onConfirm = {
                installedAppsViewModel.deleteSelectedApps()
                showDeleteSavedAppsDialog = false
            },
            title = stringResource(R.string.delete),
            description = pluralStringResource(
                R.plurals.selected_apps_delete_dialog_description_quantity,
                selectedAppCount,
                selectedAppCount
            ),
            icon = Icons.Outlined.Delete
        )
    }
    if (showDeleteConfirmationDialog) {
        ConfirmDialog(
            onDismiss = { showDeleteConfirmationDialog = false },
            onConfirm = {
                vm.deleteSources()
                showDeleteConfirmationDialog = false
            },
            title = stringResource(R.string.delete),
            description = pluralStringResource(
                R.plurals.patches_delete_multiple_dialog_description_quantity,
                selectedSourceCount,
                selectedSourceCount
            ),
            icon = Icons.Outlined.Delete
        )
    }

    val quickExportApp = quickActionViewModel?.installedApp
    if (showQuickExportPicker && quickExportApp != null && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                if (path == null) {
                    showQuickExportPicker = false
                }
            },
            fileFilter = ::isAllowedApkFile,
            allowDirectorySelection = false,
            fileTypeLabel = ".apk",
            confirmButtonText = stringResource(R.string.save),
            onConfirm = { directory ->
                val exportName = resolveQuickExportName(quickExportApp)
                quickExportDialogState = QuickExportDialogState(directory, exportName)
            },
            lastDirectoryPreference = prefs.dashboardQuickExportLastDirectory
        )
    }
    LaunchedEffect(showQuickExportPicker, quickExportApp?.currentPackageName, useCustomFilePicker) {
        if (showQuickExportPicker && quickExportApp != null && !useCustomFilePicker) {
            quickExportDocumentLauncher.launch(resolveQuickExportName(quickExportApp))
        }
    }
    quickExportDialogState?.let { state ->
        ExportSavedApkFileNameDialog(
            initialName = state.fileName,
            onDismiss = { quickExportDialogState = null },
            onConfirm = { fileName ->
                val trimmedName = fileName.trim()
                if (trimmedName.isBlank()) return@ExportSavedApkFileNameDialog
                quickExportDialogState = null
                val target = state.directory.resolve(trimmedName)
                if (Files.exists(target)) {
                    pendingQuickExportConfirmation = PendingQuickExportConfirmation(
                        directory = state.directory,
                        fileName = trimmedName
                    )
                } else {
                    quickExportInProgress = true
                    quickActionViewModel?.exportSavedAppToPath(target) { success ->
                        quickExportInProgress = false
                        if (success) {
                            showQuickExportPicker = false
                        }
                    }
                }
            }
        )
    }
    pendingQuickExportConfirmation?.let { state ->
        ConfirmDialog(
            onDismiss = {
                pendingQuickExportConfirmation = null
                quickExportDialogState = QuickExportDialogState(state.directory, state.fileName)
            },
            onConfirm = {
                pendingQuickExportConfirmation = null
                quickExportInProgress = true
                quickActionViewModel?.exportSavedAppToPath(state.directory.resolve(state.fileName)) { success ->
                    quickExportInProgress = false
                    if (success) {
                        showQuickExportPicker = false
                    }
                }
            },
            title = stringResource(R.string.export_overwrite_title),
            description = stringResource(R.string.export_overwrite_description, state.fileName),
            icon = Icons.Outlined.WarningAmber
        )
    }
    if (quickExportInProgress) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Icon(
                    Icons.Outlined.Save,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    stringResource(R.string.export),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        stringResource(R.string.patcher_step_group_saving),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                    )
                }
            },
            confirmButton = {},
            dismissButton = {}
        )
    }

    quickActionViewModel?.installResult?.let { result ->
        val (titleRes, message) = when (result) {
            is InstallResult.Success -> R.string.install_app_success to result.message
            is InstallResult.Failure -> R.string.install_app_fail_title to result.message
            is InstallResult.UninstallError -> R.string.uninstall_app_fail_title to result.message
        }
        AlertDialog(
            onDismissRequest = quickActionViewModel::clearInstallResult,
            confirmButton = {
                TextButton(onClick = quickActionViewModel::clearInstallResult) {
                    Text(stringResource(R.string.ok))
                }
            },
            title = { CenteredDialogTitle(stringResource(titleRes)) },
            text = { Text(message) }
        )
    }

    quickActionViewModel?.signatureMismatchPackage?.let {
        AlertDialog(
            onDismissRequest = quickActionViewModel::dismissSignatureMismatchPrompt,
            confirmButton = {
                TextButton(onClick = quickActionViewModel::confirmSignatureMismatchInstall) {
                    Text(stringResource(R.string.installation_signature_mismatch_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = quickActionViewModel::dismissSignatureMismatchPrompt) {
                    Text(stringResource(R.string.cancel))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.installation_signature_mismatch_dialog_title)) },
            text = {
                Text(
                    text = stringResource(R.string.installation_signature_mismatch_description),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        )
    }

    quickActionViewModel?.mountVersionMismatchMessage?.let { message ->
        AlertDialog(
            onDismissRequest = quickActionViewModel::dismissMountVersionMismatch,
            confirmButton = {
                TextButton(onClick = quickActionViewModel::dismissMountVersionMismatch) {
                    Text(stringResource(R.string.ok))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.mount_version_mismatch_title)) },
            text = { Text(message) }
        )
    }

    quickActionViewModel?.mountWarning?.let { warning ->
        val (descriptionRes, titleRes) = when (warning.reason) {
            MountWarningReason.PRIMARY_IS_MOUNT_FOR_NON_MOUNT_APP ->
                when (warning.action) {
                    MountWarningAction.INSTALL -> R.string.installer_mount_warning_install
                    MountWarningAction.UPDATE -> R.string.installer_mount_warning_update
                    MountWarningAction.UNINSTALL -> R.string.installer_mount_warning_uninstall
                } to R.string.installer_mount_warning_title

            MountWarningReason.PRIMARY_NOT_MOUNT_FOR_MOUNT_APP ->
                when (warning.action) {
                    MountWarningAction.INSTALL -> R.string.installer_mount_mismatch_install
                    MountWarningAction.UPDATE -> R.string.installer_mount_mismatch_update
                    MountWarningAction.UNINSTALL -> R.string.installer_mount_mismatch_uninstall
                } to R.string.installer_mount_mismatch_title
        }

        AlertDialog(
            onDismissRequest = quickActionViewModel::clearMountWarning,
            confirmButton = {
                TextButton(onClick = quickActionViewModel::clearMountWarning) {
                    Text(stringResource(R.string.ok))
                }
            },
            title = { CenteredDialogTitle(stringResource(titleRes)) },
            text = {
                Text(
                    text = stringResource(descriptionRes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        )
    }



    if (showQuickSavedUninstallDialog) {
        ConfirmDialog(
            onDismiss = { showQuickSavedUninstallDialog = false },
            onConfirm = {
                showQuickSavedUninstallDialog = false
                quickActionViewModel?.uninstallSavedInstallation()
            },
            title = stringResource(R.string.saved_app_uninstall_title),
            description = stringResource(R.string.saved_app_uninstall_description),
            icon = Icons.Outlined.Delete
        )
    }

    if (showQuickDeleteDialog) {
        val deleteEntry = quickDeleteIsEntry
        val deleteApp = quickDeleteApp
        val removesRootMount = deleteApp?.installType == InstallType.MOUNT ||
            (deleteApp == null && quickActionViewModel?.installedApp?.installType == InstallType.MOUNT)
        ConfirmDialog(
            onDismiss = {
                showQuickDeleteDialog = false
                quickDeleteApp = null
            },
            onConfirm = {
                showQuickDeleteDialog = false
                quickDeleteApp = null
                when {
                    deleteApp != null && (deleteEntry || deleteApp.installType != InstallType.SAVED) ->
                        installedAppsViewModel.deleteSavedEntry(deleteApp)
                    deleteApp != null -> installedAppsViewModel.removeSavedApp(deleteApp)
                    deleteEntry -> quickActionViewModel?.deleteSavedEntry()
                    else -> quickActionViewModel?.removeSavedApp()
                }
            },
            title = stringResource(
                when {
                    removesRootMount -> R.string.delete_root_mount_saved_app_title
                    deleteEntry -> R.string.delete_saved_entry_title
                    else -> R.string.delete_saved_app_title
                }
            ),
            description = stringResource(
                when {
                    removesRootMount -> R.string.delete_root_mount_saved_app_description
                    deleteEntry -> R.string.delete_saved_entry_description
                    else -> R.string.delete_saved_app_description
                }
            ),
            icon = Icons.Outlined.Delete
        )
    }

    pendingRepatchSourceWarning?.let { state ->
        ConfirmDialog(
            onDismiss = { pendingRepatchSourceWarning = null },
            onConfirm = {
                val action = state.second
                pendingRepatchSourceWarning = null
                action()
            },
            title = stringResource(R.string.repatch_source_unavailable_title),
            description = if (state.first.isNullOrBlank()) {
                stringResource(R.string.repatch_source_not_remembered_description)
            } else {
                stringResource(R.string.repatch_source_missing_description)
            },
            icon = Icons.Outlined.WarningAmber,
            confirmLabelRes = R.string.continue_
        )
    }

    if (showQuickMixedBundleDialog) {
        AlertDialog(
            onDismissRequest = { showQuickMixedBundleDialog = false },
            confirmButton = {
                TextButton(onClick = { showQuickMixedBundleDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.mixed_patch_bundles_title)) },
            text = { Text(stringResource(R.string.mixed_patch_bundles_description)) }
        )
    }

    if (showQuickMixedRevancedPatcherDialog) {
        AlertDialog(
            onDismissRequest = { showQuickMixedRevancedPatcherDialog = false },
            confirmButton = {
                TextButton(onClick = { showQuickMixedRevancedPatcherDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.mixed_revanced_patcher_versions_title)) },
            text = { Text(stringResource(R.string.mixed_revanced_patcher_versions_description)) }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                when {
                    appsSelectionActive && uiPage == DashboardPage.APPS -> {
                        BundleTopBar(
                            title = pluralStringResource(
                                R.plurals.selected_apps_count,
                                selectedAppCount,
                                selectedAppCount
                            ),
                            onBackClick = installedAppsViewModel::clearSelection,
                            backIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.back)
                                )
                            },
                            actions = {
                                val selectedPackages = installedAppsViewModel.selectedApps
                                val batchPackages = selectedBatchTargetIdentifiers(
                                    records = installedApps,
                                    selectedEntryKeys = selectedPackages
                                )
                                if (batchPackages.size > 1) {
                                    IconButton(
                                        onClick = {
                                            installedAppsViewModel.clearSelection()
                                            onBatchPatch(batchPackages)
                                        },
                                        enabled = appInputEnabled
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.PlaylistPlay,
                                            stringResource(R.string.batch_patch_selected)
                                        )
                                    }
                                }
                                IconButton(onClick = { requestSavedAppsExportPicker() }) {
                                    Icon(Icons.Outlined.Save, stringResource(R.string.export))
                                }
                                IconButton(onClick = { showDeleteSavedAppsDialog = true }) {
                                    Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                                }
                            }
                        )
                    }

                    bundlesSelectable && uiPage == DashboardPage.SOURCES -> {
                        BundleTopBar(
                            title = pluralStringResource(
                                R.plurals.patches_selected_quantity,
                                selectedSourceCount,
                                selectedSourceCount
                            ),
                            onBackClick = vm::cancelSourceSelection,
                            backIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(R.string.back)
                                )
                            },
                            actions = {
                                IconButton(onClick = { showDeleteConfirmationDialog = true }) {
                                    Icon(Icons.Outlined.DeleteOutline, stringResource(R.string.delete))
                                }
                                IconButton(
                                    onClick = {
                                        vm.disableSources()
                                        vm.cancelSourceSelection()
                                    }
                                ) {
                                    Icon(
                                        if (selectedSourcesHasEnabled) Icons.Outlined.Block else Icons.Outlined.CheckCircle,
                                        stringResource(if (selectedSourcesHasEnabled) R.string.disable else R.string.enable)
                                    )
                                }
                                IconButton(onClick = vm::updateSources) {
                                    Icon(Icons.Outlined.Refresh, stringResource(R.string.refresh))
                                }
                            }
                        )
                    }

                    else -> {
                        val topBarTitle = when (uiPage) {
                            DashboardPage.HOME -> stringResource(R.string.main_top_title)
                            DashboardPage.APPS -> stringResource(R.string.tab_apps)
                            DashboardPage.SOURCES -> stringResource(R.string.tab_sources)
                        }
                        AppTopBar(
                            title = topBarTitle,
                            actions = {
                                if (uiPage == DashboardPage.HOME && announcementSystemEnabled) {
                                    IconButton(onClick = onAnnouncementsClick) {
                                        BadgedBox(
                                            badge = {
                                                if (vm.unreadAnnouncement != null) {
                                                    Badge(modifier = Modifier.size(6.dp))
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Outlined.Notifications,
                                                stringResource(R.string.announcements)
                                            )
                                        }
                                    }
                                }
                                if (uiPage == DashboardPage.SOURCES) {
                                    IconButton(
                                        onClick = {
                                            bundlesSearchActive = !bundlesSearchActive
                                            if (!bundlesSearchActive) bundlesSearchQuery = ""
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (bundlesSearchActive) Icons.Outlined.Close else Icons.Outlined.Search,
                                            contentDescription = stringResource(if (bundlesSearchActive) R.string.close else R.string.search)
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { showSourcesOverflowMenu = true }) {
                                            Icon(
                                                Icons.Outlined.MoreVert,
                                                contentDescription = stringResource(R.string.more_options)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showSourcesOverflowMenu,
                                            onDismissRequest = { showSourcesOverflowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.patch_bundle_discovery_title)) },
                                                onClick = {
                                                    showSourcesOverflowMenu = false
                                                    onBundleDiscoveryClick()
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.bundle_reorder)) },
                                                onClick = {
                                                    showSourcesOverflowMenu = false
                                                    if (!hasBundleSources) {
                                                        androidContext.toast(
                                                            androidContext.getString(R.string.bundle_reorder_empty_toast)
                                                        )
                                                    } else {
                                                        showBundleOrderDialog = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                if (uiPage == DashboardPage.APPS) {
                                    Box {
                                        IconButton(onClick = { showAppsOverflowMenu = true }) {
                                            Icon(
                                                Icons.Outlined.MoreVert,
                                                contentDescription = stringResource(R.string.more_options)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showAppsOverflowMenu,
                                            onDismissRequest = { showAppsOverflowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.select_app)) },
                                                onClick = {
                                                    showAppsOverflowMenu = false
                                                    attemptAppInput(onAppSelectorClick)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.tab_profiles)) },
                                                onClick = {
                                                    showAppsOverflowMenu = false
                                                    showPatchProfilesDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.batch_queue_create)) },
                                                onClick = {
                                                    showAppsOverflowMenu = false
                                                    attemptAppInput(onBatchQueueClick)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.apps_reorder)) },
                                                onClick = {
                                                    showAppsOverflowMenu = false
                                                    if (installedApps.isEmpty()) {
                                                        androidContext.toast(
                                                            androidContext.getString(R.string.apps_reorder_empty_toast)
                                                        )
                                                    } else {
                                                        showAppsOrderDialog = true
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = onSettingsClick) {
                                    Icon(Icons.Outlined.Settings, stringResource(R.string.settings))
                                }
                            }
                        )
                    }
                }
            },
            bottomBar = {
                NavigationBar {
                    DashboardPage.entries.forEach { page ->
                        val selected = page == uiPage
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectPage(page) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) page.selectedIcon else page.icon,
                                    contentDescription = null
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(page.titleResId),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (uiPage == DashboardPage.SOURCES && bundlesSearchActive) {
                    FlatSearchField(
                        query = bundlesSearchQuery,
                        onQueryChange = { bundlesSearchQuery = it },
                        placeholder = stringResource(R.string.bundles_search_hint),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                BundleProgressBanner(
                    modifier = Modifier.padding(top = 4.dp)
                )

                when (uiPage) {
                    DashboardPage.HOME -> {
                        HomeTabScreen(
                            installedApps = installedApps,
                            installedAppsViewModel = installedAppsViewModel,
                            loadedRuntimeKinds = loadedRuntimes.keys,
                            appInputEnabled = appInputEnabled,
                            updatedManagerVersion = vm.updatedManagerVersion,
                            newPluginNotifications = newPluginNotifications,
                            unreadAnnouncement = if (announcementSystemEnabled) vm.unreadAnnouncement else null,
                            onStartPatching = { attemptAppInput(onAppSelectorClick) },
                            onAppClick = { packageName -> onAppClick(packageName, null) },
                            onViewAllApps = { selectPage(DashboardPage.APPS) },
                            onUpdateApp = ::updatePatchedApp,
                            onOpenRuntimes = onPatcherRuntimePluginClick,
                            onOpenUpdate = onUpdateClick,
                            onOpenDownloaderPlugins = onDownloaderPluginClick,
                            onDismissDownloaderPlugins = vm::ignoreNewDownloaderPlugins,
                            onDismissRuntimePlugins = vm::ignoreNewPatcherRuntimePlugins,
                            onViewAnnouncement = onAnnouncementClick,
                            onDismissAnnouncement = vm::markUnreadAnnouncementRead
                        )
                    }

                    DashboardPage.APPS -> {
                        InstalledAppsScreen(
                            onUpdateApp = ::updatePatchedApp,
                            onAppClick = {
                                installedAppsViewModel.clearSelection()
                                onAppClick(it.currentPackageName, null)
                            },
                            onAppAction = { app, action ->
                                installedAppsViewModel.clearSelection()
                                if (action == InstalledAppAction.OPEN) {
                                    val launchPackage = if (app.installType == InstallType.SAVED) {
                                        installedAppsViewModel.packageInfoMap[app.currentPackageName]
                                            ?.packageName
                                            ?: app.originalPackageName.takeIf { it.isNotBlank() }
                                            ?: savedAppBasePackage(app.currentPackageName)
                                    } else {
                                        app.currentPackageName
                                    }
                                    val intent = androidContext.packageManager
                                        .getLaunchIntentForPackage(launchPackage)
                                    if (intent == null) {
                                        androidContext.toast(
                                            androidContext.getString(R.string.saved_app_launch_unavailable)
                                        )
                                    } else {
                                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        androidContext.startActivity(intent)
                                    }
                                    return@InstalledAppsScreen
                                }
                                if (action == InstalledAppAction.DELETE) {
                                    quickDeleteApp = app
                                    quickDeleteIsEntry = app.installType != InstallType.SAVED &&
                                        installedAppsViewModel.savedCopyMap[app.currentPackageName] == true
                                }
                                if (action == InstalledAppAction.REPATCH) {
                                    composableScope.launch {
                                        val selection = installedAppsViewModel.getRepatchSelection(app)
                                        if (selection.isNullOrEmpty()) {
                                            androidContext.toast(
                                                androidContext.getString(R.string.no_patches_selected)
                                            )
                                            return@launch
                                        }
                                        if (patchBundleRepository.selectionHasMixedBundleTypes(selection)) {
                                            showQuickMixedBundleDialog = true
                                            return@launch
                                        }
                                        if (patchBundleRepository.selectionHasMixedRevancedPatcherVersions(selection)) {
                                            showQuickMixedRevancedPatcherDialog = true
                                            return@launch
                                        }
                                        val payload = app.selectionPayload
                                        val persistConfiguration = app.installType != InstallType.SAVED
                                        runRepatchOrWarn(app) {
                                            mainVm.selectApp(
                                                packageName = app.originalPackageName,
                                                patches = selection,
                                                selectionPayload = payload,
                                                persistConfiguration = persistConfiguration,
                                                returnToDashboard = true,
                                                sourceEntryKey = app.currentPackageName
                                            )
                                        }
                                    }
                                    return@InstalledAppsScreen
                                }
                                quickActionPackage = app.currentPackageName
                                pendingQuickAction = null
                                pendingQuickAction = action
                            },
                            searchQuery = appsSearchQuery,
                            onSearchQueryChange = { appsSearchQuery = it },
                            onSelectLocalApk = { attemptAppInput(openStoragePicker) },
                            localApkEnabled = appInputEnabled,
                            showOrderDialog = showAppsOrderDialog,
                            onDismissOrderDialog = { showAppsOrderDialog = false },
                            viewModel = installedAppsViewModel
                        )
                    }

                    DashboardPage.SOURCES -> {
                        BundleListScreen(
                            viewModel = bundleListViewModel,
                            eventsFlow = vm.bundleListEventsFlow,
                            setSelectedSourceCount = { selectedSourceCount = it },
                            setSelectedSourceHasEnabled = { selectedSourcesHasEnabled = it },
                            searchQuery = bundlesSearchQuery,
                            showOrderDialog = showBundleOrderDialog,
                            onDismissOrderDialog = { showBundleOrderDialog = false },
                            onScrollStateChange = {},
                            highlightBundleUid = highlightBundleUid,
                            onHighlightConsumed = { highlightBundleUid = null },
                            loadedRuntimeKinds = loadedRuntimes.keys,
                            onAddSourceClick = {
                                vm.cancelSourceSelection()
                                installedAppsViewModel.clearSelection()
                                showAddBundleDialog = true
                            },
                            onOpenRuntimesClick = onPatcherRuntimePluginClick
                        )
                    }
                }
            }
        }

        if (storageVm.storageSelectionInProgress) {
            TransparentLoadingDialog()
        }
    }
}

private data class QuickExportDialogState(
    val directory: Path,
    val fileName: String
)

private data class PendingQuickExportConfirmation(
    val directory: Path,
    val fileName: String
)

private data class QuickRootDiagnosticsExportDialogState(
    val directory: Path,
    val fileName: String
)

private data class PendingQuickRootDiagnosticsExportConfirmation(
    val directory: Path,
    val fileName: String
)

@Composable
fun Android11Dialog(onDismissRequest: () -> Unit, onContinue: () -> Unit) {
    AlertDialogExtended(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text(stringResource(R.string.continue_))
            }
        },
        title = {
            Text(stringResource(R.string.android_11_bug_dialog_title))
        },
        icon = {
            Icon(Icons.Outlined.BugReport, null)
        },
        text = {
            Text(stringResource(R.string.android_11_bug_dialog_description))
        }
    )
}

