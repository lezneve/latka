package app.universal.patch.manager.ui.screen

import app.universal.patch.manager.ui.theme.withClassicCorner
import app.universal.patch.manager.ui.component.design.LinearProgressIndicator
import app.universal.patch.manager.ui.component.design.IconButton
import app.universal.patch.manager.ui.component.design.FilledTonalButton
import app.universal.patch.manager.ui.component.design.TextButton
import android.os.Build
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import androidx.annotation.StringRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import app.universal.patch.manager.ui.component.ColumnWithScrollbar
import app.universal.patch.manager.ui.component.LazyColumnWithScrollbar
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.universal.patch.manager.data.platform.Filesystem
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.patcher.StepId
import app.universal.patch.manager.patcher.split.SplitApkPreparer
import app.universal.patch.manager.ui.component.AppScaffold
import app.universal.patch.manager.ui.component.AppTopBar
import app.universal.patch.manager.ui.component.KeepScreenOn
import app.universal.patch.manager.ui.component.CheckedFilterChip
import app.universal.patch.manager.ui.component.ConfirmDialog
import app.universal.patch.manager.ui.component.ExportSavedApkFileNameDialog
import app.universal.patch.manager.ui.component.FullscreenDialog
import app.universal.patch.manager.ui.component.InterceptBackHandler
import app.universal.patch.manager.ui.component.ProgressPercentageBadge
import app.universal.patch.manager.ui.component.TransparentLoadingDialog
import app.universal.patch.manager.ui.component.haptics.HapticExtendedFloatingActionButton
import app.universal.patch.manager.ui.component.patcher.InstallerPickerDialog
import app.universal.patch.manager.ui.component.patcher.Steps
import app.universal.patch.manager.ui.component.patches.PathSelectorDialog
import app.universal.patch.manager.ui.component.RememberedCreateDocument
import app.universal.patch.manager.ui.component.toPickerDirectoryUri
import app.universal.patch.manager.ui.model.State
import app.universal.patch.manager.ui.model.Step
import app.universal.patch.manager.ui.model.StepCategory
import app.universal.patch.manager.ui.model.StepDetail
import app.universal.patch.manager.util.FilenameUtils
import app.universal.patch.manager.util.mutableStateSetOf
import app.universal.patch.manager.util.saver.snapshotStateSetSaver
import app.universal.patch.manager.util.toast
import app.universal.patch.manager.R
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import app.universal.patch.manager.ui.component.CenteredDialogTitle

private data class SplitMergePresetOption(
    val key: String,
    @StringRes val labelRes: Int,
    val modules: Set<String>
)

internal enum class SplitMergeModuleSortMode(
    val storageValue: String,
    @StringRes val labelRes: Int
) {
    DEFAULT("DEFAULT", R.string.merge_split_apk_sort_default),
    NAME_ASC("NAME_ASC", R.string.merge_split_apk_sort_name_asc),
    NAME_DESC("NAME_DESC", R.string.merge_split_apk_sort_name_desc);

    fun sort(modules: List<SplitApkPreparer.SplitArchiveModule>): List<SplitApkPreparer.SplitArchiveModule> =
        when (this) {
            DEFAULT -> modules
            NAME_ASC -> modules.sortedBy { it.name.lowercase() }
            NAME_DESC -> modules.sortedByDescending { it.name.lowercase() }
        }

    companion object {
        fun fromStorage(value: String?): SplitMergeModuleSortMode =
            values().firstOrNull { it.storageValue == value } ?: DEFAULT
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SplitMergeSelectionDialog(
    selection: SplitApkPreparer.SplitArchiveInspection,
    initialModules: Set<String>,
    initialStripNativeLibs: Boolean,
    showStripNativeLibsOption: Boolean = true,
    initialPresetKey: String,
    initialSortMode: SplitMergeModuleSortMode,
    @StringRes confirmTextRes: Int? = null,
    @StringRes confirmTextWithCountRes: Int? = null,
    onDismissRequest: () -> Unit,
    onFilterSelectionChanged: (String, Boolean, Boolean, Boolean) -> Unit,
    onSortModeChanged: (SplitMergeModuleSortMode) -> Unit,
    onConfirm: (Set<String>, Boolean) -> Unit
) {
    val requiredModules = remember(selection) {
        buildSet {
            selection.baseModuleName?.let(::add)
            if (isEmpty()) {
                selection.modules.firstOrNull()?.name?.let(::add)
            }
        }
    }
    val allModules = remember(selection) { selection.modules.map { it.name }.toSet() }
    val effectiveInitialModules = remember(selection, initialModules, requiredModules, allModules) {
        ((initialModules.takeIf { it.isNotEmpty() } ?: allModules) + requiredModules)
            .takeIf { it.isNotEmpty() }
            ?: allModules.ifEmpty { requiredModules }
    }
    var selectedModules by remember(selection, effectiveInitialModules) { mutableStateOf(effectiveInitialModules) }
    var stripNativeLibs by remember(selection, initialStripNativeLibs) { mutableStateOf(initialStripNativeLibs) }
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
    )
    val abiModules = remember(selection) {
        selection.modules
            .filter { it.kind == SplitApkPreparer.SplitArchiveModuleKind.ABI }
            .map { it.name }
            .toSet()
    }
    val densityModules = remember(selection) {
        selection.modules
            .filter { it.kind == SplitApkPreparer.SplitArchiveModuleKind.DENSITY }
            .map { it.name }
            .toSet()
    }
    val languageModules = remember(selection) {
        selection.modules
            .filter { it.kind == SplitApkPreparer.SplitArchiveModuleKind.LANGUAGE }
            .map { it.name }
            .toSet()
    }
    val recommendedModules = remember(selection, allModules, requiredModules) {
        (selection.recommendedModules + requiredModules)
            .ifEmpty { requiredModules.ifEmpty { allModules } }
    }
    val trimmedLanguageModules = remember(selection, languageModules) {
        languageModules.filterTo(linkedSetOf()) { it in selection.languageTrimmedModules }
    }
    val trimmedDensityModules = remember(selection, densityModules) {
        densityModules.filterTo(linkedSetOf()) { it in selection.densityTrimmedModules }
    }
    val optionalLanguageModules = remember(languageModules, requiredModules) { languageModules - requiredModules }
    val optionalDensityModules = remember(densityModules, requiredModules) { densityModules - requiredModules }
    val optionalAbiModules = remember(abiModules, requiredModules) { abiModules - requiredModules }
    val trimmedOptionalLanguageModules = remember(trimmedLanguageModules, optionalLanguageModules) {
        trimmedLanguageModules intersect optionalLanguageModules
    }
    val trimmedOptionalDensityModules = remember(trimmedDensityModules, optionalDensityModules) {
        trimmedDensityModules intersect optionalDensityModules
    }
    val trimmedOptionalAbiModules = remember(selection, optionalAbiModules) {
        selection.abiTrimmedModules intersect optionalAbiModules
    }
    val languageCleanupAvailable = remember(optionalLanguageModules, trimmedOptionalLanguageModules) {
        optionalLanguageModules.isNotEmpty() && trimmedOptionalLanguageModules != optionalLanguageModules
    }
    val densityCleanupAvailable = remember(optionalDensityModules, trimmedOptionalDensityModules) {
        optionalDensityModules.isNotEmpty() && trimmedOptionalDensityModules != optionalDensityModules
    }
    val presetOptions = remember(
        allModules,
        requiredModules,
        recommendedModules
    ) {
        buildList {
            add(
                SplitMergePresetOption(
                    "all",
                    R.string.merge_split_apk_selection_preset_all,
                    allModules
                )
            )
            add(
                SplitMergePresetOption(
                    "none",
                    R.string.merge_split_apk_selection_preset_none,
                    requiredModules
                )
            )
            add(
                SplitMergePresetOption(
                    "recommended",
                    R.string.merge_split_apk_selection_preset_recommended,
                    recommendedModules
                )
            )
        }
    }

    fun matchingPresetKeys(
        modules: Set<String>,
        stripUnusedNativeLibs: Boolean
    ): Set<String> =
        presetOptions.asSequence()
            .filter { preset ->
                preset.modules == modules &&
                    when (preset.key) {
                        "all", "none" -> !stripUnusedNativeLibs
                        "recommended" -> !showStripNativeLibsOption || stripUnusedNativeLibs
                        else -> true
                    }
            }
            .map { preset -> preset.key }
            .toSet()

    fun inferPresetKey(
        modules: Set<String>,
        stripUnusedNativeLibs: Boolean
    ): String? {
        val matchingKeys = matchingPresetKeys(modules, stripUnusedNativeLibs)
        return when {
            modules == allModules && matchingKeys.contains("all") -> "all"
            modules == requiredModules && matchingKeys.contains("none") -> "none"
            matchingKeys.size == 1 -> matchingKeys.first()
            else -> null
        }
    }

    val rememberedInitialPresetKey = remember(
        initialPresetKey,
        initialStripNativeLibs,
        showStripNativeLibsOption,
        effectiveInitialModules,
        presetOptions
    ) {
        val recognizedInitialPresetKey = initialPresetKey.takeIf {
            it == "all" || it == "none" || it == "recommended"
        }
        when {
            initialPresetKey == "unselected" ->
                "unselected"
            recognizedInitialPresetKey != null ->
                recognizedInitialPresetKey.takeIf {
                    it in matchingPresetKeys(
                        effectiveInitialModules,
                        initialStripNativeLibs
                    )
                } ?: "unselected"
            else -> inferPresetKey(effectiveInitialModules, initialStripNativeLibs)
        }
    }
    var selectedPresetKey by remember(selection, rememberedInitialPresetKey) {
        mutableStateOf(rememberedInitialPresetKey)
    }
    var sortMode by remember(selection, initialSortMode) { mutableStateOf(initialSortMode) }
    var showSortMenu by rememberSaveable { mutableStateOf(false) }
    val sortedModules = remember(selection.modules, sortMode) { sortMode.sort(selection.modules) }
    val selectedModuleCount by remember(selectedModules, requiredModules) {
        derivedStateOf { (selectedModules + requiredModules).size }
    }
    fun isLanguageCleanupSelected(modules: Set<String>): Boolean =
        languageCleanupAvailable && ((modules + requiredModules) intersect optionalLanguageModules) ==
            trimmedOptionalLanguageModules

    fun isDensityCleanupSelected(modules: Set<String>): Boolean =
        densityCleanupAvailable && ((modules + requiredModules) intersect optionalDensityModules) ==
            trimmedOptionalDensityModules

    val nativeCleanupHasDistinctModuleSelection =
        optionalAbiModules.isNotEmpty() && trimmedOptionalAbiModules != optionalAbiModules

    fun nativeCleanupMatchesModules(modules: Set<String>): Boolean =
        optionalAbiModules.isNotEmpty() &&
            ((modules + requiredModules) intersect optionalAbiModules) == trimmedOptionalAbiModules

    fun reconcileNativeCleanupSelection(modules: Set<String>): Boolean = when {
        !showStripNativeLibsOption || optionalAbiModules.isEmpty() -> stripNativeLibs
        !nativeCleanupMatchesModules(modules) -> false
        nativeCleanupHasDistinctModuleSelection -> true
        else -> stripNativeLibs
    }

    val languageCleanupSelected by remember(
        selectedModules,
        requiredModules,
        optionalLanguageModules,
        trimmedOptionalLanguageModules,
        languageCleanupAvailable
    ) {
        derivedStateOf { isLanguageCleanupSelected(selectedModules) }
    }
    val densityCleanupSelected by remember(
        selectedModules,
        requiredModules,
        optionalDensityModules,
        trimmedOptionalDensityModules,
        densityCleanupAvailable
    ) {
        derivedStateOf { isDensityCleanupSelected(selectedModules) }
    }

    fun updateSelection(
        modules: Set<String>,
        stripUnusedNativeLibs: Boolean,
        preferredPresetKey: String? = null,
        inferPresetFromModules: Boolean = false
    ): Set<String> {
        val abiAdjustedModules = if (stripUnusedNativeLibs) {
            (modules - optionalAbiModules) + trimmedOptionalAbiModules
        } else {
            modules
        }
        val normalizedModules = (abiAdjustedModules + requiredModules)
            .takeIf { it.isNotEmpty() }
            ?: requiredModules.ifEmpty { allModules }
        selectedModules = normalizedModules
        stripNativeLibs = stripUnusedNativeLibs
        selectedPresetKey = when {
            preferredPresetKey != null -> preferredPresetKey
            inferPresetFromModules ->
                inferPresetKey(normalizedModules, stripUnusedNativeLibs)
            else -> selectedPresetKey
        }
        return normalizedModules
    }

    fun rememberCurrentFilterSelection(
        modules: Set<String>,
        stripUnusedNativeLibs: Boolean,
        presetKey: String = selectedPresetKey ?: "unselected"
    ) {
        onFilterSelectionChanged(
            presetKey,
            isLanguageCleanupSelected(modules),
            isDensityCleanupSelected(modules),
            stripUnusedNativeLibs
        )
    }

    FullscreenDialog(onDismissRequest = onDismissRequest) {
        AppScaffold(
            topBar = { scrollBehavior ->
                AppTopBar(
                    title = stringResource(R.string.merge_split_apk_selection_title),
                    scrollBehavior = scrollBehavior,
                    onBackClick = onDismissRequest,
                    actions = {
                        Box {
                            IconButton(onClick = { showSortMenu = true }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = stringResource(
                                        R.string.merge_split_apk_sort_title
                                    )
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SplitMergeModuleSortMode.values().forEach { option ->
                                    val selected = sortMode == option
                                    DropdownMenuItem(
                                        text = { Text(stringResource(option.labelRes)) },
                                        leadingIcon = {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.size(24.dp))
                                            }
                                        },
                                        onClick = {
                                            sortMode = option
                                            showSortMenu = false
                                            onSortModeChanged(option)
                                        }
                                    )
                                }
                            }
                        }
                    }
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.merge_split_apk_selection_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetOptions.forEach { preset ->
                            val selected = selectedPresetKey == preset.key
                            CheckedFilterChip(
                                selected = selected,
                                onClick = {
                                    if (preset.key == "recommended" && selected) {
                                        selectedPresetKey = "unselected"
                                        rememberCurrentFilterSelection(
                                            modules = selectedModules,
                                            stripUnusedNativeLibs = stripNativeLibs,
                                            presetKey = "unselected"
                                        )
                                    } else {
                                        val presetStripNativeLibs =
                                            preset.key == "recommended" &&
                                                showStripNativeLibsOption
                                        val normalizedModules = updateSelection(
                                            modules = preset.modules,
                                            stripUnusedNativeLibs = presetStripNativeLibs,
                                            preferredPresetKey = preset.key
                                        )
                                        rememberCurrentFilterSelection(
                                            modules = normalizedModules,
                                            stripUnusedNativeLibs = presetStripNativeLibs,
                                            presetKey = preset.key
                                        )
                                    }
                                },
                                colors = chipColors,
                                label = { Text(stringResource(preset.labelRes)) }
                            )
                        }
                        if (languageCleanupAvailable) {
                            CheckedFilterChip(
                                selected = languageCleanupSelected,
                                onClick = {
                                    val toggledLanguageCleanup = !languageCleanupSelected
                                    val nextModules = if (toggledLanguageCleanup) {
                                        (selectedModules - optionalLanguageModules) + trimmedOptionalLanguageModules
                                    } else {
                                        selectedModules + optionalLanguageModules
                                    }
                                    val normalizedModules = updateSelection(
                                        modules = nextModules,
                                        stripUnusedNativeLibs = stripNativeLibs,
                                        inferPresetFromModules = true
                                    )
                                    rememberCurrentFilterSelection(
                                        modules = normalizedModules,
                                        stripUnusedNativeLibs = stripNativeLibs
                                    )
                                },
                                colors = chipColors,
                                label = {
                                    Text(stringResource(R.string.merge_split_apk_selection_preset_languages))
                                }
                            )
                        }
                        if (densityCleanupAvailable) {
                            CheckedFilterChip(
                                selected = densityCleanupSelected,
                                onClick = {
                                    val toggledDensityCleanup = !densityCleanupSelected
                                    val nextModules = if (toggledDensityCleanup) {
                                        (selectedModules - optionalDensityModules) + trimmedOptionalDensityModules
                                    } else {
                                        selectedModules + optionalDensityModules
                                    }
                                    val normalizedModules = updateSelection(
                                        modules = nextModules,
                                        stripUnusedNativeLibs = stripNativeLibs,
                                        inferPresetFromModules = true
                                    )
                                    rememberCurrentFilterSelection(
                                        modules = normalizedModules,
                                        stripUnusedNativeLibs = stripNativeLibs
                                    )
                                },
                                colors = chipColors,
                                label = {
                                    Text(stringResource(R.string.merge_split_apk_selection_preset_densities))
                                }
                            )
                        }
                        if (showStripNativeLibsOption) {
                            CheckedFilterChip(
                                selected = stripNativeLibs,
                                onClick = {
                                    val toggledStripNativeLibs = !stripNativeLibs
                                    val nextModules = if (toggledStripNativeLibs) {
                                        selectedModules
                                    } else {
                                        selectedModules + optionalAbiModules
                                    }
                                    val normalizedModules = updateSelection(
                                        modules = nextModules,
                                        stripUnusedNativeLibs = toggledStripNativeLibs,
                                        inferPresetFromModules = true
                                    )
                                    rememberCurrentFilterSelection(
                                        modules = normalizedModules,
                                        stripUnusedNativeLibs = toggledStripNativeLibs
                                    )
                                },
                                colors = chipColors,
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.merge_split_apk_selection_strip_native_libs_title
                                        )
                                    )
                                }
                            )
                        }
                    }
                }
                ColumnWithScrollbar(
                    modifier = Modifier.weight(1f),
                    contentModifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    sortedModules.forEach { module ->
                        val required = requiredModules.contains(module.name)
                        SplitMergeModuleRow(
                            module = module,
                            checked = required || selectedModules.contains(module.name),
                            enabled = !required,
                            onCheckedChange = { checked ->
                                val updatedModules = selectedModules.toMutableSet().apply {
                                    if (checked) add(module.name) else remove(module.name)
                                }
                                val reconciledStripNativeLibs =
                                    reconcileNativeCleanupSelection(updatedModules)
                                val normalizedModules = updateSelection(
                                    modules = updatedModules,
                                    stripUnusedNativeLibs = reconciledStripNativeLibs,
                                    inferPresetFromModules = true
                                )
                                rememberCurrentFilterSelection(
                                    modules = normalizedModules,
                                    stripUnusedNativeLibs = reconciledStripNativeLibs
                                )
                            }
                        )
                    }
                }
                Surface(tonalElevation = 3.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismissRequest) {
                            Text(stringResource(R.string.cancel))
                        }
                        if (confirmTextRes != null) {
                            Spacer(modifier = Modifier.weight(1f))
                            FilledTonalButton(
                                onClick = {
                                    onConfirm(selectedModules + requiredModules, stripNativeLibs)
                                }
                            ) {
                                Text(
                                    if (confirmTextWithCountRes != null) {
                                        stringResource(
                                            confirmTextWithCountRes,
                                            selectedModuleCount
                                        )
                                    } else {
                                        stringResource(confirmTextRes)
                                    }
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                            HapticExtendedFloatingActionButton(
                                text = {
                                    Text(
                                        stringResource(
                                            R.string.merge_split_apk_selection_confirm_with_count,
                                            selectedModuleCount
                                        )
                                    )
                                },
                                icon = { Icon(Icons.Default.AutoFixHigh, null) },
                                onClick = {
                                    onConfirm(selectedModules + requiredModules, stripNativeLibs)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitMergeModuleRow(
    module: SplitApkPreparer.SplitArchiveModule,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { if (enabled) onCheckedChange(!checked) },
        shape = MaterialTheme.shapes.large.withClassicCorner(20.dp),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = if (enabled) onCheckedChange else null,
                    enabled = enabled
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val kindLabel = stringResource(module.kind.labelRes())
                Text(text = module.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = module.detail?.let { "$it • $kindLabel" } ?: kindLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@StringRes
private fun SplitApkPreparer.SplitArchiveModuleKind.labelRes(): Int = when (this) {
    SplitApkPreparer.SplitArchiveModuleKind.BASE -> R.string.merge_split_apk_module_kind_base
    SplitApkPreparer.SplitArchiveModuleKind.LANGUAGE -> R.string.merge_split_apk_module_kind_language
    SplitApkPreparer.SplitArchiveModuleKind.DENSITY -> R.string.merge_split_apk_module_kind_density
    SplitApkPreparer.SplitArchiveModuleKind.ABI -> R.string.merge_split_apk_module_kind_abi
    SplitApkPreparer.SplitArchiveModuleKind.FEATURE -> R.string.merge_split_apk_module_kind_feature
    SplitApkPreparer.SplitArchiveModuleKind.OTHER -> R.string.merge_split_apk_module_kind_other
}

