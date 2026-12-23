package app.universal.patch.manager.ui.screen.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.rememberAppBarScrollBehavior
import app.universal.patch.manager.ui.screen.dashboard.LsposedTabScreen
import app.universal.patch.manager.ui.viewmodel.LsposedViewModel
import org.koin.androidx.compose.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LsposedSettingsScreen(
    onBackClick: () -> Unit,
    viewModel: LsposedViewModel = koinViewModel()
) {
    val scrollBehavior = rememberAppBarScrollBehavior()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.lsposed_modules),
                onBackClick = onBackClick,
                scrollBehavior = scrollBehavior,
                actions = {
                    if (viewModel.frameworkState.rootAvailable) {
                        IconButton(onClick = { showAddDialog = true }) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add)
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        LsposedTabScreen(
            modifier = Modifier.padding(paddingValues),
            showAddDialog = showAddDialog,
            onAddDialogDismiss = { showAddDialog = false },
            viewModel = viewModel
        )
    }
}
