package app.universal.patch.manager.ui.component.patcher

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.universal.patch.manager.R
import app.universal.patch.manager.util.requiredMicroG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal const val MICROG_DOWNLOAD_URL = "https://github.com/MorpheApp/MicroG-RE/releases/latest"
/** The package the GmsCore support patches point at unless the user changes it. */
internal const val DEFAULT_MICROG_PACKAGE = "app.revanced.android.gms"

/** Shown after a successful run when the patched app needs MicroG and the device has none. */
@Composable
fun MicroGNotice(patchedApk: File) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    // Checked again on every return to the screen, so the card goes away once MicroG is installed.
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    val missing by produceState(false, patchedApk, resumes) {
        value = withContext(Dispatchers.IO) { context.isMicroGMissing(patchedApk) }
    }
    if (!missing) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.microg_missing_title),
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.microg_missing_description),
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = { uriHandler.openUri(MICROG_DOWNLOAD_URL) },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.microg_download))
            }
        }
    }
}

private fun Context.isMicroGMissing(apk: File): Boolean {
    val metaData = runCatching {
        packageManager.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_META_DATA)
    }.getOrNull()?.applicationInfo?.metaData ?: return false
    val required = requiredMicroG(metaData.keySet().associateWith { metaData.getString(it) })
        ?: return false
    return !isInstalled(required)
}
