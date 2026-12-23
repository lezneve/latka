package app.universal.patch.manager.ui.component.bundle

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Source
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.domain.bundles.PatchBundleSource
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.patcher.patch.PatchBundleInfo
import app.universal.patch.manager.patcher.patch.PatchBundleType
import app.universal.patch.manager.ui.component.FlatActionRow
import app.universal.patch.manager.ui.component.FlatRowIcon
import app.universal.patch.manager.ui.component.FlatStatusBadge
import app.universal.patch.manager.ui.component.haptics.HapticCheckbox

@Composable
internal fun SourceListRow(
    src: PatchBundleSource,
    bundleInfo: PatchBundleInfo.Global?,
    patchCount: Int,
    manualUpdateInfo: PatchBundleRepository.ManualBundleUpdateInfo?,
    selectable: Boolean,
    isBundleSelected: Boolean,
    toggleSelection: (Boolean) -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onUpdate: () -> Unit,
    onForceUpdate: () -> Unit,
    onDisable: () -> Unit,
    modifier: Modifier = Modifier
) {
    var viewBundleDialogPage by rememberSaveable(src.uid) { mutableStateOf(false) }

    if (viewBundleDialogPage) {
        BundleInformationDialog(
            src = src,
            patchCount = patchCount,
            onDismissRequest = { viewBundleDialogPage = false },
            onDeleteRequest = {
                viewBundleDialogPage = false
                onDelete()
            },
            onDisableRequest = {
                viewBundleDialogPage = false
                onDisable()
            },
            onUpdate = {
                viewBundleDialogPage = false
                onUpdate()
            },
            onForceUpdate = {
                viewBundleDialogPage = false
                onForceUpdate()
            }
        )
    }

    val engineLabel = when (bundleInfo?.bundleType) {
        PatchBundleType.MORPHE -> stringResource(R.string.bundle_type_morphe)
        PatchBundleType.RESEAM -> stringResource(R.string.bundle_type_reseam)
        PatchBundleType.REVANCED -> stringResource(R.string.bundle_type_revanced)
        PatchBundleType.AMPLE -> stringResource(R.string.bundle_type_ample)
        null -> null
    }
    val versionLabel = src.version?.takeIf { it.isNotBlank() }?.let { version ->
        if (version.startsWith("v", ignoreCase = true)) version else "v$version"
    }
    val patchCountLabel = if (src.state is PatchBundleSource.State.Available && patchCount > 0) {
        pluralStringResource(R.plurals.patch_count, patchCount, patchCount)
    } else {
        null
    }
    val subtitle = listOfNotNull(engineLabel, versionLabel ?: patchCountLabel)
        .joinToString(" · ")
        .ifBlank { null }

    val (stateLabel, isWarning, isActive) = when {
        !src.enabled -> Triple(stringResource(R.string.sources_state_disabled), false, false)
        src.state is PatchBundleSource.State.Failed -> Triple(stringResource(R.string.sources_state_error), true, false)
        src.state is PatchBundleSource.State.Missing -> Triple(stringResource(R.string.sources_state_missing), true, false)
        manualUpdateInfo != null -> Triple(stringResource(R.string.sources_state_update), false, true)
        else -> Triple(stringResource(R.string.sources_state_ready), false, false)
    }

    FlatActionRow(
        title = src.displayTitle,
        subtitle = subtitle,
        modifier = modifier,
        leading = {
            if (selectable) {
                HapticCheckbox(
                    checked = isBundleSelected,
                    onCheckedChange = toggleSelection,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                FlatRowIcon(icon = Icons.Outlined.Source)
            }
        },
        trailing = {
            FlatStatusBadge(
                text = stateLabel,
                isWarning = isWarning,
                isActive = isActive
            )
        },
        onClick = {
            if (selectable) {
                toggleSelection(!isBundleSelected)
            } else {
                viewBundleDialogPage = true
            }
        },
        onLongClick = {
            if (selectable) {
                toggleSelection(!isBundleSelected)
            } else {
                onSelect()
            }
        }
    )
}
