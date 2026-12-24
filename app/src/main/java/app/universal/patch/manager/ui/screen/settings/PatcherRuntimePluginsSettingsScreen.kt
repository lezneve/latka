package app.universal.patch.manager.ui.screen.settings

import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Extension
import app.universal.patch.manager.ui.component.SecondaryActionButton
import androidx.compose.ui.window.DialogProperties
import app.universal.patch.manager.ui.component.design.horizontalScrollFade
import app.universal.patch.manager.ui.component.rememberAppBarScrollBehavior
import app.universal.patch.manager.ui.theme.withClassicCorner
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.FilledTonalButton
import app.universal.patch.manager.ui.component.design.OutlinedButton
import app.universal.patch.manager.ui.component.design.TextButton
import android.content.ClipData
import android.content.ClipboardManager
import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import app.universal.patch.manager.ui.component.FlatStatusBadge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.ui.component.settings.SettingsSearchHighlight
import kotlinx.coroutines.flow.first
import app.universal.patch.manager.R
import app.universal.patch.manager.network.runtime.PatcherRuntimeKind
import app.universal.patch.manager.network.runtime.PatcherRuntimePluginSourceState
import app.universal.patch.manager.network.runtime.PatcherRuntimePluginState
import app.universal.patch.manager.network.runtime.isInternalSupport
import app.universal.patch.manager.network.runtime.toRuntimeMainName
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.ConfirmDialog
import app.universal.patch.manager.ui.component.ExceptionViewerDialog
import app.universal.patch.manager.ui.component.GroupHeader
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import app.universal.patch.manager.ui.component.SettingsSectionIcons
import app.universal.patch.manager.ui.component.TransparentLoadingDialog
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsCard
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsDivider
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsItem
import app.universal.patch.manager.ui.component.settings.ExpressiveSettingsSwitch
import app.universal.patch.manager.ui.viewmodel.PatcherRuntimePluginsViewModel
import app.universal.patch.manager.util.longPressOnly
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.util.withHapticFeedback
import org.koin.androidx.compose.koinViewModel
import java.security.MessageDigest
import app.universal.patch.manager.ui.component.CenteredDialogTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatcherRuntimePluginsSettingsScreen(
    onBackClick: () -> Unit,
    viewModel: PatcherRuntimePluginsViewModel = koinViewModel()
) {
    val topAppBarScrollBehavior = rememberAppBarScrollBehavior()
    val pluginStates by viewModel.runtimePluginStates.collectAsStateWithLifecycle(emptyMap())
    val availableVersions by viewModel.availableRuntimeVersions.collectAsStateWithLifecycle(emptyMap())
    val sourceStates by viewModel.runtimePluginSourceStates.collectAsStateWithLifecycle(emptyMap())
    val supportInstalled by viewModel.supportInstalled.collectAsStateWithLifecycle(false)
    val loadedRuntimes by viewModel.loadedRuntimes.collectAsStateWithLifecycle(emptyMap())
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val remoteSourceBusyState = viewModel.remoteSourceBusyState
    var showImportUrlDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.acknowledgeNewPlugins()
        viewModel.refreshPlugins(showIndicator = false)
    }

    if (showImportUrlDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showImportUrlDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface {
                RuntimeCatalogScreen(
                    onboarding = false,
                    onBackClick = { showImportUrlDialog = false },
                    viewModel = viewModel
                )
            }
        }
    }
    if (remoteSourceBusyState != null) {
        TransparentLoadingDialog()
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.patcher_runtime_plugins),
                onBackClick = onBackClick,
                scrollBehavior = topAppBarScrollBehavior
            )
        },
        modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection)
    ) { padding ->
        PullToRefreshBox(
            onRefresh = { viewModel.refreshPlugins() },
            isRefreshing = viewModel.isRefreshingPlugins,
            modifier = Modifier.padding(padding)
        ) {
            LazyColumnWithScrollbar(
                thumbLength = app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH,
                state = listState,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Box(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        SecondaryActionButton(
                            text = stringResource(R.string.runtime_catalog_title),
                            icon = Icons.Outlined.Add,
                            enabled = remoteSourceBusyState == null,
                            onClick = { showImportUrlDialog = true }
                        )
                    }
                }
                sourceStates.forEach { (sourceId, source) ->
                    item(key = "source:$sourceId") {
                        ManagedRuntimeCard(
                            source = source,
                            updateVersion = availableVersions[sourceId],
                            viewModel = viewModel,
                            remoteSourceBusyState = remoteSourceBusyState,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                pluginStates.forEach { (packageName, state) ->
                    item(key = packageName) {
                        InstalledRuntimeCard(
                            packageName = packageName,
                            state = state,
                            viewModel = viewModel,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                }
                if (sourceStates.isEmpty() && pluginStates.isEmpty()) {
                    item {
                        EmptyRuntimeText(
                            stringResource(
                                if (supportInstalled) R.string.patcher_runtime_support_only
                                else R.string.patcher_runtime_no_installed_plugins
                            )
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ManagedRuntimeCard(
    source: PatcherRuntimePluginSourceState,
    updateVersion: String?,
    viewModel: PatcherRuntimePluginsViewModel,
    remoteSourceBusyState: PatcherRuntimePluginsViewModel.RemoteSourceBusyState?,
    modifier: Modifier = Modifier
) {
    var showTrustDialog by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showRevokeTrustDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    val internalSupport = source.isInternalSupport
    val untrusted = (source.state as? PatcherRuntimePluginSourceState.State.Untrusted)
        ?.takeUnless { internalSupport }
    val failed = source.state as? PatcherRuntimePluginSourceState.State.Failed
    val actionsEnabled = remoteSourceBusyState == null
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService(ClipboardManager::class.java) }
    val sourceName = if (internalSupport) stringResource(R.string.runtime_shared_support_name)
    else remember(source.name) { source.name.toRuntimeMainName() }
    val sourceLabel = remember(sourceName) { sourceName.toRuntimeDisplayLabel() }

    RuntimePluginCard(
        title = sourceName,
        version = source.version,
        updateVersion = updateVersion,
        status = when (source.state) {
            is PatcherRuntimePluginSourceState.State.Loaded ->
                stringResource(R.string.downloader_source_state_loaded)
            is PatcherRuntimePluginSourceState.State.Untrusted ->
                stringResource(R.string.downloader_plugin_state_untrusted)
            is PatcherRuntimePluginSourceState.State.Failed ->
                stringResource(R.string.downloader_source_state_failed)
            PatcherRuntimePluginSourceState.State.Missing ->
                stringResource(R.string.patcher_runtime_missing)
        },
        type = RuntimePluginType.Remote,
        detail = source.repoUrl.toGitHubRepoDisplayName(),
        modifier = modifier,
        leadingContent = {
            app.universal.patch.manager.ui.component.FlatRowIcon(androidx.compose.material.icons.Icons.Outlined.Extension)
        },
        secondaryActionLabel = if (internalSupport) null else stringResource(R.string.delete),
        onSecondaryAction = { showDeleteDialog = true },
        middleActionLabel = stringResource(R.string.settings),
        onMiddleAction = { showSettingsDialog = true },
        primaryActionLabel = stringResource(
            if (untrusted != null) R.string.trust else R.string.update
        ),
        onPrimaryAction = {
            if (untrusted != null) {
                showTrustDialog = true
            } else {
                viewModel.updatePluginSource(source.entry.id)
            }
        },
        prominent = untrusted != null,
        primaryActionEnabled = actionsEnabled,
        middleActionEnabled = actionsEnabled,
        secondaryActionEnabled = actionsEnabled,
        footerActionLabel = stringResource(R.string.downloader_plugin_revoke_trust)
            .takeIf {
                !internalSupport && source.state !is PatcherRuntimePluginSourceState.State.Untrusted &&
                    source.state !is PatcherRuntimePluginSourceState.State.Missing
            },
        onFooterAction = { showRevokeTrustDialog = true },
        footerActionEnabled = actionsEnabled,
        extraSupportingContent = {
            if (failed != null) {
                TextButton(
                    modifier = Modifier.padding(horizontal = 0.dp),
                    onClick = { showErrorDialog = true }
                ) {
                    Text(stringResource(R.string.downloader_plugin_view_error))
                }
            }
        }
    )

    if (showTrustDialog && untrusted != null) {
        TrustRuntimeDialog(
            title = sourceName,
            signature = untrusted.signature,
            secondaryLabel = R.string.delete,
            onDismiss = { showTrustDialog = false },
            onTrust = {
                showTrustDialog = false
                viewModel.trustPluginSource(source.entry.id)
            },
            onSecondary = {
                showTrustDialog = false
                showDeleteDialog = true
            }
        )
    }
    if (showErrorDialog && failed != null) {
        ExceptionViewerDialog(
            text = remember(failed.throwable) {
                failed.throwable.stackTraceToString()
            },
            onDismiss = { showErrorDialog = false }
        )
    }
    if (showDeleteDialog && !internalSupport) {
        ConfirmDialog(
            title = stringResource(R.string.patcher_runtime_source_delete_title),
            description = stringResource(R.string.patcher_runtime_source_delete_description, sourceLabel),
            icon = Icons.Outlined.Delete,
            confirmLabelRes = R.string.confirm,
            onDismiss = { showDeleteDialog = false },
            onConfirm = {
                showDeleteDialog = false
                viewModel.removePluginSource(source.entry.id)
            }
        )
    }
    if (
        showRevokeTrustDialog && !internalSupport &&
        source.state !is PatcherRuntimePluginSourceState.State.Untrusted &&
        source.state !is PatcherRuntimePluginSourceState.State.Missing
    ) {
        ConfirmDialog(
            title = stringResource(R.string.downloader_plugin_revoke_trust_dialog_title),
            description = stringResource(
                R.string.patcher_runtime_revoke_trust_description,
                sourceLabel
            ),
            icon = Icons.Outlined.WarningAmber,
            onDismiss = { showRevokeTrustDialog = false },
            onConfirm = {
                showRevokeTrustDialog = false
                viewModel.revokePluginSourceTrust(source.entry.id)
            }
        )
    }
    if (showSettingsDialog) {
        RuntimeSourceSettingsDialog(
            source = source,
            sourceLabel = sourceLabel,
            onDismiss = { showSettingsDialog = false },
            onAutoUpdateChanged = { viewModel.setPluginSourceAutoUpdate(source.entry.id, it) },
            onLatestChanged = { viewModel.setPluginSourceLatest(source.entry.id, it) },
            onPrereleaseChanged = { viewModel.setPluginSourcePrerelease(source.entry.id, it) },
            onCopyRepoUrl = {
                clipboard?.setPrimaryClip(
                    ClipData.newPlainText(
                        source.repoUrl.toGitHubRepoDisplayName(),
                        source.repoUrl
                    )
                )
                context.toast(context.getString(R.string.runtime_plugin_url_copied))
            }
        )
    }
}

@Composable
private fun InstalledRuntimeCard(
    packageName: String,
    state: PatcherRuntimePluginState,
    viewModel: PatcherRuntimePluginsViewModel,
    modifier: Modifier = Modifier
) {
    var showTrustDialog by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var showRevokeTrustDialog by remember { mutableStateOf(false) }
    var showUninstallDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val loaded = state as? PatcherRuntimePluginState.Loaded
    val failed = state as? PatcherRuntimePluginState.Failed
    val packageInfo = remember(packageName, state) {
        viewModel.pm.getPackageInfo(packageName)
    }
    val appName = remember(packageName, packageInfo) {
        packageInfo?.applicationInfo?.loadLabel(context.packageManager)?.toString()
            ?: packageName
    }
    val runtimeName = remember(appName) { appName.toRuntimeMainName() }
    val runtimeLabel = remember(runtimeName) { runtimeName.toRuntimeDisplayLabel() }
    val signature = remember(packageName, state) {
        runCatching {
            val androidSignature = viewModel.pm.getSignature(packageName)
            MessageDigest.getInstance("SHA-256")
                .digest(androidSignature.toByteArray())
                .toUpperHexString()
        }.getOrNull()
    }

    RuntimePluginCard(
        title = runtimeName,
        version = packageInfo?.versionName ?: loaded?.plugin?.version,
        status = when (state) {
            is PatcherRuntimePluginState.Loaded -> stringResource(R.string.downloader_source_state_loaded)
            is PatcherRuntimePluginState.Failed -> stringResource(R.string.downloader_source_state_failed)
            PatcherRuntimePluginState.Untrusted -> stringResource(R.string.downloader_plugin_state_untrusted)
        },
        type = RuntimePluginType.Local,
        detail = packageName,
        modifier = modifier,
        secondaryActionLabel = stringResource(R.string.uninstall),
        onSecondaryAction = { showUninstallDialog = true },
        primaryActionLabel = stringResource(
            when (state) {
                is PatcherRuntimePluginState.Loaded ->
                    R.string.downloader_plugin_revoke_trust
                is PatcherRuntimePluginState.Failed ->
                    R.string.downloader_plugin_view_error
                PatcherRuntimePluginState.Untrusted ->
                    R.string.trust
            }
        ),
        onPrimaryAction = {
            when (state) {
                is PatcherRuntimePluginState.Loaded ->
                    showRevokeTrustDialog = true
                is PatcherRuntimePluginState.Failed ->
                    showErrorDialog = true
                PatcherRuntimePluginState.Untrusted ->
                    showTrustDialog = true
            }
        },
        prominent = state !is PatcherRuntimePluginState.Loaded,
        leadingContent = {
            app.universal.patch.manager.ui.component.FlatRowIcon(androidx.compose.material.icons.Icons.Outlined.Extension)
        }
    )

    if (showTrustDialog) {
        TrustRuntimeDialog(
            title = runtimeName,
            signature = signature,
            secondaryLabel = R.string.uninstall,
            onDismiss = { showTrustDialog = false },
            onTrust = {
                showTrustDialog = false
                viewModel.trustPlugin(packageName)
            },
            onSecondary = {
                showTrustDialog = false
                showUninstallDialog = true
            }
        )
    }
    if (showErrorDialog && failed != null) {
        ExceptionViewerDialog(
            text = remember(failed.throwable) {
                failed.throwable.stackTraceToString()
            },
            onDismiss = { showErrorDialog = false }
        )
    }
    if (showRevokeTrustDialog && loaded != null) {
        ConfirmDialog(
            title = stringResource(R.string.downloader_plugin_revoke_trust_dialog_title),
            description = stringResource(
                R.string.patcher_runtime_revoke_trust_description,
                runtimeLabel
            ),
            icon = Icons.Outlined.WarningAmber,
            onDismiss = { showRevokeTrustDialog = false },
            onConfirm = {
                showRevokeTrustDialog = false
                viewModel.revokePluginTrust(packageName)
            }
        )
    }
    if (showUninstallDialog) {
        ConfirmDialog(
            title = stringResource(R.string.patcher_runtime_uninstall_title),
            description = stringResource(R.string.patcher_runtime_uninstall_description, runtimeLabel),
            icon = Icons.Outlined.Delete,
            confirmLabelRes = R.string.confirm,
            onDismiss = { showUninstallDialog = false },
            onConfirm = {
                showUninstallDialog = false
                viewModel.uninstallPlugin(packageName)
            }
        )
    }
}

private enum class RuntimePluginType(@StringRes val labelRes: Int) {
    Local(R.string.downloader_plugin_type_legacy),
    Remote(R.string.downloader_plugin_type_modern)
}

private fun String.toRuntimeDisplayLabel(): String =
    if (endsWith(" runtime", ignoreCase = true)) this else "$this runtime"

private fun String?.toRuntimeVersionLabel(): String? {
    val version = this?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return "v${version.removePrefix("v").removePrefix("V")}"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RuntimePluginCard(
    title: String,
    version: String?,
    status: String,
    type: RuntimePluginType,
    detail: String,
    primaryActionLabel: String,
    secondaryActionLabel: String?,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    updateVersion: String? = null,
    middleActionLabel: String? = null,
    onMiddleAction: (() -> Unit)? = null,
    footerActionLabel: String? = null,
    onFooterAction: (() -> Unit)? = null,
    prominent: Boolean = false,
    extraSupportingContent: (@Composable (() -> Unit))? = null,
    primaryActionEnabled: Boolean = true,
    secondaryActionEnabled: Boolean = true,
    middleActionEnabled: Boolean = true,
    footerActionEnabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null
) {
    var menuOpen by remember { mutableStateOf(false) }
    val versionLabel = version.toRuntimeVersionLabel()
    val newVersion = updateVersion?.toRuntimeVersionLabel()?.takeIf { it != versionLabel }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(start = 16.dp, top = 10.dp, end = 4.dp, bottom = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            leadingContent?.invoke() ?: RuntimePluginLeadingIcon(
                if (type == RuntimePluginType.Local) Icons.Outlined.Folder else Icons.Outlined.Link
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOfNotNull(versionLabel, status).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                newVersion?.let {
                    Text(
                        text = stringResource(R.string.bundle_update_manual_available_with_version, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                extraSupportingContent?.invoke()
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    @Composable
                    fun item(label: String?, enabled: Boolean, onClick: (() -> Unit)?) {
                        if (label == null || onClick == null) return
                        DropdownMenuItem(
                            text = { Text(label) },
                            enabled = enabled,
                            onClick = {
                                menuOpen = false
                                onClick()
                            }
                        )
                    }
                    item(primaryActionLabel, primaryActionEnabled, onPrimaryAction)
                    item(middleActionLabel, middleActionEnabled, onMiddleAction)
                    item(footerActionLabel, footerActionEnabled, onFooterAction)
                    item(secondaryActionLabel, secondaryActionEnabled, onSecondaryAction)
                }
            }
        }
        if (prominent) {
            FilledTonalButton(
                onClick = onPrimaryAction,
                enabled = primaryActionEnabled,
                modifier = Modifier.padding(start = 58.dp, top = 4.dp)
            ) {
                Text(primaryActionLabel)
            }
        }
    }
}

@Composable
private fun RuntimePluginLeadingIcon(icon: ImageVector) {
    Card(
        shape = MaterialTheme.shapes.large.withClassicCorner(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun RuntimeSourceSettingsDialog(
    source: PatcherRuntimePluginSourceState,
    sourceLabel: String,
    onDismiss: () -> Unit,
    onAutoUpdateChanged: (Boolean) -> Unit,
    onLatestChanged: (Boolean) -> Unit,
    onPrereleaseChanged: (Boolean) -> Unit,
    onCopyRepoUrl: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        // Wider than the platform default so the switch rows keep room for their descriptions.
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 16.dp),
        title = { CenteredDialogTitle(stringResource(R.string.downloader_source_settings_title, sourceLabel)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = source.repoUrl.toGitHubRepoDisplayName(),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RuntimeSourceSwitchRow(
                            title = stringResource(R.string.downloader_source_auto_update),
                            description = stringResource(R.string.auto_update_description),
                            checked = source.entry.autoUpdate,
                            onCheckedChange = onAutoUpdateChanged
                        )
                        RuntimeSourceSwitchRow(
                            title = stringResource(R.string.downloader_source_prerelease),
                            description = stringResource(R.string.downloader_source_prerelease_description),
                            checked = source.entry.prerelease && !source.entry.latest,
                            onCheckedChange = onPrereleaseChanged,
                            enabled = !source.entry.latest
                        )
                        RuntimeSourceSwitchRow(
                            title = stringResource(R.string.downloader_source_latest),
                            description = stringResource(R.string.downloader_source_latest_description),
                            checked = source.entry.latest,
                            onCheckedChange = onLatestChanged
                        )
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.downloader_source_repo_url),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = source.repoUrl,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            IconButton(onClick = onCopyRepoUrl) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = stringResource(R.string.copy_to_clipboard)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        }
    )
}

@Composable
private fun RuntimeSourceSwitchRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                }
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                }
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        ExpressiveSettingsSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled
        )
    }
}

@Composable
private fun EmptyRuntimeText(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun TrustRuntimeDialog(
    title: String,
    signature: String?,
    @StringRes secondaryLabel: Int? = null,
    onDismiss: () -> Unit,
    onTrust: () -> Unit,
    onSecondary: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null
            )
        },
        title = {
            Text(
                text = stringResource(R.string.patcher_runtime_trust_dialog_title),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.patcher_runtime_trust_dialog_body),
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrustDialogSectionLabel(
                        text = stringResource(R.string.downloader_plugin_trust_dialog_plugin)
                    )
                    Text(
                        text = title,
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TrustDialogSectionLabel(
                        text = stringResource(R.string.patcher_runtime_signature_label)
                    )
                    if (signature != null) {
                        Text(
                            text = signature.chunked(2).joinToString(" "),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                                .verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace
                            ),
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Text(
                            text = stringResource(
                                R.string.patcher_runtime_signature_after_trust
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (secondaryLabel != null && onSecondary != null) {
                TextButton(onClick = onSecondary) {
                    Text(stringResource(secondaryLabel))
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(onClick = onTrust) {
                    Text(stringResource(R.string.confirm))
                }
            }
        }
    )
}

@Composable
private fun TrustDialogSectionLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center
    )
}

private fun String.toGitHubRepoDisplayName(): String {
    val marker = "github.com/"
    val afterHost = substringAfter(marker, missingDelimiterValue = this)
    val parts = afterHost.trim('/').split('/').filter(String::isNotBlank)
    return if (parts.size >= 2) {
        "${parts[0]}/${parts[1]}"
    } else {
        this
    }
}

private fun ByteArray.toUpperHexString(): String {
    val result = StringBuilder(size * 2)
    for (byte in this) {
        result.append(HEX_CHARS[(byte.toInt() ushr 4) and 0x0F])
        result.append(HEX_CHARS[byte.toInt() and 0x0F])
    }
    return result.toString()
}

private const val HEX_CHARS = "0123456789ABCDEF"
