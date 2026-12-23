package app.universal.patch.manager.ui.screen

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import app.universal.patch.manager.ui.component.AppIcon
import app.universal.patch.manager.ui.component.PrimaryActionButton
import app.universal.patch.manager.ui.component.SecondaryActionButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.viewmodel.AutoStage
import app.universal.patch.manager.ui.viewmodel.AutoDownload
import app.universal.patch.manager.ui.component.AppTopBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AutoDownloadScreen(
    download: AutoDownload, file: () -> Unit
) {
    val state = download.state ?: return
    val cancel = download::cancel
    val context = LocalContext.current
    BackHandler(onBack = cancel)
    Scaffold(topBar = { AppTopBar(title = stringResource(R.string.patcher), onBackClick = cancel) }) { insets ->
        Column(
            Modifier.padding(insets).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AppIcon(
                        packageInfo = null,
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        packageName = state.target.name
                    )
                    Text(state.target.name, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    Text(
                        "APKMirror · ${state.target.version}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            when (state.stage) {
                AutoStage.Confirm -> {
                    Text(stringResource(R.string.auto_signer), textAlign = TextAlign.Center)
                    Text(
                        requireNotNull(state.signer),
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center
                    )
                    PrimaryActionButton(stringResource(R.string.confirm), download::confirm)
                }
                AutoStage.Refused, AutoStage.Failed -> {
                    Text(
                        stringResource(state.step.label),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        stringResource(if (state.stage == AutoStage.Refused) R.string.auto_stop else R.string.auto_error),
                        textAlign = TextAlign.Center
                    )
                    PrimaryActionButton(stringResource(R.string.auto_file), file)
                    SecondaryActionButton(
                        stringResource(R.string.auto_browser),
                        { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(state.url))) } }
                    )
                }
                else -> {
                    val measured = state.stage == AutoStage.Downloading && state.total > 0
                    if (!measured) LoadingIndicator(Modifier.size(96.dp))
                    Text(
                        stringResource(when (state.stage) {
                            AutoStage.Resolving -> R.string.auto_resolving
                            AutoStage.Downloading -> R.string.auto_downloading
                            AutoStage.Ready, AutoStage.Submitting -> R.string.preparing_to_patch
                            else -> R.string.auto_verifying
                        }),
                        style = MaterialTheme.typography.titleLarge,
                        textAlign = TextAlign.Center
                    )
                    if (measured) {
                        LinearWavyProgressIndicator(
                            progress = { (state.bytes.toFloat() / state.total).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(stringResource(R.string.auto_progress, state.bytes / 1e6, state.total / 1e6))
                    } else if (state.stage == AutoStage.Downloading) {
                        Text(stringResource(R.string.auto_received, state.bytes / 1e6))
                    }
                }
            }
            TextButton(cancel) { Text(stringResource(R.string.cancel)) }
        }
    }
}
