package app.universal.patch.manager.ui.screen.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.manager.SearchForUpdatesBackgroundInterval
import app.universal.patch.manager.patcher.logger.displayName
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.CenteredDialogTitle
import app.universal.patch.manager.ui.component.ColumnWithScrollbar
import app.universal.patch.manager.ui.component.design.ListItem
import app.universal.patch.manager.ui.component.design.ListItemRadioButton
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.component.patcher.InstallerPickerDialog
import app.universal.patch.manager.ui.component.rememberAppBarScrollBehavior
import app.universal.patch.manager.ui.viewmodel.AdvancedSettingsViewModel
import app.universal.patch.manager.util.permission.hasNotificationPermission
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.util.transparentListItemColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import rikka.shizuku.Shizuku

@Composable
fun AdvancedSettingsScreen(
    onBackClick: () -> Unit,
    viewModel: AdvancedSettingsViewModel = koinViewModel()
) {
    val context = LocalContext.current
    val installerManager: InstallerManager = koinInject()
    var installerDialogTarget by rememberSaveable { mutableStateOf<InstallerDialogTarget?>(null) }
    var showAutoPatchIntervalDialog by rememberSaveable { mutableStateOf(false) }
    var pendingAutoPatchShizukuPermission by rememberSaveable { mutableStateOf(false) }
    val shizukuPermissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (
                requestCode != AUTO_PATCH_SHIZUKU_PERMISSION_REQUEST_CODE ||
                !pendingAutoPatchShizukuPermission
            ) {
                return@OnRequestPermissionResultListener
            }
            pendingAutoPatchShizukuPermission = false
            if (grantResult == PackageManager.PERMISSION_GRANTED) {
                viewModel.setAutoPatchInstallWithShizuku(true)
            } else {
                context.toast(
                    context.getString(R.string.auto_patch_shizuku_permission_denied)
                )
            }
        }
    }
    DisposableEffect(shizukuPermissionListener) {
        Shizuku.addRequestPermissionResultListener(shizukuPermissionListener)
        onDispose {
            Shizuku.removeRequestPermissionResultListener(shizukuPermissionListener)
        }
    }
    val autoPatchNotificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setAutoPatchEnabled(true)
        }
    }
    val setAutoPatchEnabled: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            pendingAutoPatchShizukuPermission = false
            viewModel.setAutoPatchEnabled(false)
        } else if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !context.hasNotificationPermission()
        ) {
            autoPatchNotificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            viewModel.setAutoPatchEnabled(true)
        }
    }
    val setAutoPatchInstallWithShizuku: (Boolean) -> Unit = { enabled ->
        if (!enabled) {
            pendingAutoPatchShizukuPermission = false
            viewModel.setAutoPatchInstallWithShizuku(false)
        } else {
            val status = installerManager.shizukuStatus(
                InstallerManager.InstallTarget.PATCHER
            )
            when {
                status.permissionGranted ->
                    viewModel.setAutoPatchInstallWithShizuku(true)
                status.installed && status.supported && status.running -> {
                    pendingAutoPatchShizukuPermission = true
                    runCatching {
                        Shizuku.requestPermission(
                            AUTO_PATCH_SHIZUKU_PERMISSION_REQUEST_CODE
                        )
                    }.onFailure {
                        pendingAutoPatchShizukuPermission = false
                        context.toast(
                            context.getString(
                                R.string.auto_patch_shizuku_permission_request_failed
                            )
                        )
                    }
                }
                else -> {
                    status.availability.reason?.let { reason ->
                        context.toast(context.getString(reason))
                    }
                    installerManager.openShizukuApp()
                }
            }
        }
    }

    val installTarget = InstallerManager.InstallTarget.PATCHER
    val primaryPreference by viewModel.prefs.installerPrimary.getAsState()
    val fallbackPreference by viewModel.prefs.installerFallback.getAsState()
    val autoPatchEnabled by viewModel.prefs.autoPatchEnabled.getAsState()
    val autoPatchInstallWithShizuku by viewModel.prefs.autoPatchInstallWithShizuku.getAsState()
    val autoPatchUninstallOnConflict by
        viewModel.prefs.autoPatchUninstallOnConflictWithShizuku.getAsState()
    val autoPatchRequiresCharging by viewModel.prefs.autoPatchRequiresCharging.getAsState()
    val autoPatchInterval by viewModel.prefs.autoPatchInterval.getAsState()
    val allowExternalBatchActions by viewModel.prefs.allowExternalBatchActions.getAsState()
    val removeGmsCore by viewModel.prefs.removeGmsCoreForPrimaryMount.getAsState()
    val primaryToken = remember(primaryPreference) { installerManager.parseToken(primaryPreference) }
    val fallbackToken = remember(fallbackPreference) { installerManager.parseToken(fallbackPreference) }

    fun ensureSelection(
        entries: List<InstallerManager.Entry>,
        token: InstallerManager.Token,
        includeNone: Boolean,
        blockedToken: InstallerManager.Token? = null
    ): List<InstallerManager.Entry> {
        val normalized = buildList {
            val seen = mutableSetOf<Any>()
            entries.forEach { entry ->
                val key = when (val entryToken = entry.token) {
                    is InstallerManager.Token.Component -> entryToken.componentName
                    else -> entryToken
                }
                if (seen.add(key)) add(entry)
            }
        }
        val ensured = if (
            token == InstallerManager.Token.Internal ||
            token == InstallerManager.Token.PlayStore ||
            token == InstallerManager.Token.RootPlayStore ||
            token == InstallerManager.Token.AutoSaved ||
            (token == InstallerManager.Token.None && includeNone) ||
            normalized.any { tokensEqual(it.token, token) }
        ) {
            normalized
        } else {
            val described = installerManager.describeEntry(token, installTarget) ?: return normalized
            normalized + described
        }

        if (blockedToken == null) return ensured

        return ensured.map { entry ->
            if (!tokensEqual(entry.token, token) && tokensEqual(entry.token, blockedToken)) {
                entry.copy(availability = entry.availability.copy(available = false))
            } else entry
        }
    }

    var primaryEntries by remember(primaryToken, fallbackToken) {
        mutableStateOf(
            ensureSelection(
                installerManager.listEntries(installTarget, includeNone = false),
                primaryToken,
                includeNone = false,
                blockedToken = fallbackToken.takeUnless { tokensEqual(it, InstallerManager.Token.None) }
            )
        )
    }
    var fallbackEntries by remember(primaryToken, fallbackToken) {
        mutableStateOf(
            ensureSelection(
                installerManager.listEntries(installTarget, includeNone = true),
                fallbackToken,
                includeNone = true,
                blockedToken = primaryToken
            )
        )
    }

    LaunchedEffect(installTarget, primaryToken, fallbackToken) {
        while (isActive) {
            val updatedPrimary = ensureSelection(
                installerManager.listEntries(installTarget, includeNone = false),
                primaryToken,
                includeNone = false,
                blockedToken = fallbackToken.takeUnless { tokensEqual(it, InstallerManager.Token.None) }
            )
            val updatedFallback = ensureSelection(
                installerManager.listEntries(installTarget, includeNone = true),
                fallbackToken,
                includeNone = true,
                blockedToken = primaryToken
            )

            primaryEntries = updatedPrimary
            fallbackEntries = updatedFallback
            delay(1_500)
        }
    }

    val primaryEntry = primaryEntries.find { it.token == primaryToken }
        ?: installerManager.describeEntry(primaryToken, installTarget)
        ?: primaryEntries.first()
    val fallbackEntry = fallbackEntries.find { it.token == fallbackToken }
        ?: installerManager.describeEntry(fallbackToken, installTarget)
        ?: fallbackEntries.first()

    @Composable
    fun summary(entry: InstallerManager.Entry): String = listOfNotNull(
        entry.label,
        entry.availability.reason?.let { stringResource(it) }
    ).joinToString(" · ")

    val scrollBehavior = rememberAppBarScrollBehavior()
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_install_automation_title),
                scrollBehavior = scrollBehavior,
                onBackClick = onBackClick
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        ColumnWithScrollbar(
            thumbLength = app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            SettingsCard(stringResource(R.string.installer_section)) {
                SettingsNavRow(
                    title = stringResource(R.string.installer_primary_title),
                    subtitle = summary(primaryEntry),
                    icon = Icons.Outlined.InstallMobile,
                    onClick = { installerDialogTarget = InstallerDialogTarget.Primary }
                )
                SettingsNavRow(
                    title = stringResource(R.string.installer_fallback_title),
                    subtitle = summary(fallbackEntry),
                    icon = Icons.Outlined.SettingsBackupRestore,
                    onClick = { installerDialogTarget = InstallerDialogTarget.Fallback }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.remove_gmscore_for_primary_mount),
                    subtitle = stringResource(R.string.remove_gmscore_for_primary_mount_description),
                    icon = Icons.Outlined.LinkOff,
                    checked = removeGmsCore,
                    onCheckedChange = viewModel::setRemoveGmsCoreForPrimaryMount
                )
            }

            // Code adapted from Morphe, see third-party/NOTICE for more information
            // https://github.com/MorpheApp/morphe-manager/pull/795
            SettingsCard(stringResource(R.string.auto_patch_section)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.auto_patch_enabled),
                    subtitle = stringResource(R.string.auto_patch_enabled_description),
                    icon = Icons.Outlined.Autorenew,
                    checked = autoPatchEnabled,
                    onCheckedChange = setAutoPatchEnabled
                )
                if (autoPatchEnabled) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.auto_patch_install_with_shizuku),
                        subtitle = stringResource(R.string.auto_patch_install_with_shizuku_description),
                        icon = Icons.Outlined.Terminal,
                        checked = autoPatchInstallWithShizuku,
                        enabled = !pendingAutoPatchShizukuPermission,
                        onCheckedChange = setAutoPatchInstallWithShizuku
                    )
                    if (autoPatchInstallWithShizuku) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.auto_patch_shizuku_uninstall_on_conflict),
                            subtitle = stringResource(
                                R.string.auto_patch_shizuku_uninstall_on_conflict_description
                            ),
                            icon = Icons.Outlined.DeleteSweep,
                            checked = autoPatchUninstallOnConflict,
                            onCheckedChange = viewModel::setAutoPatchUninstallOnConflictWithShizuku
                        )
                    }
                    SettingsSwitchRow(
                        title = stringResource(R.string.auto_patch_requires_charging),
                        subtitle = stringResource(R.string.auto_patch_requires_charging_description),
                        icon = Icons.Outlined.BatteryChargingFull,
                        checked = autoPatchRequiresCharging,
                        onCheckedChange = viewModel::setAutoPatchRequiresCharging
                    )
                    SettingsNavRow(
                        title = stringResource(R.string.auto_patch_interval),
                        subtitle = stringResource(autoPatchInterval.displayName),
                        icon = Icons.Outlined.Schedule,
                        onClick = { showAutoPatchIntervalDialog = true }
                    )
                }
                SettingsSwitchRow(
                    title = stringResource(R.string.batch_patch_external_actions),
                    subtitle = stringResource(R.string.batch_patch_external_actions_description),
                    icon = Icons.Outlined.Extension,
                    checked = allowExternalBatchActions,
                    onCheckedChange = viewModel::setAllowExternalBatchActions
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    installerDialogTarget?.let { target ->
        val isPrimary = target == InstallerDialogTarget.Primary
        InstallerPickerDialog(
            title = stringResource(
                if (isPrimary) R.string.installer_primary_title else R.string.installer_fallback_title
            ),
            options = if (isPrimary) primaryEntries else fallbackEntries,
            initialSelection = if (isPrimary) primaryToken else fallbackToken,
            confirmLabel = R.string.save,
            onDismiss = { installerDialogTarget = null },
            onConfirm = { selection ->
                if (isPrimary) {
                    viewModel.setPrimaryInstaller(selection)
                } else {
                    viewModel.setFallbackInstaller(selection)
                }
                installerDialogTarget = null
            },
            onOpenShizuku = installerManager::openShizukuApp
        )
    }
    if (showAutoPatchIntervalDialog) {
            AlertDialog(
                onDismissRequest = { showAutoPatchIntervalDialog = false },
                title = {
                    CenteredDialogTitle(stringResource(R.string.auto_patch_interval))
                },
                confirmButton = {
                    TextButton(onClick = { showAutoPatchIntervalDialog = false }) {
                        Text(stringResource(R.string.close))
                    }
                },
                text = {
                    Column {
                        SearchForUpdatesBackgroundInterval.entries
                            .filterNot { it == SearchForUpdatesBackgroundInterval.NEVER }
                            .forEach { interval ->
                                ListItem(
                                    selected = interval == autoPatchInterval,
                                    colors = transparentListItemColors,
                                    leadingContent = {
                                        ListItemRadioButton(selected = interval == autoPatchInterval)
                                    },
                                    headlineContent = {
                                        Text(stringResource(interval.displayName))
                                    },
                                    onClick = {
                                        viewModel.setAutoPatchInterval(interval)
                                        showAutoPatchIntervalDialog = false
                                    }
                                )
                            }
                    }
                }
            )
        }
}

private enum class InstallerDialogTarget {
    Primary,
    Fallback
}

private fun tokensEqual(a: InstallerManager.Token?, b: InstallerManager.Token?): Boolean = when {
    a === b -> true
    a == null || b == null -> false
    a is InstallerManager.Token.Component && b is InstallerManager.Token.Component ->
        a.componentName == b.componentName
    a.baseInstallerVariant() == b.baseInstallerVariant() -> true
    else -> false
}

// Code adapted from Morphe, see third-party/NOTICE for more information
// https://github.com/MorpheApp/morphe-manager/commit/7e24461c1454b712da4df21440db6f417c94ce58
private fun InstallerManager.Token.baseInstallerVariant(): InstallerManager.Token = when (this) {
    InstallerManager.Token.PlayStore -> InstallerManager.Token.Internal
    InstallerManager.Token.RootPlayStore -> InstallerManager.Token.AutoSaved
    InstallerManager.Token.ShizukuGooglePlay -> InstallerManager.Token.Shizuku
    else -> this
}

private const val AUTO_PATCH_SHIZUKU_PERMISSION_REQUEST_CODE = 795
