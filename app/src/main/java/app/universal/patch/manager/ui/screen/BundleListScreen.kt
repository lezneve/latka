package app.universal.patch.manager.ui.screen

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.R
import app.universal.patch.manager.domain.bundles.PatchBundleSource
import app.universal.patch.manager.domain.bundles.PatchBundleSource.Extensions.asRemoteOrNull
import app.universal.patch.manager.domain.repository.PatchBundleRepository
import app.universal.patch.manager.network.runtime.PatcherRuntimeKind
import app.universal.patch.manager.ui.component.CenteredDialogTitle
import app.universal.patch.manager.ui.component.CollectionDialog
import app.universal.patch.manager.ui.component.DASHBOARD_SCROLLBAR_THUMB_LENGTH
import app.universal.patch.manager.ui.component.FlatActionRow
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import app.universal.patch.manager.ui.component.PrimaryActionButton
import app.universal.patch.manager.ui.component.SecondaryActionButton
import app.universal.patch.manager.ui.component.SectionHeader
import app.universal.patch.manager.ui.component.bundle.SourceListRow
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.TextButton
import app.universal.patch.manager.ui.component.settings.SettingsSearchHighlight
import app.universal.patch.manager.ui.viewmodel.BundleListViewModel
import app.universal.patch.manager.util.EventEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BundleListScreen(
    viewModel: BundleListViewModel = koinViewModel(),
    eventsFlow: Flow<BundleListViewModel.Event>,
    setSelectedSourceCount: (Int) -> Unit,
    setSelectedSourceHasEnabled: (Boolean) -> Unit,
    searchQuery: String = "",
    showOrderDialog: Boolean = false,
    onDismissOrderDialog: () -> Unit = {},
    onScrollStateChange: (Boolean) -> Unit = {},
    highlightBundleUid: Int? = null,
    onHighlightConsumed: () -> Unit = {},
    loadedRuntimeKinds: Set<PatcherRuntimeKind> = emptySet(),
    onAddSourceClick: () -> Unit = {},
    onOpenRuntimesClick: () -> Unit = {}
) {
    val patchCounts by viewModel.patchCounts.collectAsStateWithLifecycle(emptyMap())
    val sources by viewModel.sources.collectAsStateWithLifecycle<List<PatchBundleSource>?>(initialValue = null)
    val manualUpdateInfo by viewModel.manualUpdateInfo.collectAsStateWithLifecycle(emptyMap())
    val patchBundleRepository: PatchBundleRepository = koinInject()
    val bundleInfos by patchBundleRepository.allBundlesInfoFlow.collectAsStateWithLifecycle(emptyMap())
    val listState = rememberLazyListState()
    val normalizedQuery = searchQuery.trim().lowercase()
    val previousQuery = remember { arrayOf(normalizedQuery) }
    SideEffect {
        if (previousQuery[0] != normalizedQuery) {
            previousQuery[0] = normalizedQuery
            listState.requestScrollToItem(0)
        }
    }
    val filteredSources = remember(sources, normalizedQuery) {
        val currentSources = sources ?: return@remember null
        if (normalizedQuery.isBlank()) {
            currentSources
        } else {
            currentSources.filter { source ->
                val searchText = buildString {
                    append(source.displayTitle)
                    source.displayName?.let { displayName ->
                        append(' ')
                        append(displayName)
                    }
                    source.name.let { name ->
                        append(' ')
                        append(name)
                    }
                    source.version?.let { version ->
                        append(' ')
                        append(version)
                    }
                }.lowercase()
                searchText.contains(normalizedQuery)
            }
        }
    }

    viewModel.pendingMeteredDownload?.let { download ->
        MeteredDownloadConfirmationDialog(
            onDismiss = viewModel::dismissMeteredDownload,
            onDownloadAnyways = download,
        )
    }
    EventEffect(eventsFlow) {
        viewModel.handleEvent(it)
    }
    val selectedUids = remember { derivedStateOf { viewModel.selectedSources.toSet() } }

    LaunchedEffect(selectedUids.value, sources) {
        setSelectedSourceCount(selectedUids.value.size)
        val selectedSources = sources.orEmpty().filter { it.uid in selectedUids.value }
        setSelectedSourceHasEnabled(selectedSources.any { it.enabled })
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { onScrollStateChange(it) }
    }

    LaunchedEffect(highlightBundleUid, filteredSources) {
        val uid = highlightBundleUid ?: return@LaunchedEffect
        val currentSources = filteredSources ?: return@LaunchedEffect
        val index = currentSources.indexOfFirst { it.uid == uid }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        } else if (currentSources.isNotEmpty()) {
            onHighlightConsumed()
        }
    }

    val engineNames = remember(loadedRuntimeKinds) {
        loadedRuntimeKinds
            .filter { it != PatcherRuntimeKind.SHARED_SUPPORT }
            .joinToString(", ") { it.displayName }
    }

    PullToRefreshBox(
        onRefresh = viewModel::refresh,
        isRefreshing = viewModel.isRefreshing
    ) {
        LazyColumnWithScrollbar(
            thumbLength = DASHBOARD_SCROLLBAR_THUMB_LENGTH,
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp)
        ) {
            when {
                sources == null -> {
                    item(key = "sources-loading") {
                        Text(
                            text = stringResource(R.string.loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                sources!!.isEmpty() -> {
                    item(key = "sources-empty") {
                        Text(
                            text = stringResource(R.string.patch_bundle_empty_state),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                filteredSources.isNullOrEmpty() && normalizedQuery.isNotBlank() -> {
                    item(key = "sources-no-results") {
                        Text(
                            text = stringResource(R.string.bundle_search_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                else -> {
                    val currentSources = filteredSources.orEmpty()
                    itemsIndexed(currentSources, key = { _, source -> source.uid }) { index, source ->
                        SettingsSearchHighlight(
                            targetKey = source.uid,
                            activeKey = highlightBundleUid,
                            onHighlightComplete = onHighlightConsumed,
                            contentPadding = PaddingValues(vertical = if (highlightBundleUid != null) 2.dp else 0.dp)
                        ) { highlightModifier ->
                            SourceListRow(
                                src = source,
                                bundleInfo = bundleInfos[source.uid],
                                patchCount = patchCounts[source.uid] ?: 0,
                                manualUpdateInfo = manualUpdateInfo[source.uid],
                                selectable = viewModel.selectedSources.isNotEmpty(),
                                isBundleSelected = source.uid in viewModel.selectedSources,
                                toggleSelection = { selected ->
                                    if (selected) viewModel.selectedSources.add(source.uid)
                                    else viewModel.selectedSources.remove(source.uid)
                                },
                                onSelect = { viewModel.selectedSources.add(source.uid) },
                                onDelete = { viewModel.delete(source) },
                                onUpdate = { viewModel.update(source) },
                                onForceUpdate = { viewModel.forceUpdate(source) },
                                onDisable = { viewModel.disable(source) },
                                modifier = highlightModifier
                            )
                        }
                        if (index < currentSources.lastIndex) {
                            FlatDivider()
                        }
                    }
                }
            }

            item(key = "sources-actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PrimaryActionButton(
                        text = stringResource(R.string.sources_add_source),
                        icon = Icons.Default.Add,
                        onClick = onAddSourceClick
                    )
                    SecondaryActionButton(
                        text = stringResource(R.string.sources_check_updates),
                        enabled = !viewModel.isRefreshing && !sources.isNullOrEmpty(),
                        onClick = viewModel::refresh
                    )
                }
            }

            item(key = "sources-components") {
                Spacer(modifier = Modifier.height(8.dp))
                SectionHeader(stringResource(R.string.sources_components))
                FlatActionRow(
                    title = stringResource(R.string.patcher_runtime_plugins),
                    subtitle = engineNames.ifBlank { stringResource(R.string.home_runtimes_none) },
                    icon = Icons.Outlined.Extension,
                    onClick = onOpenRuntimesClick
                )
                FlatDivider()
            }
        }
    }

    if (showOrderDialog) {
        BundleOrderDialog(
            bundles = sources.orEmpty(),
            onDismissRequest = onDismissOrderDialog,
            onConfirm = { ordered ->
                viewModel.reorder(ordered.map(PatchBundleSource::uid))
                onDismissOrderDialog()
            }
        )
    }
}

@Composable
private fun BundleOrderDialog(
    bundles: List<PatchBundleSource>,
    onDismissRequest: () -> Unit,
    onConfirm: (List<PatchBundleSource>) -> Unit
) {
    val workingOrder = remember(bundles) { bundles.toMutableStateList() }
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
        title = { CenteredDialogTitle(text = stringResource(R.string.bundle_reorder_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.bundle_reorder_description),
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
                    itemsIndexed(workingOrder, key = { _, bundle -> bundle.uid }) { index, bundle ->
                        val interactionSource = remember { MutableInteractionSource() }
                        ReorderableItem(reorderableState, key = bundle.uid) { _ ->
                            BundleOrderRow(
                                index = index,
                                bundle = bundle,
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
private fun ReorderableCollectionItemScope.BundleOrderRow(
    index: Int,
    bundle: PatchBundleSource,
    interactionSource: MutableInteractionSource
) {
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
            Text(
                text = bundle.displayTitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            val typeLabel = stringResource(
                when {
                    bundle.asRemoteOrNull != null -> R.string.bundle_type_remote
                    else -> R.string.bundle_type_local
                }
            )
            Text(
                text = typeLabel,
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
