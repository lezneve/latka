package app.universal.patch.manager.ui.screen.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.data.room.apps.installed.InstallType
import app.universal.patch.manager.data.room.apps.installed.InstalledApp
import app.universal.patch.manager.network.dto.ReVancedAnnouncement
import app.universal.patch.manager.network.runtime.PatcherRuntimeKind
import app.universal.patch.manager.patcher.aapt.Aapt
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH
import app.universal.patch.manager.ui.component.FlatActionRow
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.FlatNoticeRow
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import app.universal.patch.manager.ui.component.PrimaryActionButton
import app.universal.patch.manager.ui.component.SectionHeader
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.model.navigation.Announcement
import app.universal.patch.manager.ui.viewmodel.InstalledAppsViewModel
import app.universal.patch.manager.ui.viewmodel.NewPluginNotification
import app.universal.patch.manager.util.savedAppBasePackage

private const val MAX_RECENT_APPS = 5

@Composable
internal fun HomeTabScreen(
    installedApps: List<InstalledApp>,
    installedAppsViewModel: InstalledAppsViewModel,
    loadedRuntimeKinds: Set<PatcherRuntimeKind>,
    appInputEnabled: Boolean,
    updatedManagerVersion: String?,
    newPluginNotifications: List<NewPluginNotification>,
    unreadAnnouncement: ReVancedAnnouncement?,
    onStartPatching: () -> Unit,
    onAppClick: (String) -> Unit,
    onViewAllApps: () -> Unit,
    onUpdateApp: (InstalledApp) -> Unit,
    onOpenRuntimes: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenDownloaderPlugins: () -> Unit,
    onDismissDownloaderPlugins: () -> Unit,
    onDismissRuntimePlugins: () -> Unit,
    onViewAnnouncement: (Announcement.Payload) -> Unit,
    onDismissAnnouncement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val engineKinds = remember(loadedRuntimeKinds) {
        loadedRuntimeKinds.filter { it != PatcherRuntimeKind.SHARED_SUPPORT }
    }
    val recentApps = remember(installedApps) {
        installedApps.take(MAX_RECENT_APPS)
    }

    LazyColumnWithScrollbar(
        modifier = modifier.fillMaxSize(),
        thumbLength = DASHBOARD_SCROLLBAR_THUMB_LENGTH,
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
    ) {
        if (!Aapt.supportsDevice()) {
            item(key = "notice-aapt") {
                FlatNoticeRow(
                    icon = Icons.Outlined.WarningAmber,
                    text = stringResource(R.string.unsupported_architecture_warning),
                    isWarning = true
                )
                FlatDivider()
            }
        }

        if (!updatedManagerVersion.isNullOrEmpty()) {
            item(key = "notice-update") {
                FlatNoticeRow(
                    icon = Icons.Outlined.Update,
                    text = stringResource(R.string.home_manager_update_available, updatedManagerVersion),
                    onClick = onOpenUpdate
                )
                FlatDivider()
            }
        }

        newPluginNotifications.forEach { notification ->
            item(key = "notice-plugin-${notification.name}") {
                when (notification) {
                    NewPluginNotification.DOWNLOADER -> FlatNoticeRow(
                        icon = Icons.Outlined.Download,
                        text = stringResource(R.string.new_downloader_plugins_notification),
                        onClick = onOpenDownloaderPlugins,
                        actions = {
                            TextButton(onClick = onDismissDownloaderPlugins) {
                                Text(stringResource(R.string.dismiss))
                            }
                        }
                    )
                    NewPluginNotification.PATCHER_RUNTIME -> FlatNoticeRow(
                        icon = Icons.Outlined.Build,
                        text = stringResource(R.string.new_patcher_runtime_plugins_notification),
                        onClick = onOpenRuntimes,
                        actions = {
                            TextButton(onClick = onDismissRuntimePlugins) {
                                Text(stringResource(R.string.dismiss))
                            }
                        }
                    )
                }
                FlatDivider()
            }
        }

        if (unreadAnnouncement != null) {
            item(key = "notice-announcement-${unreadAnnouncement.id}") {
                FlatNoticeRow(
                    icon = Icons.Outlined.Notifications,
                    text = stringResource(R.string.new_announcement, unreadAnnouncement.title),
                    isWarning = unreadAnnouncement.level > 0,
                    actions = {
                        TextButton(onClick = onDismissAnnouncement) {
                            Text(stringResource(R.string.dismiss))
                        }
                        TextButton(
                            onClick = {
                                onDismissAnnouncement()
                                onViewAnnouncement(Announcement.Payload.from(unreadAnnouncement))
                            }
                        ) {
                            Text(stringResource(R.string.view_announcement))
                        }
                    }
                )
                FlatDivider()
            }
        }

        item(key = "primary-action") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(MaterialTheme.shapes.extraLarge)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.home_hero_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = stringResource(R.string.home_patch_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                PrimaryActionButton(
                    text = stringResource(R.string.home_start_patching),
                    icon = Icons.Outlined.Extension,
                    enabled = appInputEnabled,
                    onClick = onStartPatching
                )
            }
        }

        item(key = "recent-header") {
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader(stringResource(R.string.home_recent_apps))
        }

        if (recentApps.isEmpty()) {
            item(key = "recent-empty") {
                Text(
                    text = stringResource(R.string.home_recent_apps_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        } else {
            itemsIndexed(
                items = recentApps,
                key = { _, app -> "recent-${app.currentPackageName}" }
            ) { index, app ->
                val packageInfo = installedAppsViewModel.packageInfoMap[app.currentPackageName]
                val displayPackage = if (app.installType == InstallType.SAVED) {
                    app.originalPackageName.takeIf { it.isNotBlank() }
                        ?: savedAppBasePackage(app.currentPackageName)
                } else {
                    app.currentPackageName
                }
                val title = installedAppsViewModel.appLabelMap[app.currentPackageName]
                    ?.takeIf { it.isNotBlank() }
                    ?: displayPackage
                val subtitle = buildString {
                    if (app.version.isNotBlank()) {
                        append(app.version)
                        append(" · ")
                    }
                    append(displayPackage)
                }
                FlatActionRow(
                    title = title,
                    subtitle = subtitle,
                    leading = {
                        AppIcon(
                            packageInfo = packageInfo,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            packageName = displayPackage
                        )
                    },
                    trailing = {
                        val hasPatchUpdate = installedAppsViewModel
                            .bundleSummaries[app.currentPackageName]
                            .orEmpty()
                            .any { it.hasUpdate }
                        if (hasPatchUpdate) {
                            FilledTonalButton(onClick = { onUpdateApp(app) }, enabled = appInputEnabled) {
                                Text(stringResource(R.string.update_patched_app))
                            }
                        }
                    },
                    onClick = { onAppClick(app.currentPackageName) }
                )
                if (index < recentApps.lastIndex || installedApps.size > MAX_RECENT_APPS) {
                    FlatDivider()
                }
            }
            if (installedApps.size > MAX_RECENT_APPS) {
                item(key = "recent-view-all") {
                    FlatActionRow(
                        title = stringResource(R.string.home_view_all_apps),
                        onClick = onViewAllApps
                    )
                }
            }
        }

        item(key = "environment-section") {
            Spacer(modifier = Modifier.height(16.dp))
            SectionHeader(stringResource(R.string.home_environment))
            val runtimeSubtitle = if (engineKinds.isEmpty()) {
                stringResource(R.string.home_runtimes_none)
            } else {
                pluralStringResource(
                    R.plurals.home_runtimes_available,
                    engineKinds.size,
                    engineKinds.size
                )
            }
            FlatActionRow(
                title = stringResource(R.string.patcher_runtime_plugins),
                subtitle = runtimeSubtitle,
                icon = Icons.Outlined.Extension,
                onClick = onOpenRuntimes
            )
            FlatDivider()
        }
    }
}
