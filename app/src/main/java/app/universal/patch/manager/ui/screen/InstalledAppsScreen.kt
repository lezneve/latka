package app.universal.patch.manager.ui.screen

import android.content.pm.PackageInfo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.R
import app.universal.patch.manager.data.room.apps.installed.InstallType
import app.universal.patch.manager.data.room.apps.installed.InstalledApp
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.AppLabel
import app.universal.patch.manager.ui.component.CenteredDialogTitle
import app.universal.patch.manager.ui.component.CollectionDialog
import app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH
import app.universal.patch.manager.ui.component.FlatActionRow
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import app.universal.patch.manager.ui.component.SecondaryActionButton
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.component.haptics.HapticCheckbox
import app.universal.patch.manager.ui.model.InstalledAppAction
import app.universal.patch.manager.ui.screen.dashboard.FlatSearchField
import app.universal.patch.manager.ui.viewmodel.InstalledAppsViewModel
import app.universal.patch.manager.util.savedAppBasePackage
import org.koin.androidx.compose.koinViewModel
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun InstalledAppsScreen(
    onAppClick: (InstalledApp) -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onAppAction: (InstalledApp, InstalledAppAction) -> Unit,
    viewModel: InstalledAppsViewModel = koinViewModel(),
    onUpdateApp: (InstalledApp) -> Unit = {},
    showOrderDialog: Boolean = false,
    onDismissOrderDialog: () -> Unit = {},
    searchQuery: String = "",
    onSearchQueryChange: (String) -> Unit = {},
    onSelectLocalApk: (() -> Unit)? = null,
    localApkEnabled: Boolean = true
) {
    val installedApps = viewModel.apps.collectAsStateWithLifecycle(initialValue = null).value
    val selectionActive = viewModel.selectedApps.isNotEmpty()
    val normalizedQuery = searchQuery.trim().lowercase()
    val filteredApps = installedApps?.let { apps ->
        if (normalizedQuery.isBlank()) {
            apps
        } else {
            apps.filter { app ->
                val packageName = if (app.installType == InstallType.SAVED) {
                    app.originalPackageName.takeIf { it.isNotBlank() }
                        ?: savedAppBasePackage(app.currentPackageName)
                } else {
                    app.currentPackageName
                }
                val label = viewModel.appLabelMap[app.currentPackageName].orEmpty()
                val searchText = buildString {
                    append(packageName)
                    if (packageName != app.currentPackageName) {
                        append(' ')
                        append(app.currentPackageName)
                    }
                    if (label.isNotBlank()) {
                        append(' ')
                        append(label)
                    }
                }.lowercase()
                searchText.contains(normalizedQuery)
            }
        }
    }

    LazyColumnWithScrollbar(
        thumbLength = DASHBOARD_SCROLLBAR_THUMB_LENGTH,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        item(key = "apps-search") {
            FlatSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = stringResource(R.string.apps_search_hint),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when {
            installedApps == null -> {
                item(key = "apps-loading") {
                    Text(
                        text = stringResource(R.string.loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            installedApps.isEmpty() -> {
                item(key = "apps-empty") {
                    Text(
                        text = stringResource(R.string.no_patched_apps_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            filteredApps.isNullOrEmpty() && normalizedQuery.isNotBlank() -> {
                item(key = "apps-no-results") {
                    Text(
                        text = stringResource(R.string.app_filter_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            else -> {
                val visibleApps = filteredApps.orEmpty()
                itemsIndexed(
                    items = visibleApps,
                    key = { _, app -> app.currentPackageName }
                ) { index, installedApp ->
                    val packageName = installedApp.currentPackageName
                    val packageInfo = viewModel.packageInfoMap[packageName]
                    val displayPackageName = if (installedApp.installType == InstallType.SAVED) {
                        installedApp.originalPackageName.takeIf { it.isNotBlank() }
                            ?: savedAppBasePackage(packageName)
                    } else {
                        packageName
                    }
                    val title = viewModel.appLabelMap[packageName]
                        ?.takeIf { it.isNotBlank() }
                        ?: displayPackageName
                    val subtitle = buildString {
                        if (installedApp.version.isNotBlank()) {
                            append(installedApp.version)
                            append(" · ")
                        }
                        append(displayPackageName)
                    }
                    val isSelected = packageName in viewModel.selectedApps
                    val hasBundleUpdate = viewModel.bundleSummaries[packageName]
                        .orEmpty()
                        .any { it.hasUpdate }

                    FlatActionRow(
                        title = title,
                        subtitle = subtitle,
                        leading = {
                            if (selectionActive) {
                                HapticCheckbox(
                                    checked = isSelected,
                                    onCheckedChange = { viewModel.toggleSelection(installedApp) },
                                    modifier = Modifier.size(44.dp)
                                )
                            } else {
                                AppIcon(
                                    packageInfo = packageInfo,
                                    contentDescription = null,
                                    modifier = Modifier.size(44.dp),
                                    packageName = displayPackageName
                                )
                            }
                        },
                        trailing = {
                            if (hasBundleUpdate && !selectionActive) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(onClick = { onUpdateApp(installedApp) }) {
                                        Text(stringResource(R.string.update_patched_app))
                                    }
                                    Icon(
                                        imageVector = Icons.Outlined.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else if (!selectionActive) {
                                Icon(
                                    imageVector = Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        },
                        onClick = {
                            if (selectionActive) {
                                viewModel.toggleSelection(installedApp)
                            } else {
                                onAppClick(installedApp)
                            }
                        },
                        onLongClick = { viewModel.toggleSelection(installedApp) }
                    )
                    if (index < visibleApps.lastIndex) {
                        FlatDivider()
                    }
                }
            }
        }

        if (onSelectLocalApk != null) {
            item(key = "apps-select-local") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    SecondaryActionButton(
                        text = stringResource(R.string.select_local_apk),
                        enabled = localApkEnabled,
                        onClick = onSelectLocalApk
                    )
                }
            }
        }
    }

    if (showOrderDialog) {
        AppsOrderDialog(
            apps = installedApps.orEmpty(),
            appInfoMap = viewModel.packageInfoMap,
            appLabelMap = viewModel.appLabelMap,
            playStoreInstallerSourceMap = viewModel.playStoreInstallerSourceMap,
            onDismissRequest = onDismissOrderDialog,
            onConfirm = { ordered ->
                viewModel.reorderApps(ordered.map(InstalledApp::currentPackageName))
                onDismissOrderDialog()
            }
        )
    }
}

@Composable
private fun AppsOrderDialog(
    apps: List<InstalledApp>,
    appInfoMap: Map<String, PackageInfo?>,
    appLabelMap: Map<String, String>,
    playStoreInstallerSourceMap: Map<String, Boolean>,
    onDismissRequest: () -> Unit,
    onConfirm: (List<InstalledApp>) -> Unit
) {
    val workingOrder = remember(apps) { apps.toMutableStateList() }
    val lazyListState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
        workingOrder.add(to.index, workingOrder.removeAt(from.index))
    }

    CollectionDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = { onConfirm(workingOrder.toList()) }, enabled = workingOrder.isNotEmpty()) {
                Text(text = stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(R.string.cancel))
            }
        },
        title = { CenteredDialogTitle(text = stringResource(R.string.apps_reorder_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.apps_reorder_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyColumnWithScrollbar(
                    thumbLength = DASHBOARD_SCROLLBAR_THUMB_LENGTH,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    reserveScrollbarSpace = true,
                    state = lazyListState
                ) {
                    itemsIndexed(workingOrder, key = { _, app -> app.currentPackageName }) { index, app ->
                        val interactionSource = remember { MutableInteractionSource() }
                        ReorderableItem(reorderableState, key = app.currentPackageName) { _ ->
                            AppsOrderRow(
                                index = index,
                                app = app,
                                packageInfo = appInfoMap[app.currentPackageName],
                                appLabel = appLabelMap[app.currentPackageName],
                                isPlayStoreInstallerSource =
                                    playStoreInstallerSourceMap[app.currentPackageName] == true,
                                interactionSource = interactionSource
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun ReorderableCollectionItemScope.AppsOrderRow(
    index: Int,
    app: InstalledApp,
    packageInfo: PackageInfo?,
    appLabel: String?,
    isPlayStoreInstallerSource: Boolean,
    interactionSource: MutableInteractionSource
) {
    val displayPackageName = if (app.installType == InstallType.SAVED) {
        app.originalPackageName.takeIf { it.isNotBlank() }
            ?: savedAppBasePackage(app.currentPackageName)
    } else {
        app.currentPackageName
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = (index + 1).toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Column(modifier = Modifier.weight(1f)) {
            AppLabel(
                packageInfo = packageInfo,
                labelOverride = appLabel,
                style = MaterialTheme.typography.bodyLarge,
                defaultText = displayPackageName
            )
            val displayInstallType = if (
                app.installType == InstallType.MOUNT && isPlayStoreInstallerSource
            ) {
                InstallType.ROOT_PLAY_STORE
            } else {
                app.installType
            }
            val installTypeLabel = stringResource(displayInstallType.stringResource)
            Text(
                text = installTypeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = {},
            interactionSource = interactionSource,
            modifier = Modifier.draggableHandle()
        ) {
            Icon(
                imageVector = Icons.Filled.DragHandle,
                contentDescription = stringResource(R.string.drag_handle)
            )
        }
    }
}
