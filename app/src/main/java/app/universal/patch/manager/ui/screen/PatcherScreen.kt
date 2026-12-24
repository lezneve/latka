package app.universal.patch.manager.ui.screen

import app.universal.patch.manager.ui.theme.withClassicCorner
import app.universal.patch.manager.ui.component.design.LinearProgressIndicator
import app.universal.patch.manager.ui.component.design.CircularProgressIndicator
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.FilledTonalButton
import app.universal.patch.manager.ui.component.design.TextButton
import android.os.Build
import android.net.Uri
import android.content.ClipData
import android.content.ClipboardManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.patcher.logger.PatchRunWarnings
import app.universal.patch.manager.ui.component.patcher.PatchWarningNotice
import app.universal.patch.manager.R
import app.universal.patch.manager.data.platform.Filesystem
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.ui.component.AppScaffold
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.model.State
import app.universal.patch.manager.ui.component.KeepScreenOn
import app.universal.patch.manager.ui.component.ConfirmDialog
import app.universal.patch.manager.ui.component.InterceptBackHandler
import app.universal.patch.manager.ui.component.InstallerStatusDialog
import app.universal.patch.manager.ui.component.TransparentLoadingDialog
import app.universal.patch.manager.ui.component.haptics.HapticExtendedFloatingActionButton
import app.universal.patch.manager.ui.component.patches.PathSelectorDialog
import app.universal.patch.manager.ui.component.RememberedCreateDocument
import app.universal.patch.manager.ui.component.toPickerDirectoryUri
import app.universal.patch.manager.ui.component.patcher.InstallerPickerDialog
import app.universal.patch.manager.ui.component.patcher.PatcherInformation
import app.universal.patch.manager.ui.component.patcher.FailedPatchNotice
import app.universal.patch.manager.ui.component.patcher.MicroGNotice
import app.universal.patch.manager.ui.component.patcher.PatcherInformationCard
import app.universal.patch.manager.patcher.worker.PatchTimeReport
import app.universal.patch.manager.ui.component.patcher.PatchTimeCard
import app.universal.patch.manager.ui.component.patcher.ApkSizeComparison
import app.universal.patch.manager.ui.component.patcher.ApkSizeCard
import app.universal.patch.manager.ui.component.patcher.Steps
import app.universal.patch.manager.ui.model.StepCategory
import app.universal.patch.manager.ui.model.signatureMetadataPatcherProgress
import app.universal.patch.manager.ui.model.SelectedApp
import app.universal.patch.manager.ui.viewmodel.PatcherViewModel
import app.universal.patch.manager.util.Options
import app.universal.patch.manager.util.PatchSelection
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.util.ExportNameFormatter
import app.universal.patch.manager.util.EventEffect
import app.universal.patch.manager.util.FilenameUtils
import app.universal.patch.manager.util.PatchedAppExportData
import app.universal.patch.manager.util.isAllowedApkFile
import app.universal.patch.manager.util.mutableStateSetOf
import app.universal.patch.manager.util.saver.snapshotStateSetSaver
import app.universal.patch.manager.util.toast
import org.koin.compose.koinInject
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import app.universal.patch.manager.ui.component.CenteredDialogTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatcherScreen(
    onBackClick: (SelectedApp) -> Unit,
    onBackToDashboard: () -> Unit,
    onReviewSelection: (SelectedApp, PatchSelection, Options, List<String>) -> Unit,
    viewModel: PatcherViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val signatureProgress by viewModel.signatureWorkflowProgress.collectAsState()
    val patcherProgress = signatureMetadataPatcherProgress(
        context = context,
        steps = viewModel.steps.toList(),
        subStepsById = viewModel.stepSubSteps.mapValues { it.value.toList() },
        progress = viewModel.progress,
        enabled = viewModel.signatureInjectionEnabled,
        injection = signatureProgress
    )
    val prefs: PreferencesManager = koinInject()
    val exportFormat by prefs.patchedAppExportFormat.getAsState()
    val useCustomFilePicker by prefs.useCustomFilePicker.getAsState()
    val patchedApkExportDirectory by prefs.patchedApkExportLastDirectory.getAsState()
    val patcherLogExportDirectory by prefs.patcherLogExportLastDirectory.getAsState()
    val patcherSplitSortMode by prefs.patcherSplitModuleSortMode.getAsState()
    val pickerScope = rememberCoroutineScope()
    val autoCollapsePatcherSteps by prefs.autoCollapsePatcherSteps.getAsState()
    val patcherInformationExpanded by prefs.patcherInformationExpanded.getAsState()
    val autoExpandRunningSteps by prefs.autoExpandRunningSteps.getAsState()
    val autoExpandRunningStepsExclusive by prefs.autoExpandRunningStepsExclusive.getAsState()
    val continueOnPatchError by prefs.continueOnPatchError.getAsState()
    val useExclusiveAutoExpand = autoExpandRunningSteps && autoExpandRunningStepsExclusive
    val savedAppsEnabled by prefs.enableSavedApps.getAsState()
    val installerManager: InstallerManager = koinInject()
    val exportMetadata = viewModel.exportMetadata
    val fallbackExportMetadata = remember(viewModel.packageName, viewModel.version) {
        PatchedAppExportData(
            appName = viewModel.packageName,
            packageName = viewModel.packageName,
            appVersion = viewModel.version ?: "unspecified"
        )
    }
    val exportFileName = remember(exportFormat, exportMetadata, fallbackExportMetadata) {
        ExportNameFormatter.format(exportFormat, exportMetadata ?: fallbackExportMetadata)
    }

    val patcherSucceeded by viewModel.patcherSucceeded.observeAsState(null)
    val patchWarnings by produceState(PatchRunWarnings(), viewModel, patcherSucceeded) {
        value = if (patcherSucceeded == true) viewModel.readPatchWarnings() else PatchRunWarnings()
    }
    val workerIsPatchingActive by viewModel.isPatchingActive.observeAsState(false)
    val isPatchingActive = workerIsPatchingActive || viewModel.signatureWorkflowRunning

    LaunchedEffect(patcherSucceeded) {
        if (patcherSucceeded == true) viewModel.maybeAutoInstall()
    }
    val canInstall by remember { derivedStateOf {
        patcherSucceeded == true && !viewModel.signatureWorkflowRunning &&
            (viewModel.installedPackageName != null || !viewModel.isInstalling)
    } }
    var showDismissConfirmationDialog by rememberSaveable { mutableStateOf(false) }
    var showInstallInProgressDialog by remember { mutableStateOf(false) }
    var showSavePatchedAppDialog by rememberSaveable { mutableStateOf(false) }
    var leaveToDashboardRequested by rememberSaveable { mutableStateOf(false) }
    var showLogActionsDialog by rememberSaveable { mutableStateOf(false) }
    var showLogExportPicker by rememberSaveable { mutableStateOf(false) }
    var showInstallerPicker by rememberSaveable { mutableStateOf(false) }
    var pendingLogExportFileName by rememberSaveable { mutableStateOf<String?>(null) }
    val fs: Filesystem = koinInject()
    val storageRoots = remember { fs.storageRoots() }
    val (permissionContract, permissionName) = remember { fs.permissionContract() }
    var showExportPicker by rememberSaveable { mutableStateOf(false) }
    var exportFileDialogState by remember { mutableStateOf<ExportApkDialogState?>(null) }
    var pendingExportConfirmation by remember { mutableStateOf<PendingExportConfirmation?>(null) }
    var logExportFileDialogState by remember { mutableStateOf<LogExportDialogState?>(null) }
    var pendingLogExportConfirmation by remember { mutableStateOf<PendingLogExportConfirmation?>(null) }
    val permissionLauncher =
        rememberLauncherForActivityResult(permissionContract) { granted ->
            if (granted) {
                showExportPicker = true
            }
        }
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedCreateDocument(if (exportMetadata?.fileExtension == "apks") "application/zip"
            else "application/vnd.android.package-archive") {
            patchedApkExportDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        uri?.let {
            pickerScope.launch {
                prefs.patchedApkExportLastDirectory.update(it.toPickerDirectoryUri().toString())
            }
        }
        viewModel.export(uri)
        showExportPicker = false
    }
    val logExportDocumentLauncher = rememberLauncherForActivityResult(
        contract = RememberedCreateDocument("text/plain") {
            patcherLogExportDirectory.takeIf(String::isNotBlank)?.let(Uri::parse)
        }
    ) { uri ->
        uri?.let {
            pickerScope.launch {
                prefs.patcherLogExportLastDirectory.update(it.toPickerDirectoryUri().toString())
            }
        }
        viewModel.exportLogsToUri(context, uri)
        showLogExportPicker = false
        pendingLogExportFileName = null
    }
    fun openExportPicker() {
        if (useCustomFilePicker) {
            if (fs.hasStoragePermission()) {
                showExportPicker = true
            } else {
                permissionLauncher.launch(permissionName)
            }
        } else {
            exportDocumentLauncher.launch(exportFileName)
        }
    }
    LaunchedEffect(useCustomFilePicker) {
        if (!useCustomFilePicker) {
            showExportPicker = false
            showLogExportPicker = false
            exportFileDialogState = null
            pendingExportConfirmation = null
            logExportFileDialogState = null
            pendingLogExportConfirmation = null
            pendingLogExportFileName = null
        }
    }

    fun leaveCurrentScreen() {
        if (leaveToDashboardRequested) {
            leaveToDashboardRequested = false
            onBackToDashboard()
        } else {
            onBackClick(viewModel.currentSelectedApp)
        }
    }

    fun requestLeave(toDashboard: Boolean) = when {
        viewModel.shouldConfirmPatchingCancellation() -> {
            leaveToDashboardRequested = toDashboard
            showDismissConfirmationDialog = true
        }
        viewModel.isInstalling -> {
            leaveToDashboardRequested = toDashboard
            showInstallInProgressDialog = true
        }
        patcherSucceeded == true &&
            viewModel.installedPackageName == null &&
            !viewModel.hasSavedPatchedApp &&
            savedAppsEnabled -> {
            leaveToDashboardRequested = toDashboard
            showSavePatchedAppDialog = true
        }
        else -> {
            leaveToDashboardRequested = toDashboard
            leaveCurrentScreen()
        }
    }

    fun onPageBack() = requestLeave(toDashboard = false)
    fun onPageBackToDashboard() = requestLeave(toDashboard = true)

    InterceptBackHandler(onBack = ::onPageBack)

    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onHostResumed()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val steps = patcherProgress.steps.groupBy { it.category }

    KeepScreenOn(isPatchingActive)

    if (showDismissConfirmationDialog) {
        ConfirmDialog(
            onDismiss = { showDismissConfirmationDialog = false },
            onConfirm = {
                showDismissConfirmationDialog = false
                leaveCurrentScreen()
            },
            title = stringResource(R.string.patcher_stop_confirm_title),
            description = stringResource(R.string.patcher_stop_confirm_description),
            icon = Icons.Outlined.Cancel
        )
    }

    if (showInstallInProgressDialog && viewModel.isInstalling) {
        AlertDialog(
            onDismissRequest = { showInstallInProgressDialog = false },
            icon = { Icon(Icons.Outlined.FileDownload, null) },
            title = {
                Text(
                    stringResource(
                        R.string.patcher_install_in_progress_title
                    )
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.patcher_install_in_progress
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showInstallInProgressDialog = false
                        leaveCurrentScreen()
                    }
                ) {
                    Text(stringResource(R.string.patcher_install_in_progress_leave))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showInstallInProgressDialog = false }
                ) {
                    Text(stringResource(R.string.patcher_install_in_progress_stay))
                }
            }
        )
    }

    if (showSavePatchedAppDialog) {
        SavePatchedAppDialog(
            onDismiss = { showSavePatchedAppDialog = false },
            onLeave = {
                showSavePatchedAppDialog = false
                leaveCurrentScreen()
            },
            onSave = {
                viewModel.savePatchedAppForLater(onResult = { success ->
                    if (success) {
                        showSavePatchedAppDialog = false
                        leaveCurrentScreen()
                    }
                })
            }
        )
    }

    if (showLogActionsDialog) {
        PatchLogActionsDialog(
            onDismiss = { showLogActionsDialog = false },
            onCopy = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                if (clipboard != null) {
                    val content = viewModel.getLogContent(context)
                    clipboard.setPrimaryClip(ClipData.newPlainText("Patch log", content))
                    context.toast(context.getString(R.string.patcher_log_copy_success))
                }
                showLogActionsDialog = false
            },
            onExport = {
                showLogActionsDialog = false
                pendingLogExportFileName = FilenameUtils.timestampedLogFileName("patcher")
                showLogExportPicker = true
            }
        )
    }

    if (showExportPicker && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                if (path == null) {
                    showExportPicker = false
                }
            },
            fileFilter = ::isAllowedApkFile,
            allowDirectorySelection = false,
            fileTypeLabel = ".apk",
            confirmButtonText = stringResource(R.string.save),
            onConfirm = { directory ->
                exportFileDialogState = ExportApkDialogState(directory, exportFileName)
            },
            lastDirectoryPreference = prefs.patchedApkExportLastDirectory
        )
    }
    if (showLogExportPicker && useCustomFilePicker) {
        PathSelectorDialog(
            roots = storageRoots,
            onSelect = { path ->
                if (path == null) {
                    showLogExportPicker = false
                    pendingLogExportFileName = null
                }
            },
            fileFilter = { false },
            allowDirectorySelection = true,
            fileTypeLabel = ".txt",
            confirmButtonText = stringResource(R.string.save),
            onConfirm = { directory ->
                logExportFileDialogState = LogExportDialogState(
                    directory,
                    pendingLogExportFileName ?: FilenameUtils.timestampedLogFileName("patcher")
                )
            },
            lastDirectoryPreference = prefs.patcherLogExportLastDirectory
        )
    }
    LaunchedEffect(showExportPicker, useCustomFilePicker, exportFileName) {
        if (showExportPicker && !useCustomFilePicker) {
            exportDocumentLauncher.launch(exportFileName)
        }
    }
    LaunchedEffect(showLogExportPicker, useCustomFilePicker, pendingLogExportFileName) {
        if (showLogExportPicker && !useCustomFilePicker) {
            val logFileName = pendingLogExportFileName
                ?: FilenameUtils.timestampedLogFileName("patcher")
            logExportDocumentLauncher.launch(logFileName)
        }
    }
    logExportFileDialogState?.let { state ->
        ExportLogFileNameDialog(
            initialName = state.fileName,
            onDismiss = {
                logExportFileDialogState = null
                pendingLogExportFileName = null
            },
            onConfirm = { fileName ->
                val trimmedName = fileName.trim()
                if (trimmedName.isBlank()) return@ExportLogFileNameDialog
                logExportFileDialogState = null
                pendingLogExportFileName = null
                val target = state.directory.resolve(trimmedName)
                if (Files.exists(target)) {
                    pendingLogExportConfirmation = PendingLogExportConfirmation(
                        directory = state.directory,
                        fileName = trimmedName
                    )
                } else {
                    viewModel.exportLogsToPath(context, target) { success ->
                        if (success) {
                            showLogExportPicker = false
                        }
                    }
                }
            }
        )
    }
    pendingLogExportConfirmation?.let { state ->
        ConfirmDialog(
            onDismiss = {
                pendingLogExportConfirmation = null
                logExportFileDialogState = LogExportDialogState(state.directory, state.fileName)
            },
            onConfirm = {
                pendingLogExportConfirmation = null
                viewModel.exportLogsToPath(context, state.directory.resolve(state.fileName)) { success ->
                    if (success) {
                        showLogExportPicker = false
                    }
                }
            },
            title = stringResource(R.string.export_overwrite_title),
            description = stringResource(R.string.export_overwrite_description, state.fileName),
            icon = Icons.Outlined.WarningAmber
        )
    }
    if (viewModel.logExportInProgress) {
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
                    stringResource(R.string.save_logs),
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
                        stringResource(R.string.patcher_log_exporting),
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
    exportFileDialogState?.let { state ->
        ExportApkFileNameDialog(
            initialName = state.fileName,
            onDismiss = { exportFileDialogState = null },
            onConfirm = { fileName ->
                val trimmedName = fileName.trim()
                if (trimmedName.isBlank()) return@ExportApkFileNameDialog
                exportFileDialogState = null
                val target = state.directory.resolve(trimmedName)
                if (Files.exists(target)) {
                    pendingExportConfirmation = PendingExportConfirmation(
                        directory = state.directory,
                        fileName = trimmedName
                    )
                } else {
                    viewModel.exportToPath(target) { success ->
                        if (success) {
                            showExportPicker = false
                        }
                    }
                }
            }
        )
    }
    pendingExportConfirmation?.let { state ->
        ConfirmDialog(
            onDismiss = {
                pendingExportConfirmation = null
                exportFileDialogState = ExportApkDialogState(state.directory, state.fileName)
            },
            onConfirm = {
                pendingExportConfirmation = null
                viewModel.exportToPath(state.directory.resolve(state.fileName)) { success ->
                    if (success) {
                        showExportPicker = false
                    }
                }
            },
            title = stringResource(R.string.export_overwrite_title),
            description = stringResource(R.string.export_overwrite_description, state.fileName),
            icon = Icons.Outlined.WarningAmber
        )
    }
    if (viewModel.exportInProgress) {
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
                    stringResource(R.string.save_apk),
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

    viewModel.packageInstallerStatus?.let {
        if (!viewModel.shouldSuppressPackageInstallerDialog()) {
            InstallerStatusDialog(it, viewModel, viewModel::dismissPackageInstallerDialog)
        } else {
            viewModel.dismissPackageInstallerDialog()
        }
    }

    viewModel.signatureMismatchPackage?.let {
        AlertDialog(
            onDismissRequest = viewModel::dismissSignatureMismatchPrompt,
            title = { CenteredDialogTitle(stringResource(R.string.installation_signature_mismatch_dialog_title)) },
            text = {
                Text(
                    text = stringResource(R.string.installation_signature_mismatch_description),
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmSignatureMismatchInstall) {
                    Text(stringResource(R.string.installation_signature_mismatch_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissSignatureMismatchPrompt) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (viewModel.keystoreMissingDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissKeystoreMissingDialog,
            icon = { Icon(Icons.Outlined.WarningAmber, null) },
            title = { CenteredDialogTitle(stringResource(R.string.keystore_missing_dialog_title)) },
            text = {
                Text(
                    text = stringResource(R.string.keystore_missing_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::dismissKeystoreMissingDialog) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {}
        )
    }

    viewModel.fallbackInstallPrompt?.let { prompt ->
        AlertDialog(
            onDismissRequest = viewModel::dismissFallbackInstallPrompt,
            title = { CenteredDialogTitle(stringResource(R.string.installer_fallback_prompt_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.installer_fallback_prompt_failure_label),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = prompt.failureMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = stringResource(
                            R.string.installer_fallback_prompt_fallback_label,
                            prompt.fallbackLabel
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmFallbackInstallPrompt) {
                    Text(stringResource(R.string.installer_use_fallback))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissFallbackInstallPrompt) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (viewModel.isPreparingSplitSelection && !showDismissConfirmationDialog) {
        val downloadProgress = viewModel.prePatchDownloadProgress
        val downloadFraction = downloadProgress?.fraction
        TransparentLoadingDialog(
            message = if (downloadProgress != null) {
                if (downloadFraction != null) stringResource(
                    R.string.patcher_downloading_apk_progress, (downloadFraction * 100).toInt()
                ) else stringResource(R.string.patcher_downloading_apk)
            } else null,
            cancelButtonText = stringResource(R.string.patcher_stop_confirm_title),
            onCancel = ::onPageBack,
            progress = downloadFraction
        )
    }

    viewModel.splitSelectionPreparationError?.let { message ->
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.dismissSplitSelectionPreparationError()
                        onPageBack()
                    }
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            title = {
                CenteredDialogTitle(
                    stringResource(R.string.patcher_prepare_input_failed)
                )
            },
            text = { Text(message) }
        )
    }

    viewModel.splitSelectionDialog?.let { state ->
        SplitMergeSelectionDialog(
            selection = state.inspection,
            initialModules = state.initialModules,
            initialStripNativeLibs = state.initialStripNativeLibs,
            initialPresetKey = "all",
            initialSortMode = SplitMergeModuleSortMode.fromStorage(patcherSplitSortMode),
            confirmTextRes = R.string.continue_,
            confirmTextWithCountRes = R.string.continue_with_count,
            onDismissRequest = {
                viewModel.cancelSplitSelectionPreparation()
                onPageBack()
            },
            onFilterSelectionChanged = { _, _, _, _ -> },
            onSortModeChanged = { mode ->
                pickerScope.launch {
                    prefs.patcherSplitModuleSortMode.update(mode.storageValue)
                }
            },
            onConfirm = viewModel::confirmSplitSelection
        )
    }

    viewModel.engineConflict?.let { conflict ->
        val mixedTypes = conflict == PatcherViewModel.EngineConflict.BUNDLE_TYPES
        AlertDialog(
            onDismissRequest = ::onPageBack,
            title = {
                CenteredDialogTitle(stringResource(
                    if (mixedTypes) R.string.mixed_patch_bundles_title else R.string.mixed_revanced_patcher_versions_title
                ))
            },
            text = {
                Text(stringResource(
                    if (mixedTypes) R.string.mixed_patch_bundles_description else R.string.mixed_revanced_patcher_versions_description
                ))
            },
            confirmButton = {
                TextButton(onClick = {
                    onReviewSelection(
                        viewModel.currentSelectedApp, viewModel.currentSelectionSnapshot(),
                        viewModel.reviewOptionsSnapshot(), emptyList()
                    )
                }) { Text(stringResource(R.string.patcher_missing_patch_review)) }
            },
            dismissButton = {
                TextButton(onClick = ::onPageBack) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }

    viewModel.missingPatchWarning?.let { state ->
        AlertDialog(
            onDismissRequest = {},
            title = { CenteredDialogTitle(stringResource(R.string.patcher_missing_patch_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(
                            if (state.canProceed) R.string.patcher_preflight_missing_patch_message
                            else R.string.patcher_preflight_missing_patch_required,
                            buildString {
                                append("• ")
                                append(state.patchNames.joinToString(separator = "\n• "))
                            }
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::removeMissingPatchesAndStart) {
                    Text(stringResource(R.string.patcher_preflight_missing_patch_remove))
                }
            },
            dismissButton = {
                Column(horizontalAlignment = Alignment.End) {
                    if (state.canProceed) {
                        TextButton(onClick = viewModel::proceedAfterMissingPatchWarning) {
                            Text(stringResource(R.string.patcher_preflight_missing_patch_proceed))
                        }
                    }
                    TextButton(
                        onClick = {
                            val selection = viewModel.currentSelectionSnapshot()
                            val options = viewModel.reviewOptionsSnapshot()
                            val patches = state.patchNames
                            val app = viewModel.currentSelectedApp
                            onReviewSelection(
                                app,
                                selection,
                                options,
                                patches
                            )
                        }
                    ) {
                        Text(stringResource(R.string.patcher_missing_patch_review))
                    }
                }
            }
        )
    }

    viewModel.installFailureMessage?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::dismissInstallFailureMessage,
            title = {
                CenteredDialogTitle(
                    stringResource(R.string.install_app_fail_title)
                )
            },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = viewModel::dismissInstallFailureMessage) {
                    Text(stringResource(R.string.ok))
                }
            },
        )
    }

    viewModel.installStatus?.let { status ->
        when (status) {
            PatcherViewModel.InstallCompletionStatus.InProgress -> Unit

            is PatcherViewModel.InstallCompletionStatus.Success -> Unit

            is PatcherViewModel.InstallCompletionStatus.Failure -> {
                if (viewModel.shouldSuppressInstallFailureDialog()) {
                    viewModel.dismissInstallFailureMessage()
                    viewModel.clearInstallStatus()
                    return@let
                }
                if (!viewModel.shouldSuppressInstallFailureDialog() && viewModel.installFailureMessage == null) {
                    AlertDialog(
                        onDismissRequest = viewModel::dismissInstallFailureMessage,
                        title = {
                            CenteredDialogTitle(
                                stringResource(R.string.install_app_fail_title)
                            )
                        },
                        text = { Text(status.message) },
                        confirmButton = {
                            TextButton(onClick = viewModel::dismissInstallFailureMessage) {
                                Text(stringResource(R.string.ok))
                            }
                        },
                    )
                }
            }
        }
    }

    val activityLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
        onResult = viewModel::handleActivityResult
    )
    EventEffect(flow = viewModel.launchActivityFlow) { intent ->
        activityLauncher.launch(intent)
    }

    viewModel.activityPromptDialog?.let { dialog ->
        key(dialog.requestId) {
            AlertDialog(
                onDismissRequest = { viewModel.rejectInteraction(dialog.requestId) },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.allowInteraction(dialog.requestId) }
                    ) {
                        Text(stringResource(R.string.continue_))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.rejectInteraction(dialog.requestId) }
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                },
                title = { CenteredDialogTitle(dialog.title) },
                text = {
                    Text(stringResource(R.string.plugin_activity_dialog_body))
                }
            )
        }
    }

    if (showInstallerPicker) {
        InstallerPickerDialog(
            title = stringResource(R.string.installer_choose_for_this_install_title),
            options = installerManager.listEntries(
                target = InstallerManager.InstallTarget.PATCHER,
                includeNone = false
            ),
            onDismiss = { showInstallerPicker = false },
            onConfirm = viewModel::installWithToken,
            onOpenShizuku = installerManager::openShizukuApp
        )
    }

    AppScaffold(
        topBar = { scrollBehavior ->
            AppTopBar(
                title = stringResource(R.string.patcher),
                scrollBehavior = scrollBehavior,
                onBackClick = ::onPageBack,
                onBackLongClick = ::onPageBackToDashboard
            )
        },
        bottomBar = {
            // Every action here needs a result, so the bar waits for one.
            if (patcherSucceeded != null) BottomAppBar(
                actions = {
                    IconButton(
                        onClick = ::openExportPicker,
                        enabled = patcherSucceeded == true && !viewModel.signatureWorkflowRunning
                    ) {
                    Icon(Icons.Outlined.Save, stringResource(id = R.string.save_apk))
                }
                IconButton(
                    onClick = { showLogActionsDialog = true },
                    enabled = patcherSucceeded != null
                ) {
                    Icon(Icons.Outlined.PostAdd, stringResource(id = R.string.save_logs))
                }
                IconButton(
                    onClick = ::onPageBackToDashboard,
                    enabled = patcherSucceeded == false || canInstall
                ) {
                    Icon(Icons.Outlined.Check, stringResource(R.string.done))
                }
                },
                floatingActionButton = {
                    AnimatedVisibility(visible = patcherSucceeded == true) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    HapticExtendedFloatingActionButton(
                                        text = {
                                            Text(
                                                stringResource(
                                                    when {
                                                        viewModel.isInstalling -> R.string.installing_ellipsis
                                                        viewModel.installedPackageName != null -> R.string.open_app
                                                        else -> R.string.install_app
                                                    }
                                                )
                                            )
                                        },
                                        icon = {
                                            when {
                                                // still a button: tapping it cancels
                                                viewModel.isInstalling -> CircularProgressIndicator(
                                                    modifier = Modifier.size(24.dp),
                                                    color = LocalContentColor.current,
                                                    strokeWidth = 2.dp
                                                )
                                                viewModel.installedPackageName != null -> Icon(
                                                    Icons.AutoMirrored.Outlined.OpenInNew,
                                                    stringResource(R.string.open_app)
                                                )
                                                else -> Icon(
                                                    Icons.Outlined.FileDownload,
                                                    stringResource(R.string.install_app)
                                                )
                                            }
                                        },
                                        onClick = {
                                            when {
                                                viewModel.isInstalling -> viewModel.cancelInstall()
                                                viewModel.installedPackageName != null -> viewModel.open()
                                                else -> viewModel.install()
                                            }
                                        },
                                        shape = MaterialTheme.shapes.large.withClassicCorner(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            val expandedCategories = rememberSaveable(
                saver = snapshotStateSetSaver()
            ) {
                mutableStateSetOf<StepCategory>()
            }

            // Held outside the list, so scrolling a card away does not reload it.
            val apkSizes by produceState<ApkSizeComparison?>(null, patcherSucceeded) {
                value = if (patcherSucceeded == true) viewModel.apkSizeComparison() else null
            }
            val patchTimes by produceState<PatchTimeReport?>(null, patcherSucceeded) {
                value = if (patcherSucceeded == true) viewModel.patchTimeReport() else null
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(16.dp)
            ) {
                item(key = "patcher-progress") {
                    PatcherProgressHeader(
                        progress = patcherProgress.progress,
                        action = when (patcherSucceeded) {
                            true -> stringResource(R.string.step_completed)
                            false -> stringResource(R.string.step_failed)
                            // Hidden steps only group the visible ones, so their titles say nothing new.
                            null -> patcherProgress.subStepsById.values.flatten()
                                .firstOrNull { it.state == State.RUNNING }?.title
                                ?: patcherProgress.steps.run {
                                    firstOrNull { it.state == State.RUNNING && !it.hide }
                                        ?: firstOrNull { it.state == State.RUNNING }
                                }?.title
                        }
                    )
                }
                val failedPatch = if (patcherSucceeded == false) viewModel.failedPatchStep() else null
                if (failedPatch != null) {
                    item(key = "failed-patch") {
                        FailedPatchNotice(failedPatch.title, viewModel::retryWithoutFailedPatch)
                    }
                }
                if (patcherSucceeded == true) {
                    item(key = "microg") { MicroGNotice(viewModel.patchedApk) }
                    apkSizes?.let { item(key = "apk-map") { ApkSizeCard(it) } }
                    patchTimes?.let { item(key = "patch-time") { PatchTimeCard(it) } }
                }
                items(
                    items = steps.toList(),
                    key = { it.first }
                ) { (category, steps) ->
                    Steps(
                        category = category,
                        steps = steps,
                        subStepsById = patcherProgress.subStepsById,
                        isExpanded = expandedCategories.contains(category),
                        autoExpandRunning = autoExpandRunningSteps,
                        autoExpandRunningMainOnly = useExclusiveAutoExpand,
                        continueOnPatchError = continueOnPatchError,
                        onExpand = {
                            if (useExclusiveAutoExpand) {
                                expandedCategories.clear()
                            }
                            expandedCategories.add(category)
                        },
                        onClick = {
                            if (expandedCategories.contains(category)) {
                                expandedCategories.remove(category)
                            } else {
                                expandedCategories.add(category)
                            }
                        },
                        autoCollapseCompleted = autoCollapsePatcherSteps
                    )
                }
                item(key = "patcher-information") {
                    // Keep the notice in the anchored item when the result arrives asynchronously.
                    if (patcherSucceeded == true && patchWarnings.count > 0) {
                        PatchWarningNotice(viewModel.packageName, patchWarnings, viewModel::patchReportLog)
                        Spacer(Modifier.size(16.dp))
                    }
                    PatcherInformationCard(
                        information = PatcherInformation(
                            appVersion = viewModel.informationAppVersion,
                            appVersionCode = viewModel.informationAppVersionCode,
                            patchCount = viewModel.selectedPatchCount,
                            patchBundles = viewModel.selectedPatchBundleLabels,
                            fallbackApkSizeBytes = viewModel.fallbackInputSizeBytes,
                            fallbackSplitApk = viewModel.fallbackInputIsSplitApk,
                            fallbackPatcherEngine = viewModel.fallbackPatcherEngine,
                            session = viewModel.patcherSessionInfo
                        ),
                        expanded = patcherInformationExpanded,
                        onExpandedChange = { expanded ->
                            pickerScope.launch {
                                prefs.patcherInformationExpanded.update(expanded)
                            }
                        }
                    )
                }
                if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
                    item(key = "legacy-android-memory-warning") {
                    }
                }
            }
        }
    }
}

/** How far along the run is and what it is doing right now. */
@Composable
private fun PatcherProgressHeader(progress: Float, action: String?) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "${(progress * 100).toInt()}%",
            style = MaterialTheme.typography.displayMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = action.orEmpty().replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth(),
            showStopIndicator = false
        )
    }
}

@Composable
internal fun SavePatchedAppDialog(
    onDismiss: () -> Unit,
    onLeave: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Save, null) },
        title = { CenteredDialogTitle(stringResource(R.string.save_patched_app_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = stringResource(R.string.save_patched_app_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.save_patched_app_dialog_hint_save),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.save_patched_app_dialog_hint_leave),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilledTonalButton(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save_patched_app_dialog_save))
                }
                FilledTonalButton(
                    onClick = onLeave,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save_patched_app_dialog_leave))
                }
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.save_patched_app_dialog_cancel))
                }
            }
        },
        dismissButton = {}
    )
}

internal data class ExportApkDialogState(
    val directory: Path,
    val fileName: String
)

internal data class PendingExportConfirmation(
    val directory: Path,
    val fileName: String
)

internal data class LogExportDialogState(
    val directory: Path,
    val fileName: String
)

internal data class PendingLogExportConfirmation(
    val directory: Path,
    val fileName: String
)

@Composable
internal fun PatchLogActionsDialog(
    onDismiss: () -> Unit,
    onCopy: () -> Unit,
    onExport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.PostAdd, null) },
        title = { CenteredDialogTitle(stringResource(R.string.patcher_log_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.patcher_log_dialog_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onCopy)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.patcher_log_dialog_copy),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.patcher_log_dialog_copy_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onExport)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.patcher_log_dialog_export),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = stringResource(R.string.patcher_log_dialog_export_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        dismissButton = {}
    )
}

@Composable
internal fun ExportApkFileNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var fileName by rememberSaveable(initialName) { mutableStateOf(initialName) }
    val trimmedName = fileName.trim()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.save_apk),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        icon = {
            Icon(
                Icons.Outlined.Save,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmedName) },
                enabled = trimmedName.isNotEmpty()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.file_name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    placeholder = { Text(stringResource(R.string.dialog_input_placeholder)) },
                    singleLine = true
                )
            }
        }
    )
}

@Composable
internal fun ExportLogFileNameDialog(
    initialName: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var fileName by rememberSaveable(initialName) { mutableStateOf(initialName) }
    val trimmedName = fileName.trim()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.save_logs),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        icon = {
            Icon(
                Icons.Outlined.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(trimmedName) },
                enabled = trimmedName.isNotEmpty()
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.file_name),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    placeholder = { Text(stringResource(R.string.dialog_input_placeholder)) },
                    singleLine = true
                )
            }
        }
    )
}
