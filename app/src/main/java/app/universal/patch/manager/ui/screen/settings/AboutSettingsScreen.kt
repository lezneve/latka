package app.universal.patch.manager.ui.screen.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ForkRight
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.getSystemService
import app.universal.patch.manager.BuildConfig
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.ManagerIconImage
import app.universal.patch.manager.ui.component.rememberAppBarScrollBehavior
import app.universal.patch.manager.ui.model.navigation.Settings
import app.universal.patch.manager.util.longPressOnly
import app.universal.patch.manager.util.openUrl
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.util.withHapticFeedback



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSettingsScreen(
    onBackClick: () -> Unit,
    navigate: (Settings.Destination) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = remember(context) { context.getSystemService<ClipboardManager>() }
    val versionCopied = stringResource(R.string.manager_version_copied)
    val versionLabel = remember {
        "v${BuildConfig.VERSION_NAME.removePrefix("v").removePrefix("V")} (${BuildConfig.VERSION_CODE})"
    }
    var showNoticeDialog by rememberSaveable { mutableStateOf(false) }
    var showLicensesDialog by rememberSaveable { mutableStateOf(false) }
    if (showNoticeDialog) NoticeDialog(onDismiss = { showNoticeDialog = false })
    if (showLicensesDialog) LicensesDialog(onDismiss = { showLicensesDialog = false })

    val scrollBehavior = rememberAppBarScrollBehavior()
    Scaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.about),
                scrollBehavior = scrollBehavior,
                onBackClick = onBackClick
            )
        },
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { paddingValues ->
        app.universal.patch.manager.ui.component.ColumnWithScrollbar(
            thumbLength = app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ManagerIconImage(modifier = Modifier.size(72.dp), contentDescription = null)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                    val copyVersion = {
                        if (clipboard != null) {
                            clipboard.setPrimaryClip(ClipData.newPlainText("latka version", versionLabel))
                            context.toast(versionCopied)
                        }
                    }.withHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    Text(
                        text = versionLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.longPressOnly(
                            label = stringResource(R.string.copy_to_clipboard),
                            onLongPress = copyVersion
                        )
                    )
                }
            }
            Text(
                text = stringResource(R.string.about_latka_line),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
            )

            SettingsCard(stringResource(R.string.credits)) {
                SettingsNavRow(
                    title = "Universal Patch Manager",
                    subtitle = stringResource(R.string.about_upm_subtitle),
                    icon = Icons.Outlined.ForkRight,
                    externalLink = true,
                    onClick = { context.openUrl("https://github.com/Jman-Github/Universal-Patch-Manager") }
                )
                SettingsNavRow(
                    title = stringResource(R.string.about_upm_support),
                    subtitle = "GitHub Sponsors · Jman-Github",
                    icon = Icons.Outlined.FavoriteBorder,
                    externalLink = true,
                    onClick = { context.openUrl("https://github.com/sponsors/Jman-Github") }
                )
                SettingsNavRow(
                    title = stringResource(R.string.revanced_manager_credit),
                    subtitle = stringResource(R.string.revanced_manager_credit_subtext),
                    icon = Icons.Outlined.Code,
                    externalLink = true,
                    onClick = { context.openUrl("https://github.com/ReVanced/revanced-manager") }
                )
                SettingsNavRow(
                    title = stringResource(R.string.morphe_manager_credit),
                    subtitle = stringResource(R.string.morphe_manager_credit_prefix).trimEnd() +
                        " https://morphe.software" + stringResource(R.string.morphe_manager_credit_suffix),
                    icon = Icons.Outlined.Code,
                    externalLink = true,
                    onClick = { context.openUrl("https://morphe.software") }
                )
            }

            SettingsCard(stringResource(R.string.licensing)) {
                SettingsNavRow(
                    title = stringResource(R.string.notice),
                    subtitle = stringResource(R.string.notice_description),
                    icon = Icons.Outlined.Description,
                    onClick = { showNoticeDialog = true }
                )
                SettingsNavRow(
                    title = stringResource(R.string.open_source_licenses),
                    subtitle = stringResource(R.string.open_source_licenses_description),
                    icon = Icons.Outlined.Gavel,
                    onClick = { showLicensesDialog = true }
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}


