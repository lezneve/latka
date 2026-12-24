package app.universal.patch.manager.ui.component.patches

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.stringResource
import app.universal.patch.manager.R
import app.universal.patch.manager.domain.manager.PreferencesManager
import app.universal.patch.manager.ui.component.SafeguardDialog
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/** Warns before the first change and lets the user allow changes right here. */
@Composable
fun SelectionWarningDialog(
    onDismiss: () -> Unit
) {
    val prefs = koinInject<PreferencesManager>()
    val scope = rememberCoroutineScope()
    SafeguardDialog(
        onDismiss = onDismiss,
        title = R.string.warning,
        body = stringResource(R.string.patch_selection_safeguard_confirmation),
        confirmText = R.string.enable,
        onConfirm = {
            scope.launch {
                prefs.disableSelectionWarning.update(true)
                onDismiss()
            }
        }
    )
}
