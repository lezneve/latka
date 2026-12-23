package app.universal.patch.manager.ui.screen

import app.universal.patch.manager.ui.component.rememberAppBarScrollBehavior
import app.universal.patch.manager.ui.theme.withClassicCorner
import app.universal.patch.manager.ui.component.design.ListItem
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsDivider
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsCard
import app.universal.patch.manager.ui.component.design.ListItemRadioButton
import app.universal.patch.manager.ui.component.design.TextButton
import androidx.lifecycle.repeatOnLifecycle
import app.universal.patch.manager.util.openUrl
import app.universal.patch.manager.ui.viewmodel.AutoStage
import kotlinx.coroutines.flow.first
import android.content.pm.PackageInfo
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.horizontalScroll
import app.universal.patch.manager.util.consumeHorizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.R
import app.universal.patch.manager.data.platform.Filesystem
import app.universal.patch.manager.data.platform.NetworkInfo
import app.universal.patch.manager.data.room.apps.downloaded.DownloadedApp
import app.universal.patch.manager.data.room.apps.installed.InstallType
import app.universal.patch.manager.data.room.apps.installed.InstalledApp
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.network.downloader.ApkDownloadHelperContract
import app.universal.patch.manager.network.downloader.LoadedDownloaderPlugin
import app.universal.patch.manager.ui.component.AlertDialogExtended
import app.universal.patch.manager.ui.component.AppInfo
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.AppVersion
import app.universal.patch.manager.ui.component.suggestedVersionLabel
import app.universal.patch.manager.ui.component.AppliedPatchBundleUi
import app.universal.patch.manager.ui.component.AppliedPatchesDialog
import app.universal.patch.manager.ui.component.ColumnWithScrollbar
import app.universal.patch.manager.ui.component.ExperimentalVersionBadge
import app.universal.patch.manager.ui.component.ExpandableText
import app.universal.patch.manager.ui.component.LoadingIndicator
import app.universal.patch.manager.ui.component.NonSuggestedVersionDialog
import app.universal.patch.manager.ui.component.UniversalFallbackVersionDialog
import app.universal.patch.manager.ui.component.NotificationCard
import app.universal.patch.manager.ui.component.haptics.HapticExtendedFloatingActionButton
import app.universal.patch.manager.ui.component.SafeguardHintCard
import app.universal.patch.manager.ui.component.patches.PathSelectorDialog
import app.universal.patch.manager.ui.component.RememberedGetContent
import app.universal.patch.manager.ui.component.toPickerDirectoryUri
import app.universal.patch.manager.ui.model.SelectedApp
import app.universal.patch.manager.ui.viewmodel.SelectedAppInfoViewModel
import app.universal.patch.manager.ui.viewmodel.BundleRecommendationDetail
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import app.universal.patch.manager.util.EventEffect
import app.universal.patch.manager.util.Options
import app.universal.patch.manager.util.PatchSelection
import app.universal.patch.manager.ui.theme.LocalExpressiveDesign
import app.universal.patch.manager.util.enabled
import app.universal.patch.manager.util.isAllowedApkFile
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.util.transparentListItemColors
import java.util.Locale
import java.io.File
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Source
import androidx.compose.material.icons.outlined.Tune
import app.universal.patch.manager.domain.repository.PatcherRuntimePluginRepository
import app.universal.patch.manager.network.runtime.PatcherRuntimeKind
import app.universal.patch.manager.patcher.patch.PatchBundleType
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.FlatActionRow
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.FlatNoticeRow
import app.universal.patch.manager.ui.component.patcher.PreflightNotices
import app.universal.patch.manager.patcher.patch.isGmsCoreSupportKey
import app.universal.patch.manager.ui.component.PrimaryActionButton
import app.universal.patch.manager.ui.component.CenteredDialogTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectedAppInfoScreen(
    onPatchSelectorClick: (SelectedApp, PatchSelection?, Options) -> Unit,
    onRequiredOptions: (SelectedApp, PatchSelection?, Options) -> Unit,
    onPatchClick: () -> Unit,
    onOpenRuntimesClick: () -> Unit = {},
    submittingPatch: Boolean,
    onBackClick: () -> Unit,
    batchQueueMode: Boolean = false,
    vm: SelectedAppInfoViewModel
) {
    val context = LocalContext.current
    val download = vm.autoDownload
    val stage by remember(download) { derivedStateOf { download.state?.stage } }
    val networkInfo = koinInject<NetworkInfo>()
    val patchBundleRepository: PatchBundleRepository = koinInject()
    val runtimeRepository: PatcherRuntimePluginRepository = koinInject()
    val loadedRuntimes by runtimeRepository.loadedRuntimes.collectAsStateWithLifecycle(
        remember(runtimeRepository) { runtimeRepository.loadedRuntimeSnapshot }
    )
    val networkConnected = remember { networkInfo.isConnected() }
    val networkMetered = remember { !networkInfo.isUnmetered() }

    val packageName = vm.selectedApp.packageName
    val version = vm.selectedApp.version
    val bundles by vm.bundleInfoFlow.collectAsStateWithLifecycle(emptyList())
    val reloadingBundles by patchBundleRepository.reloadInProgress.collectAsStateWithLifecycle()
    val patchConfigurationReady by vm.patchConfigurationReady.collectAsStateWithLifecycle(false)
    val bundlesLoading = reloadingBundles || !patchConfigurationReady
    val selectedBundleUid by vm.selectedBundleUidFlow.collectAsStateWithLifecycle(null)
    val selectedBundleOverride by vm.selectedBundleVersionOverrideFlow.collectAsStateWithLifecycle(null)
    val bundleTargetsAllVersions by vm.preferredBundleTargetsAllVersionsFlow.collectAsStateWithLifecycle(false)
    val preferredBundleVersion by vm.preferredBundleVersionFlow.collectAsStateWithLifecycle(null)
    val bundleRecommendationDetails by vm.bundleRecommendationDetailsFlow.collectAsStateWithLifecycle(emptyList())
    var showBundleRecommendationDialog by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(bundlesLoading) {
        if (bundlesLoading) showBundleRecommendationDialog = false
    }
    var showMixedBundleDialog by rememberSaveable { mutableStateOf(false) }
    var showMixedRevancedPatcherDialog by rememberSaveable { mutableStateOf(false) }
    var showPatchSummaryDialog by rememberSaveable { mutableStateOf(false) }
    var showPatchModeDialog by rememberSaveable { mutableStateOf(false) }

    vm.removedPatchesNotice?.let { notice ->
        AlertDialog(
            onDismissRequest = vm::dismissRemovedPatchesNotice,
            title = {
                CenteredDialogTitle(
                    pluralStringResource(
                        R.plurals.removed_saved_patches_title,
                        notice.patchNames.size,
                        notice.patchNames.size
                    )
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        pluralStringResource(
                            R.plurals.removed_saved_patches_message_quantity,
                            notice.patchNames.size
                        )
                    )
                    app.universal.patch.manager.ui.component.LazyColumnWithScrollbar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        thumbLength = app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH,
                        reserveScrollbarSpace = true,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(notice.patchNames) { patchName ->
                            Text(text = "• $patchName")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::dismissRemovedPatchesNotice) {
                    Text(stringResource(R.string.ok))
                }
            }
        )
    }

    val allowIncompatiblePatches by vm.prefs.disablePatchVersionCompatCheck.getAsState()
    val suggestedVersionSafeguard by vm.prefs.suggestedVersionSafeguard.getAsState()
    val patchAvailabilityEnabled by vm.prefs.patchAvailabilityEnabled.getAsState()
    val bundleRecommendationsEnabled = allowIncompatiblePatches && !suggestedVersionSafeguard
    val patches = vm.getPatches(bundles, allowIncompatiblePatches)
    val selectedPatchCount = patches.values.sumOf { it.size }
    val downloadedApps by vm.downloadedApps.collectAsStateWithLifecycle(emptyList())
    val resolveNavigationVersion: (SelectedApp) -> SelectedApp = remember(
        downloadedApps,
        vm.selectedAppInfo,
        vm.selectedApp,
        selectedBundleOverride,
        preferredBundleVersion,
        bundleTargetsAllVersions,
        selectedBundleUid
    ) {
        { app ->
            val preferredVersion = if (bundleTargetsAllVersions && selectedBundleUid != null) {
                null
            } else {
                selectedBundleOverride?.takeUnless { it.isBlank() }
                    ?: preferredBundleVersion?.takeUnless { it.isBlank() }
            }
            val fileVersion = when (app) {
                is SelectedApp.Download -> app.version?.takeUnless { it.isBlank() }
                else -> null
            }
            val versionOverride = fileVersion
                ?: preferredVersion
                ?: vm.selectedAppInfo?.versionName?.takeUnless { it.isNullOrBlank() }
                ?: app.version?.takeUnless { it.isNullOrBlank() }
                ?: downloadedApps.firstOrNull()?.version?.takeUnless { it.isNullOrBlank() }
            if (versionOverride.isNullOrBlank()) return@remember app
            when (app) {
                is SelectedApp.Download -> app.copy(
                    version = versionOverride,
                    versionCode = app.versionCode.takeIf { app.version == versionOverride }
                )
                is SelectedApp.Search -> app.copy(
                    version = versionOverride,
                    versionCode = app.versionCode.takeIf { app.version == versionOverride }
                )
                is SelectedApp.Local, is SelectedApp.Installed -> app
            }
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = vm::handlePluginActivityResult
    )
    EventEffect(flow = vm.launchActivityFlow) { intent ->
        try {
            launcher.launch(intent)
        } catch (error: RuntimeException) {
            vm.handlePluginActivityLaunchFailure(error)
        }
    }
    val fs = koinInject<Filesystem>()
    val useCustomFilePicker by vm.prefs.useCustomFilePicker.getAsState()
    val selectedAppApkInputDirectory by vm.prefs.selectedAppApkInputLastDirectory.getAsState()
    val pickerScope = rememberCoroutineScope()
    val storageRoots = remember { fs.storageRoots() }
    var showStorageDialog by rememberSaveable { mutableStateOf(false) }
    val (permissionContract, permissionName) = remember { fs.permissionContract() }
    val permissionLauncher =
        rememberLauncherForActivityResult(permissionContract) { granted ->
            if (granted) {
                showStorageDialog = true
            }
        }
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedGetContent {
            selectedAppApkInputDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        if (uri != null) {
            pickerScope.launch {
                vm.prefs.selectedAppApkInputLastDirectory.update(
                    uri.toPickerDirectoryUri().toString()
                )
            }
            vm.handleStorageResult(uri)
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
            openDocumentLauncher.launch("application/*")
        }
    }
    LaunchedEffect(useCustomFilePicker) {
        if (!useCustomFilePicker) {
            showStorageDialog = false
        }
    }
    EventEffect(flow = vm.requestStorageSelection) {
        openStoragePicker()
    }
    if (showStorageDialog && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                showStorageDialog = false
                vm.handleStorageFile(path?.let { File(it.toString()) })
            },
            fileFilter = ::isAllowedApkFile,
            allowDirectorySelection = false,
            lastDirectoryPreference = vm.prefs.selectedAppApkInputLastDirectory
        )
    }
    val composableScope = rememberCoroutineScope()
    val selectedPatchSummary = remember(bundles, patches, context) {
        if (patches.isEmpty()) return@remember emptyList<AppliedPatchBundleUi>()
        patches.entries.mapNotNull { (bundleUid, patchNames) ->
            if (patchNames.isEmpty()) return@mapNotNull null
            val bundle = bundles.firstOrNull { it.uid == bundleUid }
            val patchInfos = bundle?.forSelection()?.patches
                ?.filter { it.name in patchNames }
                ?.sortedBy { it.name }
                ?: emptyList()
            val missingNames = patchNames
                .filterNot { name -> patchInfos.any { it.name == name } }
                .distinct()
                .sorted()
            val fallbackName = if (bundleUid == 0) {
                context.getString(R.string.patches_name_default)
            } else {
                context.getString(R.string.patches_name_fallback)
            }
            val title = bundle?.name ?: "$fallbackName (#$bundleUid)"

            AppliedPatchBundleUi(
                uid = bundleUid,
                title = title,
                version = bundle?.version,
                patchInfos = patchInfos,
                fallbackNames = missingNames,
                bundleAvailable = bundle != null
            )
        }.sortedBy { it.title.lowercase(Locale.ROOT) }
    }
    val selectedPatchOptions = vm.getOptionsFiltered(bundles)
    val missingRuntimeKind = remember(bundles, patches, loadedRuntimes) {
        val activeBundles = bundles.filter { !patches[it.uid].isNullOrEmpty() }
        activeBundles.firstNotNullOfOrNull { bundle ->
            when (bundle.bundleType) {
                PatchBundleType.MORPHE -> PatcherRuntimeKind.MORPHE.takeIf { it !in loadedRuntimes }
                PatchBundleType.RESEAM -> PatcherRuntimeKind.RESEAM.takeIf { it !in loadedRuntimes }
                PatchBundleType.REVANCED -> PatcherRuntimeKind.REVANCED_V22.takeIf {
                    PatcherRuntimeKind.REVANCED_V22 !in loadedRuntimes &&
                        PatcherRuntimeKind.REVANCED_V21 !in loadedRuntimes
                }
                PatchBundleType.AMPLE -> null
            }
        }
    }
    val hasAnyEngine = remember(loadedRuntimes) {
        loadedRuntimes.keys.any { it != PatcherRuntimeKind.SHARED_SUPPORT }
    }
    var checkingPatch by remember { mutableStateOf(false) }
    suspend fun launchPatchFlow(fromMirror: Boolean = false) {
        if (checkingPatch || submittingPatch || bundlesLoading) return
        if (!hasAnyEngine) {
            download.cancel()
            context.toast(context.getString(R.string.runtime_none_installed_to_patch))
            onOpenRuntimesClick()
            return
        }
        if (missingRuntimeKind != null) {
            download.cancel()
            context.toast(context.getString(R.string.runtime_required_to_patch, missingRuntimeKind.displayName))
            onOpenRuntimesClick()
            return
        }
        checkingPatch = true
        try {
            val showSummary = vm.prefs.showPatchSelectionSummary.get()
            while (true) {
                val scoped = vm.awaitPatchConfiguration()
                val selection = vm.getPatches(scoped.bundles, scoped.allowIncompatible)
                if (selection.values.none { it.isNotEmpty() }) {
                    val message = if (vm.needsMatchingBuild(scoped.bundles)) R.string.patch_selection_needs_matching_build
                        else R.string.no_patches_selected
                    context.toast(context.getString(message))
                    return
                }
                val mixedBundles = patchBundleRepository.selectionHasMixedBundleTypes(selection)
                val mixedRevancedVersions = !mixedBundles &&
                    patchBundleRepository.selectionHasMixedRevancedPatcherVersions(selection)
                val options = vm.getOptionsFiltered(scoped.bundles)
                if (!vm.isCurrentPatchConfiguration(scoped) ||
                    selection != vm.getPatches(scoped.bundles, scoped.allowIncompatible)
                ) continue

                if (fromMirror && download.state?.stage != AutoStage.Ready) return
                when {
                    mixedBundles -> showMixedBundleDialog = true
                    mixedRevancedVersions -> showMixedRevancedPatcherDialog = true
                    !vm.hasSetRequiredOptions(scoped, selection) -> onRequiredOptions(
                        scoped.app,
                        vm.getCustomPatches(scoped.bundles, scoped.allowIncompatible),
                        options
                    )
                    showSummary -> showPatchSummaryDialog = true
                    else -> onPatchClick()
                }
                return
            }
        } finally {
            checkingPatch = false
        }
    }

    val sourceError by vm.errorFlow.collectAsStateWithLifecycle(null)
    val mirrorEnabled = !batchQueueMode && vm.allowAutoDownload
    var mirrorVersion by rememberSaveable(selectedBundleUid, selectedBundleOverride, bundleTargetsAllVersions) {
        mutableStateOf<String?>(null)
    }
    var choosingVersion by rememberSaveable { mutableStateOf(false) }
    val target = if (mirrorEnabled && stage == null && (choosingVersion || vm.selectedApp is SelectedApp.Search)) {
        val recommendation by remember(vm, bundles, selectedBundleUid, selectedBundleOverride,
            bundleTargetsAllVersions, mirrorVersion) {
            derivedStateOf { vm.mirrorTarget(mirrorVersion) }
        }
        recommendation
    } else null
    val mirror = target?.takeIf { vm.selectedApp is SelectedApp.Search }
    val error = sourceError.takeIf { mirror == null }
    val requiredVersion by vm.requiredVersion.collectAsStateWithLifecycle(null)
    val installed = vm.installedAppData
    LaunchedEffect(installed, bundlesLoading, mirror, requiredVersion) {
        if (installed != null && !bundlesLoading && mirror != null && mirrorVersion == null &&
            download.state == null && !vm.sourceSelectionRequired) {
            val (app, meta) = installed
            val required = vm.requiredVersion.first()
            if ((required == null || required == app.version) &&
                (meta == null || meta.installType == InstallType.SAVED ||
                    meta.installType == InstallType.MOUNT && vm.hasRoot) &&
                mirror.supportsInstalled(app.version, app.versionCode) &&
                vm.selectedApp is SelectedApp.Search && download.state == null
            ) vm.selectedApp = app
        }
    }
    if (choosingVersion && target != null) {
        AlertDialog(
            onDismissRequest = { choosingVersion = false },
            title = { Text("APKMirror") },
            text = {
                LazyColumn {
                    item { Text(stringResource(if (target.conflict) R.string.auto_conflict else R.string.auto_versions)) }
                    if (!target.conflict) items(target.choices.toList()) { choice ->
                        TextButton(onClick = {
                            mirrorVersion = choice
                            vm.selectedApp = SelectedApp.Search(packageName, choice)
                            choosingVersion = false
                        }) { Text(choice) }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    choosingVersion = false
                    vm.requestLocalSelection()
                }) { Text(stringResource(R.string.auto_file)) }
            },
            dismissButton = {
                TextButton(onClick = { choosingVersion = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    if (stage != null) {
        LaunchedEffect(stage, bundlesLoading) {
            if (stage == AutoStage.Ready && !bundlesLoading) {
                launchPatchFlow(fromMirror = true)
                if (download.state?.stage == AutoStage.Ready) download.cancel()
            }
        }
        AutoDownloadScreen(download) {
            download.cancel()
            vm.requestLocalSelection()
        }
        return
    }
    val profileLaunchState by vm.profileLaunchState.collectAsStateWithLifecycle(null)

    vm.universalFallbackDialogSubject?.let {
        UniversalFallbackVersionDialog(
            onContinue = vm::continueWithUniversalFallbackSelection,
            onDismiss = vm::dismissUniversalFallbackDialog
        )
    }

    vm.nonSuggestedVersionDialogSubject?.let { local ->
        NonSuggestedVersionDialog(
            suggestedVersion = vm.nonSuggestedVersionDialogSuggestedVersion
                ?.takeUnless { it.isBlank() }
                ?: local.version,
            suggestedVersionCodes = vm.nonSuggestedVersionDialogSuggestedVersionCodes,
            requiresUniversalPatchesEnabled = vm.nonSuggestedVersionDialogRequiresUniversalEnabled,
            onDismiss = vm::dismissNonSuggestedVersionDialog
        )
    }

    val scrollBehavior = rememberAppBarScrollBehavior()

    LaunchedEffect(profileLaunchState, vm.selectedApp) {
        if (profileLaunchState == null) return@LaunchedEffect
        if (!vm.shouldAutoLaunchProfile()) return@LaunchedEffect
        val appSource = vm.selectedApp
        if (appSource is SelectedApp.Search) return@LaunchedEffect
        val autoPatch = vm.shouldAutoPatchProfile()
        if (autoPatch) {
            vm.markProfileAutoLaunchConsumed()
            launchPatchFlow()
        } else {
            // A profile may have been restored before an APK was chosen. Use its now-scoped IDs and options.
            val scoped = vm.awaitPatchConfiguration()
            vm.markProfileAutoLaunchConsumed()
            onPatchSelectorClick(resolveNavigationVersion(scoped.app),
                vm.getCustomPatches(scoped.bundles, scoped.allowIncompatible), vm.getOptionsFiltered(scoped.bundles))
        }
    }

    val resolvedAppTitle = remember(vm.selectedAppInfoLabelOverride, vm.selectedAppInfo, packageName) {
        vm.selectedAppInfoLabelOverride?.takeIf { it.isNotBlank() }
            ?: vm.selectedAppInfo?.applicationInfo?.loadLabel(context.packageManager)?.toString()
                ?.takeIf { it.isNotBlank() }
            ?: packageName
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = resolvedAppTitle,
                scrollBehavior = scrollBehavior,
                onBackClick = onBackClick
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        val plugins by vm.plugins.collectAsStateWithLifecycle(emptyList())
        val apkDownloadHelpers by vm.apkDownloadHelpers.collectAsStateWithLifecycle(emptyList())

        if (vm.showSourceSelector) {
            val selectionRecommendedVersion by vm.selectionRecommendedVersionFlow.collectAsStateWithLifecycle(null)
            val effectiveVersion =
                if (bundleTargetsAllVersions && selectedBundleUid != null) null
                else selectedBundleOverride?.takeUnless { it.isBlank() }
                    ?: preferredBundleVersion
                    ?: selectionRecommendedVersion
                    ?: vm.desiredVersion

            AppSourceSelectorDialog(
                plugins = plugins,
                apkDownloadHelpers = apkDownloadHelpers,
                installedApp = vm.installedAppData,
                searchApp = SelectedApp.Search(
                    vm.packageName,
                    effectiveVersion
                ),
                activeSearchJob = vm.activePluginAction,
                hasRoot = vm.hasRoot,
                downloadedApps = downloadedApps,
                includeAutoOption = !mirrorEnabled && !vm.sourceSelectionRequired,
                requiredVersion = requiredVersion,
                onDismissRequest = vm::dismissSourceSelector,
                onSelectPlugin = vm::searchUsingPlugin,
                onSelectApkDownloadHelper = vm::searchUsingApkDownloadHelper,
                onSelectDownloaded = vm::selectDownloadedApp,
                onSelectLocal = vm::requestLocalSelection,
                onMirror = if (!batchQueueMode && vm.allowAutoDownload) ({
                    vm.dismissSourceSelector()
                    choosingVersion = true
                }) else null,
                onBrowserApk = vm::handleStorageFile,
                onSelect = {
                    vm.selectedApp = it
                    vm.dismissSourceSelector()
                }
            )
        }

        ColumnWithScrollbar(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val concreteVersion = version?.takeUnless { bundleTargetsAllVersions && selectedBundleUid != null }
            val versionLabel = when {
                bundleTargetsAllVersions && selectedBundleUid != null ->
                    stringResource(R.string.bundle_version_all_versions)
                version != null -> version
                else -> stringResource(R.string.selected_app_meta_any_version)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                AppIcon(
                    packageInfo = vm.selectedAppInfo,
                    iconOverride = vm.selectedAppInfoIconOverride,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    packageName = packageName
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = packageName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AppVersion(
                        appInfo = vm.selectedAppInfo,
                        versionName = versionLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        prefixVersion = concreteVersion != null,
                        copyVersionOnLongPress = concreteVersion != null
                    )
                }
            }

            FlatActionRow(
                title = stringResource(R.string.apk_source_selector_item),
                subtitle = when (val app = vm.selectedApp) {
                    is SelectedApp.Search -> mirror?.version?.let { "APKMirror, $it" }
                        ?: stringResource(if (mirror == null) R.string.apk_source_auto else R.string.auto_versions)
                    is SelectedApp.Installed -> "${stringResource(R.string.apk_source_installed)}, ${app.version}"
                    is SelectedApp.Download -> stringResource(
                        R.string.apk_source_downloader,
                        plugins.firstOrNull { it.id == app.data.pluginId }?.name
                            ?: plugins.firstOrNull {
                                it.packageName == app.data.pluginPackageName &&
                                    (app.data.pluginClassName == null || it.className == app.data.pluginClassName)
                            }
                            ?.name
                            ?: app.data.pluginPackageName
                    )
                    is SelectedApp.Local ->
                        stringResource(if (app.temporary) R.string.apk_source_local else R.string.apk_source_downloaded) +
                            ", ${app.version}"
                },
                icon = Icons.Outlined.Save,
                onClick = { vm.showSourceSelector() }
            )

            if (error == null) {
                val preparing = checkingPatch || submittingPatch
                val actionLabel = if (preparing) {
                    stringResource(R.string.preparing_to_patch)
                } else if (mirror?.version != null) {
                    "${stringResource(R.string.patch)} · APKMirror, ${mirror.version}"
                } else {
                    stringResource(if (batchQueueMode) R.string.save else R.string.patch)
                }
                PrimaryActionButton(
                    text = actionLabel,
                    icon = if (batchQueueMode) Icons.Outlined.Save else Icons.Default.AutoFixHigh,
                    enabled = !preparing && !bundlesLoading,
                    onClick = {
                        when {
                            mirror == null -> composableScope.launch { launchPatchFlow() }
                            mirror.version == null -> choosingVersion = true
                            else -> download.start(mirror)
                        }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            PreflightNotices(
                needsMicroG = !vm.usingMountInstall &&
                    patches.values.any { keys -> keys.any { it.isGmsCoreSupportKey() } }
            )

            if (!hasAnyEngine) {
                FlatNoticeRow(
                    icon = Icons.Outlined.WarningAmber,
                    text = stringResource(R.string.runtime_none_installed_to_patch),
                    isWarning = true,
                    onClick = onOpenRuntimesClick
                )
                FlatDivider()
            } else if (missingRuntimeKind != null) {
                FlatNoticeRow(
                    icon = Icons.Outlined.WarningAmber,
                    text = stringResource(R.string.runtime_required_to_patch, missingRuntimeKind.displayName),
                    isWarning = true,
                    onClick = onOpenRuntimesClick
                )
                FlatDivider()
            }

            FlatActionRow(
                title = stringResource(R.string.patch_selector_item),
                subtitle = stringResource(
                    R.string.patch_selector_item_description,
                    selectedPatchCount
                ),
                icon = Icons.Outlined.Extension,
                enabled = !bundlesLoading,
                onClick = {
                    composableScope.launch {
                        val scoped = vm.awaitPatchConfiguration()
                        onPatchSelectorClick(
                            resolveNavigationVersion(scoped.app),
                            vm.getCustomPatches(scoped.bundles, scoped.allowIncompatible),
                            vm.getOptionsFiltered(scoped.bundles)
                        )
                    }
                }
            )
            FlatDivider()

            if (vm.hasRoot && patchAvailabilityEnabled) {
                FlatActionRow(
                    title = stringResource(R.string.patch_mode_title),
                    subtitle = stringResource(
                        if (vm.usingMountInstall) R.string.patch_mode_mount
                        else R.string.patch_mode_standard
                    ),
                    icon = Icons.Outlined.Tune,
                    onClick = { showPatchModeDialog = true }
                )
                FlatDivider()
            }

            if (bundlesLoading || bundleRecommendationDetails.isNotEmpty()) {
                val selectedDetail = bundleRecommendationDetails.firstOrNull { it.bundleUid == selectedBundleUid }
                val overrideVersion = selectedBundleOverride
                val bundleSummary = if (bundlesLoading) {
                    stringResource(R.string.loading)
                } else if (selectedDetail != null) {
                    var versionIsExperimental = false
                    val recVersionLabel = when {
                        overrideVersion != null ->
                            suggestedVersionLabel(
                                versionName = overrideVersion,
                                versionCodes = selectedDetail.versionCodesFor(overrideVersion),
                                displayVersion = stringResource(R.string.version_label, overrideVersion)
                            ).also {
                                versionIsExperimental = selectedDetail.otherSupportedVersions
                                    .firstOrNull { info -> info.version == overrideVersion }
                                    ?.experimental == true
                            }

                        selectedDetail.recommendedVersion != null ->
                            suggestedVersionLabel(
                                versionName = selectedDetail.recommendedVersion,
                                versionCodes = selectedDetail.recommendedVersionCodes,
                                displayVersion = stringResource(
                                    R.string.version_label,
                                    selectedDetail.recommendedVersion
                                )
                            ).also {
                                versionIsExperimental = selectedDetail.recommendedVersionExperimental
                            }

                        selectedDetail.supportsAllVersions ->
                            stringResource(R.string.bundle_version_all_versions)

                        selectedDetail.otherSupportedVersions.isNotEmpty() -> {
                            val firstVersion = selectedDetail.otherSupportedVersions.first()
                            versionIsExperimental = firstVersion.experimental
                            suggestedVersionLabel(
                                versionName = firstVersion.version,
                                versionCodes = firstVersion.versionCodes,
                                displayVersion = stringResource(
                                    R.string.version_label,
                                    firstVersion.version
                                )
                            )
                        }

                        else -> stringResource(R.string.bundle_version_no_version)
                    }
                    val displayVersionLabel = if (versionIsExperimental) {
                        "$recVersionLabel (${stringResource(R.string.patch_bundle_experimental_version_label)})"
                    } else {
                        recVersionLabel
                    }
                    stringResource(
                        R.string.bundle_version_item_description_selected,
                        selectedDetail.name,
                        displayVersionLabel
                    )
                } else {
                    stringResource(R.string.bundle_version_item_description_default)
                }
                FlatActionRow(
                    title = stringResource(R.string.bundle_version_item),
                    subtitle = bundleSummary,
                    icon = Icons.Outlined.Source,
                    enabled = !bundlesLoading,
                    onClick = { showBundleRecommendationDialog = true }
                )
                FlatDivider()
            }

            error?.let {
                Text(
                    stringResource(it.resourceId),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            val needsInternet =
                vm.selectedApp.let { it is SelectedApp.Search || it is SelectedApp.Download }
            when {
                !needsInternet -> {}
                !networkConnected -> {
                    FlatDivider()
                    FlatNoticeRow(
                        isWarning = true,
                        icon = Icons.Outlined.WarningAmber,
                        text = stringResource(R.string.network_unavailable_warning)
                    )
                }
                networkMetered -> {
                    FlatDivider()
                    FlatNoticeRow(
                        isWarning = true,
                        icon = Icons.Outlined.WarningAmber,
                        text = stringResource(R.string.network_metered_warning)
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showBundleRecommendationDialog && !bundlesLoading && bundleRecommendationDetails.isNotEmpty()) {
        BundleVersionSelectionDialog(
            appInfo = vm.selectedAppInfo,
            details = bundleRecommendationDetails,
            selectedUid = selectedBundleUid,
            selectedOverride = selectedBundleOverride,
            recommendationsEnabled = bundleRecommendationsEnabled,
            onSelect = { uid, override, targetsAllVersions ->
                vm.selectBundleRecommendation(uid, override, targetsAllVersions)
            },
            onDismissRequest = { showBundleRecommendationDialog = false }
        )
    }

    if (showMixedBundleDialog) {
        AlertDialogExtended(
            onDismissRequest = { showMixedBundleDialog = false },
            confirmButton = {
                TextButton(onClick = { showMixedBundleDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.mixed_patch_bundles_title)) },
            text = { Text(stringResource(R.string.mixed_patch_bundles_description)) }
        )
    }

    if (showMixedRevancedPatcherDialog) {
        AlertDialogExtended(
            onDismissRequest = { showMixedRevancedPatcherDialog = false },
            confirmButton = {
                TextButton(onClick = { showMixedRevancedPatcherDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            },
            title = { CenteredDialogTitle(stringResource(R.string.mixed_revanced_patcher_versions_title)) },
            text = { Text(stringResource(R.string.mixed_revanced_patcher_versions_description)) }
        )
    }

    if (showPatchSummaryDialog) {
        AppliedPatchesDialog(
            bundles = selectedPatchSummary,
            onDismissRequest = { showPatchSummaryDialog = false },
            titleRes = R.string.patch_confirmation_title,
            sectionHeaderRes = R.string.selected_patches_title,
            sectionSubtitleRes = R.string.patch_confirmation_subtitle,
            optionsByBundle = selectedPatchOptions,
            confirmTextRes = if (batchQueueMode) R.string.save else R.string.continue_,
            onConfirm = {
                showPatchSummaryDialog = false
                onPatchClick()
            }
        )
    }

    if (patchAvailabilityEnabled && showPatchModeDialog) {
        PatchModeDialog(
            useMount = vm.usingMountInstall,
            onSelect = vm::selectPatchMode,
            onDismissRequest = { showPatchModeDialog = false }
        )
    }
}

// UI behavior adapted from Morphe, see third-party/NOTICE for more information.
// https://github.com/MorpheApp/morphe-manager/pull/747
@Composable
private fun PatchModeDialog(
    useMount: Boolean,
    onSelect: (Boolean) -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialogExtended(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        },
        title = { CenteredDialogTitle(stringResource(R.string.patch_mode_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.patch_mode_dialog_description),
                    style = MaterialTheme.typography.bodyMedium
                )
                listOf(
                    false to R.string.patch_mode_standard,
                    true to R.string.patch_mode_mount
                ).forEach { (mount, label) ->
                    ListItem(
                        selected = useMount == mount,
                        headlineContent = { Text(stringResource(label)) },
                        leadingContent = {
                            ListItemRadioButton(selected = useMount == mount)
                        },
                        onClick = {
                            onSelect(mount)
                            onDismissRequest()
                        }
                    )
                }
            }
        }
    )
}

private fun BundleRecommendationDetail.versionCodesFor(version: String): Set<Long> =
    if (recommendedVersion == version) {
        recommendedVersionCodes
    } else {
        otherSupportedVersions.firstOrNull { it.version == version }?.versionCodes.orEmpty()
    }

@Composable
private fun BundleVersionSelectionDialog(
    appInfo: PackageInfo?,
    details: List<BundleRecommendationDetail>,
    selectedUid: Int?,
    selectedOverride: String?,
    recommendationsEnabled: Boolean,
    onSelect: (Int?, String?, Boolean) -> Unit,
    onDismissRequest: () -> Unit
) {
    var otherVersionsBundleUid by rememberSaveable { mutableStateOf<Int?>(null) }

    AlertDialogExtended(
        wide = true,
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        },
        title = {
            Text(
                text = stringResource(R.string.bundle_version_dialog_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        textBottomPadding = 8.dp,
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                item(key = "description") {
                    Text(
                        stringResource(R.string.bundle_version_dialog_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
                item(key = "default") {
                    BundleVersionOptionRow(
                        title = stringResource(R.string.bundle_version_dialog_default),
                        subtitle = stringResource(R.string.bundle_version_dialog_default_subtitle),
                        selected = selectedUid == null,
                        onClick = { onSelect(null, null, false) },
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
                if (!recommendationsEnabled) {
                    item(key = "locked_hint") {
                        SafeguardHintCard(
                            title = stringResource(R.string.bundle_version_dialog_locked_title),
                            description = stringResource(R.string.bundle_version_dialog_locked_hint),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        )
                    }
                }
                items(
                    items = details,
                    key = { it.bundleUid }
                ) { detail ->
                    val isSelectedBundle = selectedUid == detail.bundleUid
                    BundleRecommendationCard(
                        appInfo = appInfo,
                        detail = detail,
                        isActive = isSelectedBundle,
                        selectedOverride = if (isSelectedBundle) selectedOverride else null,
                        enabled = recommendationsEnabled,
                        onSelectRecommended = { useAllVersions ->
                            onSelect(detail.bundleUid, null, useAllVersions)
                        },
                        onShowOtherVersions = {
                            if (recommendationsEnabled) {
                                otherVersionsBundleUid = detail.bundleUid
                            }
                        }
                    )
                }
            }
        }
    )

    val targetDetail = details.firstOrNull {
        it.bundleUid == otherVersionsBundleUid && it.otherSupportedVersions.isNotEmpty()
    }?.takeIf { recommendationsEnabled }
    if (targetDetail == null && otherVersionsBundleUid != null) {
        LaunchedEffect(otherVersionsBundleUid) {
            otherVersionsBundleUid = null
        }
    }
    if (targetDetail != null) {
        OtherSupportedVersionsSelectionDialog(
            appInfo = appInfo,
            detail = targetDetail,
            selectedOverride = if (selectedUid == targetDetail.bundleUid) selectedOverride else null,
            onSelect = { version ->
                onSelect(targetDetail.bundleUid, version, false)
                otherVersionsBundleUid = null
            },
            onDismissRequest = { otherVersionsBundleUid = null }
        )
    }

}

@Composable
private fun BundleRecommendationCard(
    appInfo: PackageInfo?,
    detail: BundleRecommendationDetail,
    isActive: Boolean,
    selectedOverride: String?,
    enabled: Boolean,
    onSelectRecommended: (Boolean) -> Unit,
    onShowOtherVersions: () -> Unit
) {
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .alpha(if (enabled) 1f else 0.5f),
        shape = MaterialTheme.shapes.large.withClassicCorner(20.dp),
        color = containerColor,
        tonalElevation = if (isActive) 6.dp else 2.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val nameScrollState = rememberScrollState()
                Text(
                    detail.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .consumeHorizontalScroll(nameScrollState)
                )
                if (isActive && selectedOverride == null) {
                    SelectionBadge(
                        text = stringResource(R.string.bundle_version_dialog_selected_indicator),
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
            }

            val recommendedLabel = when {
                detail.recommendedVersion != null ->
                    suggestedVersionLabel(
                        versionName = detail.recommendedVersion,
                        versionCodes = detail.recommendedVersionCodes,
                        displayVersion = stringResource(
                            R.string.version_label,
                            detail.recommendedVersion
                        )
                    )
                detail.supportsAllVersions ->
                    stringResource(R.string.bundle_version_all_versions)
                else -> stringResource(R.string.bundle_version_no_version)
            }

            BundleVersionOptionRow(
                title = stringResource(R.string.bundle_version_dialog_recommended, recommendedLabel),
                subtitle = when {
                    detail.recommendedVersionExperimental ->
                        stringResource(R.string.patch_bundle_experimental_version_label)
                    detail.supportsAllVersions && detail.recommendedVersion == null ->
                        stringResource(R.string.other_supported_versions_all)
                    else -> null
                },
                selected = isActive && selectedOverride == null,
                enabled = enabled,
                onClick = {
                    val useAllVersions =
                        detail.supportsAllVersions && detail.recommendedVersion == null
                    onSelectRecommended(useAllVersions)
                },
                modifier = Modifier.fillMaxWidth()
            )

            if (selectedOverride != null) {
                Column(
                    modifier = Modifier.align(Alignment.Start),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SelectionBadge(
                        text = stringResource(
                            R.string.bundle_version_dialog_selected_override,
                            suggestedVersionLabel(
                                versionName = selectedOverride,
                                versionCodes = detail.versionCodesFor(selectedOverride),
                                displayVersion = stringResource(
                                    R.string.version_label,
                                    selectedOverride
                                )
                            )
                        ),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    val overrideExperimental = detail.otherSupportedVersions
                        .firstOrNull { it.version == selectedOverride }
                        ?.experimental == true
                    if (overrideExperimental) {
                        SelectionBadge(
                            text = stringResource(R.string.patch_bundle_experimental_version_label),
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }

            when {
                detail.otherSupportedVersions.isNotEmpty() -> {
                    TextButton(
                        onClick = onShowOtherVersions,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 0.dp),
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Text(
                            stringResource(R.string.show_other_versions),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtherSupportedVersionsSelectionDialog(
    appInfo: PackageInfo?,
    detail: BundleRecommendationDetail,
    selectedOverride: String?,
    onSelect: (String?) -> Unit,
    onDismissRequest: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.close))
            }
        },
        title = { CenteredDialogTitle(stringResource(R.string.other_supported_versions_title, detail.name)) },
        text = {
            when {
                detail.otherSupportedVersions.isNotEmpty() -> {
                    val context = LocalContext.current

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            stringResource(R.string.bundle_version_dialog_other_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            detail.otherSupportedVersions.chunked(2).forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    row.forEach { info ->
                                        val label = suggestedVersionLabel(
                                            versionName = info.version,
                                            versionCodes = info.versionCodes,
                                            displayVersion = context.getString(
                                                R.string.version_label,
                                                info.version
                                            )
                                        )
                                        FilterChip(
                                            selected = selectedOverride == info.version,
                                            onClick = { onSelect(info.version) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp),
                                            label = {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    ExpandableText(
                                                        text = label,
                                                        textAlign = TextAlign.Center
                                                    )
                                                    if (info.experimental) {
                                                        ExperimentalVersionBadge()
                                                    }
                                                }
                                            }
                                        )
                                    }
                                    if (row.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
                detail.supportsAllVersions -> {
                    Text(
                        stringResource(R.string.other_supported_versions_all),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                else -> {
                    Text(
                        stringResource(R.string.other_supported_versions_empty),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    )
}

@Composable
private fun BundleVersionOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val primaryContentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryContentColor = if (selected) {
        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = MaterialTheme.shapes.large.withClassicCorner(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = primaryContentColor
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                RadioButton(
                    selected = selected,
                    enabled = enabled,
                    onClick = null,
                    modifier = Modifier.size(24.dp),
                    colors = RadioButtonDefaults.colors(
                        selectedColor = MaterialTheme.colorScheme.primary,
                        unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
            Column(
                modifier = Modifier
                    .padding(start = 12.dp)
                    .weight(1f)
            ) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = primaryContentColor)
                subtitle?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = secondaryContentColor
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
    contentColor: Color = MaterialTheme.colorScheme.primary
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        ExpandableText(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            collapsedSoftWrap = false,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
internal fun AppSourceSelectorDialog(
    plugins: List<LoadedDownloaderPlugin>,
    apkDownloadHelpers: List<ApkDownloadHelperContract.Helper> = emptyList(),
    installedApp: Pair<SelectedApp.Installed, InstalledApp?>?,
    searchApp: SelectedApp.Search,
    activeSearchJob: String?,
    hasRoot: Boolean,
    downloadedApps: List<DownloadedApp>,
    includeAutoOption: Boolean = true,
    requiredVersion: String?,
    onDismissRequest: () -> Unit,
    onSelectPlugin: (LoadedDownloaderPlugin) -> Unit,
    onSelectApkDownloadHelper: (ApkDownloadHelperContract.Helper) -> Unit = {},
    onSelectDownloaded: (DownloadedApp) -> Unit,
    onSelectLocal: (() -> Unit)?,
    onMirror: (() -> Unit)? = null,
    onBrowserApk: (java.io.File) -> Unit,
    onSelect: (SelectedApp) -> Unit,
) {
    val pm = org.koin.compose.koinInject<app.universal.patch.manager.util.PM>()
    var browserSince by rememberSaveable(searchApp, requiredVersion) { mutableStateOf<Long?>(null) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(browserSince, lifecycle) {
        val since = browserSince ?: return@LaunchedEffect
        lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            val file = app.universal.patch.manager.util.awaitBrowserApk(pm, searchApp.packageName,
                requiredVersion ?: searchApp.version, setOfNotNull(searchApp.versionCode), since)
            browserSince = null
            onBrowserApk(file)
        }
    }
    val browserContext = LocalContext.current
    val browserPrefs: app.universal.patch.manager.domain.manager.PreferencesManager = org.koin.compose.koinInject()
    val browserSearchHost by browserPrefs.searchEngineHost.getAsState()
    val canSelect = activeSearchJob == null
    val hasDownloadedApps = downloadedApps.isNotEmpty()
    val hasPlugins = plugins.isNotEmpty()
    val hasAutoChoice = hasDownloadedApps || hasPlugins
    var showDownloadedApps by remember { mutableStateOf(false) }

    AlertDialogExtended(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
        },
        title = { CenteredDialogTitle(stringResource(R.string.app_source_dialog_title)) },
        textHorizontalPadding = PaddingValues(horizontal = 0.dp),
        text = {
            LazyColumn {
                if (downloadedApps.isNotEmpty()) {
                    item(key = "downloaded_header") {
                        val icon = if (showDownloadedApps) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore
                        ListItem(
                            onClick = { showDownloadedApps = !showDownloadedApps },
                            headlineContent = { Text(stringResource(R.string.downloaded_apps)) },
                            trailingContent = { Icon(icon, null) },
                            colors = transparentListItemColors
                        )
                    }
                    if (showDownloadedApps) {
                        items(
                            items = downloadedApps,
                            key = { "downloaded_${it.packageName}_${it.version}" }
                        ) { downloadedApp ->
                            ListItem(
                                enabled = canSelect,
                                onClick = { onSelectDownloaded(downloadedApp) },
                                headlineContent = { Text(downloadedApp.version, Modifier.padding(start = 16.dp)) },
                                supportingContent = { Text(downloadedApp.packageName, Modifier.padding(start = 16.dp)) },
                                colors = transparentListItemColors
                            )
                        }
                    }
                }

                if (includeAutoOption) {
                    item(key = "auto") {
                        ListItem(
                            modifier = Modifier.enabled(hasAutoChoice || LocalExpressiveDesign.current),
                            enabled = canSelect && hasAutoChoice,
                            onClick = { onSelect(searchApp) },
                            headlineContent = { Text(stringResource(R.string.app_source_dialog_option_auto)) },
                            supportingContent = {
                                Text(
                                    if (hasAutoChoice)
                                        stringResource(R.string.app_source_dialog_option_auto_description)
                                    else
                                        stringResource(R.string.app_source_dialog_option_auto_unavailable)
                                )
                            },
                            colors = transparentListItemColors
                        )
                    }
                }

                installedApp?.let { (app, meta) ->
                    item(key = "installed") {
                        val (usable, text) = when {
                            meta?.installType == InstallType.MOUNT && !hasRoot -> false to stringResource(
                                R.string.app_source_dialog_option_installed_no_root
                            )
                            meta?.installType == InstallType.DEFAULT ||
                                meta?.installType == InstallType.PLAY_STORE ||
                                meta?.installType == InstallType.ROOT_PLAY_STORE ||
                                meta?.installType == InstallType.CUSTOM ||
                                meta?.installType == InstallType.SHIZUKU ||
                                meta?.installType == InstallType.SHIZUKU_PLAY_STORE ->
                                false to stringResource(R.string.already_patched)
                            requiredVersion != null && app.version != requiredVersion -> false to stringResource(
                                R.string.app_source_dialog_option_installed_version_not_suggested,
                                app.version
                            )

                            else -> true to app.version
                        }
                        ListItem(
                            modifier = Modifier.enabled(usable || LocalExpressiveDesign.current),
                            enabled = canSelect && usable,
                            onClick = { onSelect(app) },
                            headlineContent = { Text(stringResource(R.string.installed)) },
                            supportingContent = { Text(text) },
                            colors = transparentListItemColors
                        )
                    }
                }

                onMirror?.let { open ->
                    item(key = "apkmirror") {
                        ListItem(
                            enabled = canSelect,
                            onClick = open,
                            headlineContent = { Text(stringResource(R.string.auto_source)) },
                            colors = transparentListItemColors
                        )
                    }
                }
                onSelectLocal?.let { selectLocal ->
                    item(key = "storage") {
                        ListItem(
                            enabled = canSelect,
                            onClick = { selectLocal() },
                            headlineContent = { Text(stringResource(R.string.app_source_dialog_option_storage)) },
                            supportingContent = {
                                Text(stringResource(R.string.app_source_dialog_option_storage_description))
                            },
                            colors = transparentListItemColors
                        )
                    }
                }

                item(key = "browser_search") {
                    ListItem(
                        enabled = canSelect,
                        onClick = {
                            val query = listOfNotNull(
                                searchApp.packageName,
                                (requiredVersion ?: searchApp.version)?.takeIf { it.isNotBlank() }?.let {
                                    if (it.startsWith("v", ignoreCase = true)) it else "v$it"
                                },
                                android.os.Build.SUPPORTED_ABIS.firstOrNull()
                            ).joinToString(" ")
                            val host = browserSearchHost.trim().removePrefix("https://")
                                .removePrefix("http://").substringBefore('/').substringBefore('?')
                                .substringBefore('#').trim().ifBlank { "google.com" }
                            browserSince = System.currentTimeMillis()
                            browserContext.openUrl("https://$host/search?q=" + android.net.Uri.encode(query))
                        },
                        headlineContent = { Text(stringResource(R.string.source_search_browser)) },
                        supportingContent = { Text(stringResource(R.string.source_search_browser_description)) },
                        colors = transparentListItemColors
                    )
                }

                items(apkDownloadHelpers, key = { it.id }) { helper ->
                    ListItem(
                        enabled = canSelect,
                        onClick = {
                            onSelectApkDownloadHelper(helper)
                        },
                        headlineContent = { Text(helper.label) },
                        supportingContent = { Text(stringResource(R.string.downloader_plugin_type_helper)) },
                        trailingContent = (@Composable { LoadingIndicator() })
                            .takeIf { activeSearchJob == helper.id },
                        colors = transparentListItemColors
                    )
                }

                items(plugins, key = { "plugin_${it.id}" }) { plugin ->
                    ListItem(
                        enabled = canSelect,
                        onClick = { onSelectPlugin(plugin) },
                        headlineContent = { Text(plugin.shortDisplayName) },
                        trailingContent = (@Composable { LoadingIndicator() }).takeIf { activeSearchJob == plugin.id },
                        colors = transparentListItemColors
                    )
                }
            }
        }
    )
}
