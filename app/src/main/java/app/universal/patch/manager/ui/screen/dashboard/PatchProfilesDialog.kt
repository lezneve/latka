package app.universal.patch.manager.ui.screen.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.ConfirmDialog
import app.universal.patch.manager.ui.component.FullscreenDialog
import app.universal.patch.manager.ui.component.bundle.BundleTopBar
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.screen.PatchProfilesScreen
import app.universal.patch.manager.ui.viewmodel.PatchProfileLaunchData
import app.universal.patch.manager.ui.viewmodel.PatchProfilesViewModel
import app.universal.patch.manager.util.toast

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PatchProfilesDialog(
    viewModel: PatchProfilesViewModel,
    onDismissRequest: () -> Unit,
    onProfileLaunch: (PatchProfileLaunchData) -> Unit
) {
    val context = LocalContext.current
    val profiles by viewModel.profiles.collectAsStateWithLifecycle(emptyList())
    var searchActive by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showOrderDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
    val selectedCount = viewModel.selectedProfiles.size
    val selectionActive = selectedCount > 0

    if (showDeleteConfirm) {
        ConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                viewModel.handleEvent(PatchProfilesViewModel.Event.DELETE_SELECTED)
            },
            title = stringResource(R.string.delete),
            description = pluralStringResource(
                R.plurals.patch_profile_delete_multiple_dialog_description_quantity,
                selectedCount,
                selectedCount
            ),
            icon = Icons.Outlined.Delete
        )
    }

    FullscreenDialog(
        onDismissRequest = {
            viewModel.handleEvent(PatchProfilesViewModel.Event.CANCEL)
            onDismissRequest()
        }
    ) {
        Scaffold(
            topBar = {
                if (selectionActive) {
                    BundleTopBar(
                        title = pluralStringResource(
                            R.plurals.patch_profiles_selected_quantity,
                            selectedCount,
                            selectedCount
                        ),
                        onBackClick = { viewModel.handleEvent(PatchProfilesViewModel.Event.CANCEL) },
                        backIcon = {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.back)
                            )
                        },
                        actions = {
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Outlined.Delete, stringResource(R.string.delete))
                            }
                        }
                    )
                } else {
                    AppTopBar(
                        title = stringResource(R.string.tab_profiles),
                        onBackClick = {
                            viewModel.handleEvent(PatchProfilesViewModel.Event.CANCEL)
                            onDismissRequest()
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    searchActive = !searchActive
                                    if (!searchActive) searchQuery = ""
                                }
                            ) {
                                Icon(
                                    imageVector = if (searchActive) Icons.Outlined.Close else Icons.Outlined.Search,
                                    contentDescription = stringResource(if (searchActive) R.string.close else R.string.search)
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (profiles.isEmpty()) {
                                        context.toast(context.getString(R.string.patch_profiles_reorder_empty_toast))
                                    } else {
                                        showOrderDialog = true
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Outlined.Sort,
                                    stringResource(R.string.patch_profiles_reorder)
                                )
                            }
                        }
                    )
                }
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (searchActive) {
                    FlatSearchField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = stringResource(R.string.profiles_search_hint),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                PatchProfilesScreen(
                    onProfileClick = { launchData ->
                        onDismissRequest()
                        onProfileLaunch(launchData)
                    },
                    modifier = Modifier.fillMaxSize(),
                    searchQuery = searchQuery,
                    showOrderDialog = showOrderDialog,
                    onDismissOrderDialog = { showOrderDialog = false },
                    viewModel = viewModel
                )
            }
        }
    }
}
