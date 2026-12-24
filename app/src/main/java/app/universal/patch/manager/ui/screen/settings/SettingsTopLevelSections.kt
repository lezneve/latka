package app.universal.patch.manager.ui.screen.settings

import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Compress
import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.text.format.Formatter
import android.provider.Settings as AndroidSettings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeviceHub
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.universal.patch.manager.BuildConfig
import app.universal.patch.manager.R
import app.universal.patch.manager.domain.storage.CacheCleanupGuard
import app.universal.patch.manager.domain.storage.clearManagerCache
import app.universal.patch.manager.domain.installer.InstallerManager
import app.universal.patch.manager.domain.installer.RootInstaller
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import app.universal.patch.manager.ui.component.patcher.ShizukuConfigurationDialog
import app.universal.patch.manager.ui.model.navigation.Settings
import app.universal.patch.manager.ui.theme.Theme
import app.universal.patch.manager.util.PM
import app.universal.patch.manager.util.appLanguageOptions
import app.universal.patch.manager.util.resolveAppLanguageCode
import app.universal.patch.manager.util.applyAppLanguage
import app.universal.patch.manager.util.permission.hasNotificationPermission
import app.universal.patch.manager.util.toast
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject

@SuppressLint("BatteryLife")
@Composable
internal fun SettingsTopLevelContent(
    navigate: (Settings.Destination) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs: PreferencesManager = koinInject()
    val pm: PM = koinInject()
    val installerManager: InstallerManager = koinInject()
    val rootInstaller: RootInstaller = koinInject()
    val lifecycleOwner = LocalLifecycleOwner.current

    val disablePatchCompatCheck by prefs.disablePatchVersionCompatCheck.getAsState()
    val slimApk by prefs.slimPatchedApk.getAsState()
    val allowSelectionChanges by prefs.disableSelectionWarning.getAsState()
    val autoInstallAfterPatching by prefs.autoInstallWithShizuku.getAsState()
    val shizukuInstallAsPlayStore by prefs.shizukuInstallAsPlayStore.getAsState()
    val autoUninstallWithShizuku by prefs.autoUninstallWithShizuku.getAsState()
    val storedLanguage by prefs.appLanguage.getAsState()
    val appLanguage = resolveAppLanguageCode(storedLanguage)
    val theme by prefs.theme.getAsState()
    val pureBlackTheme by prefs.pureBlackTheme.getAsState()
    val dynamicColor by prefs.dynamicColor.getAsState()
    val showLsposedTab by prefs.showLsposedTab.getAsState()

    var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
    var showThemeDialog by rememberSaveable { mutableStateOf(false) }
    var showShizukuDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

    var deviceRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                deviceRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        deviceRefreshTick++
    }

    val canInstallPackages = remember(deviceRefreshTick) { pm.canInstallPackages() }
    val notificationsAllowed = remember(deviceRefreshTick) { context.hasNotificationPermission() }
    val backgroundWorkAllowed = remember(deviceRefreshTick) {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName) == true
    }
    val shizukuStatus = remember(deviceRefreshTick) {
        installerManager.shizukuStatus(InstallerManager.InstallTarget.PATCHER)
    }
    var hasRootAccess by remember { mutableStateOf(rootInstaller.currentRootGrant()) }
    val checkRoot: ((Boolean) -> Unit) -> Unit = { done ->
        scope.launch {
            val granted = withContext(Dispatchers.IO) {
                runCatching { rootInstaller.hasRootAccess(forceRefresh = true) }.getOrDefault(false)
            }
            hasRootAccess = granted
            done(granted)
        }
    }

    val currentLanguageLabel = remember(appLanguage) {
        appLanguageOptions.firstOrNull { it.code.equals(appLanguage, ignoreCase = true) }?.labelRes
            ?: R.string.language_option_system
    }
    val currentThemeChoice = remember(theme, pureBlackTheme) {
        resolveTopLevelThemeChoice(theme, pureBlackTheme)
    }
    val currentThemeLabel = when (currentThemeChoice) {
        TopLevelThemeChoice.SYSTEM -> R.string.system
        TopLevelThemeChoice.LIGHT -> R.string.light
        TopLevelThemeChoice.DARK -> R.string.dark
        TopLevelThemeChoice.AMOLED -> R.string.theme_preset_amoled
    }
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val versionLabel = remember {
        "v${BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")} (${BuildConfig.VERSION_CODE})"
    }

    if (showLanguageDialog) {
        SettingsLanguageDialog(
            selectedCode = appLanguage,
            onSelect = { code ->
                showLanguageDialog = false
                scope.launch {
                    prefs.appLanguage.update(code)
                    applyAppLanguage(code)
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showThemeDialog) {
        SettingsThemeDialog(
            selected = currentThemeChoice,
            onSelect = { choice ->
                showThemeDialog = false
                scope.launch {
                    prefs.edit {
                        when (choice) {
                            TopLevelThemeChoice.SYSTEM -> {
                                prefs.theme.value = Theme.SYSTEM
                                prefs.pureBlackTheme.value = false
                            }
                            TopLevelThemeChoice.LIGHT -> {
                                prefs.theme.value = Theme.LIGHT
                                prefs.pureBlackTheme.value = false
                            }
                            TopLevelThemeChoice.DARK -> {
                                prefs.theme.value = Theme.DARK
                                prefs.pureBlackTheme.value = false
                            }
                            TopLevelThemeChoice.AMOLED -> {
                                prefs.theme.value = Theme.DARK
                                prefs.pureBlackTheme.value = true
                            }
                        }
                    }
                }
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showShizukuDialog) {
        ShizukuConfigurationDialog(
            installAsPlayStore = shizukuInstallAsPlayStore,
            autoInstall = autoInstallAfterPatching,
            autoUninstallOnConflict = autoUninstallWithShizuku,
            onInstallAsPlayStoreChange = { enabled ->
                scope.launch { prefs.shizukuInstallAsPlayStore.update(enabled) }
            },
            onAutoInstallChange = { enabled ->
                scope.launch { prefs.autoInstallWithShizuku.update(enabled) }
            },
            onAutoUninstallOnConflictChange = { enabled ->
                scope.launch { prefs.autoUninstallWithShizuku.update(enabled) }
            },
            onDismiss = {
                showShizukuDialog = false
                deviceRefreshTick++
            }
        )
    }

    if (showLicensesDialog) {
        LicensesDialog(onDismiss = { showLicensesDialog = false })
    }

    LazyColumnWithScrollbar(
        modifier = modifier.fillMaxSize(),
        thumbLength = DASHBOARD_SCROLLBAR_THUMB_LENGTH,
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item(key = "section-patches") {
            SettingsCard(stringResource(R.string.settings_section_patches)) {
                SettingsSwitchRow(
                    title = stringResource(R.string.slim_apk),
                    subtitle = stringResource(R.string.slim_apk_description),
                    icon = Icons.Outlined.Compress,
                    checked = slimApk,
                    onCheckedChange = { enabled ->
                        scope.launch { prefs.slimPatchedApk.update(enabled) }
                    }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.patch_selection_safeguard),
                    subtitle = stringResource(R.string.patch_selection_safeguard_description),
                    icon = Icons.Outlined.Checklist,
                    checked = allowSelectionChanges,
                    onCheckedChange = { enabled ->
                        scope.launch { prefs.disableSelectionWarning.update(enabled) }
                    }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.patch_compat_check),
                    subtitle = stringResource(R.string.patch_compat_check_description),
                    icon = Icons.Outlined.WarningAmber,
                    checked = disablePatchCompatCheck,
                    onCheckedChange = { enabled ->
                        scope.launch { prefs.disablePatchVersionCompatCheck.update(enabled) }
                    }
                )
                SettingsNavRow(
                    title = stringResource(R.string.settings_install_automation_title),
                    subtitle = stringResource(R.string.settings_install_automation_subtitle),
                    icon = Icons.Outlined.InstallMobile,
                    onClick = { navigate(Settings.AdvancedSystem) }
                )
            }
        }

        item(key = "section-files") {
            SettingsCard(stringResource(R.string.settings_section_files)) {
                SettingsNavRow(
                    title = stringResource(R.string.settings_signing_keys_title),
                    subtitle = stringResource(R.string.settings_signing_keys_subtitle),
                    icon = Icons.Outlined.Key,
                    onClick = { navigate(Settings.ImportExport) }
                )
                SettingsNavRow(
                    title = stringResource(R.string.settings_saved_apks_title),
                    subtitle = stringResource(R.string.settings_saved_apks_subtitle),
                    icon = Icons.Outlined.Folder,
                    onClick = { navigate(Settings.Downloads) }
                )
                SettingsNavRow(
                    title = stringResource(R.string.patcher_runtime_plugins),
                    subtitle = stringResource(R.string.patcher_runtime_plugins_description),
                    icon = Icons.Outlined.Extension,
                    onClick = { navigate(Settings.PatcherRuntimes) }
                )
                SettingsNavRow(
                    title = stringResource(R.string.storage_clear_app_cache),
                    subtitle = stringResource(R.string.storage_clear_app_cache_description),
                    icon = Icons.Outlined.CleaningServices,
                    showChevron = false,
                    onClick = {
                        if (CacheCleanupGuard.isCacheInUse) {
                            context.toast(context.getString(R.string.storage_cache_in_use))
                        } else {
                            scope.launch {
                                val cleared = clearManagerCache(context)
                                context.toast(
                                    context.getString(
                                        R.string.storage_cache_cleared,
                                        Formatter.formatShortFileSize(context, cleared)
                                    )
                                )
                            }
                        }
                    }
                )
            }
        }

        item(key = "section-appearance") {
            SettingsCard(stringResource(R.string.appearance)) {
                SettingsNavRow(
                    title = stringResource(R.string.app_language),
                    subtitle = stringResource(currentLanguageLabel),
                    icon = Icons.Outlined.Language,
                    onClick = { showLanguageDialog = true }
                )
                SettingsNavRow(
                    title = stringResource(R.string.theme_section),
                    subtitle = stringResource(currentThemeLabel),
                    icon = Icons.Outlined.Contrast,
                    onClick = { showThemeDialog = true }
                )
                if (supportsDynamicColor) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.dynamic_color),
                        subtitle = stringResource(R.string.dynamic_color_description),
                        icon = Icons.Outlined.Palette,
                        checked = dynamicColor,
                        onCheckedChange = { enabled -> scope.launch { prefs.dynamicColor.update(enabled) } }
                    )
                }
            }
        }

        item(key = "section-this-device") {
            SettingsCard(stringResource(R.string.settings_section_this_device)) {
                SettingsStatusRow(
                    title = stringResource(R.string.settings_device_install_title),
                    subtitle = stringResource(R.string.settings_device_install_subtitle),
                    icon = Icons.Outlined.InstallMobile,
                    statusText = stringResource(
                        if (canInstallPackages) R.string.settings_status_allowed else R.string.settings_status_not_allowed
                    ),
                    statusActive = canInstallPackages,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(
                                    AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                    Uri.parse("package:${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
                SettingsStatusRow(
                    title = stringResource(R.string.settings_device_notifications_title),
                    subtitle = stringResource(R.string.settings_device_notifications_subtitle),
                    icon = Icons.Outlined.Notifications,
                    statusText = stringResource(
                        if (notificationsAllowed) R.string.settings_status_allowed else R.string.settings_status_not_allowed
                    ),
                    statusActive = notificationsAllowed,
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsAllowed) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            runCatching {
                                context.startActivity(
                                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    }
                )
                SettingsStatusRow(
                    title = stringResource(R.string.settings_device_background_title),
                    subtitle = stringResource(R.string.settings_device_background_subtitle),
                    icon = Icons.Outlined.BatterySaver,
                    statusText = stringResource(
                        if (backgroundWorkAllowed) R.string.settings_status_allowed else R.string.settings_status_restricted
                    ),
                    statusActive = backgroundWorkAllowed,
                    onClick = {
                        val direct = Intent(
                            AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        val fallback = Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(direct) }
                            .onFailure { runCatching { context.startActivity(fallback) } }
                    }
                )
                val shizukuReady = shizukuStatus.running && shizukuStatus.permissionGranted
                val shizukuLabelRes = when {
                    shizukuReady -> R.string.settings_status_allowed
                    !shizukuStatus.installed -> R.string.settings_status_not_installed
                    !shizukuStatus.running -> R.string.settings_status_not_running
                    else -> R.string.settings_status_not_allowed
                }
                SettingsStatusRow(
                    title = stringResource(R.string.installer_shizuku_name),
                    subtitle = stringResource(R.string.installer_shizuku_description),
                    icon = Icons.Outlined.Terminal,
                    statusText = stringResource(shizukuLabelRes),
                    statusActive = shizukuReady,
                    onClick = { showShizukuDialog = true }
                )
                FlatDivider()
                // Root is asked for only when the owner taps: opening this screen must not prompt.
                SettingsStatusRow(
                    title = stringResource(R.string.settings_device_root_mount_title),
                    subtitle = stringResource(R.string.settings_device_root_mount_subtitle),
                    icon = Icons.Outlined.Security,
                    statusText = stringResource(
                        when (hasRootAccess) {
                            true -> R.string.settings_status_available
                            false -> R.string.settings_status_not_available
                            null -> R.string.settings_status_check
                        }
                    ),
                    statusActive = hasRootAccess == true,
                    onClick = { checkRoot { } }
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.lsposed_modules),
                    subtitle = stringResource(R.string.show_lsposed_tab_description),
                    icon = Icons.Outlined.DeviceHub,
                    checked = showLsposedTab,
                    onCheckedChange = { enabled ->
                        if (!enabled) {
                            scope.launch { prefs.showLsposedTab.update(false) }
                        } else {
                            checkRoot { granted ->
                                if (granted) scope.launch { prefs.showLsposedTab.update(true) }
                                else context.toast(context.getString(R.string.lsposed_requires_root))
                            }
                        }
                    }
                )
                if (showLsposedTab) {
                    SettingsNavRow(
                        title = stringResource(R.string.lsposed_modules),
                        subtitle = null,
                        icon = Icons.Outlined.DeviceHub,
                        onClick = { navigate(Settings.Lsposed) }
                    )
                }
            }
        }

        item(key = "section-about") {
            val clipboard = remember(context) { context.getSystemService<ClipboardManager>() }
            val copiedMessage = stringResource(R.string.manager_version_copied)
            SettingsCard(stringResource(R.string.about)) {
                SettingsNavRow(
                    title = stringResource(R.string.app_name),
                    subtitle = versionLabel,
                    icon = Icons.Outlined.Info,
                    onClick = { navigate(Settings.About) },
                    onLongClick = {
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Version", versionLabel))
                        context.toast(copiedMessage)
                    }
                )
                SettingsNavRow(
                    title = stringResource(R.string.open_source_licenses),
                    subtitle = stringResource(R.string.open_source_licenses_description),
                    icon = Icons.Outlined.Gavel,
                    onClick = { showLicensesDialog = true }
                )
            }
        }
    }
}
