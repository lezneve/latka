package app.universal.patch.manager.ui.component.patcher

import android.content.Context
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.universal.patch.manager.R
import app.universal.patch.manager.ui.component.FlatDivider
import app.universal.patch.manager.ui.component.FlatNoticeRow

/** A guess with room to spare for a large app, not a measured requirement. */
private const val LOW_STORAGE_BYTES = 1L shl 30

/** What would make the run or the patched app fail, said before the user starts it. */
@Composable
fun PreflightNotices(needsMicroG: Boolean) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    // Both can change while the user is away, so look again on return.
    var resumes by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumes++
        onPauseOrDispose { }
    }
    val freeBytes = remember(resumes) { StatFs(context.filesDir.path).availableBytes }
    val microGMissing = remember(resumes, needsMicroG) {
        needsMicroG && !context.isInstalled(DEFAULT_MICROG_PACKAGE)
    }

    if (freeBytes < LOW_STORAGE_BYTES) {
        FlatNoticeRow(
            icon = Icons.Outlined.WarningAmber,
            text = stringResource(R.string.preflight_low_storage, Formatter.formatShortFileSize(context, freeBytes)),
            isWarning = true
        )
        FlatDivider()
    }
    if (microGMissing) {
        FlatNoticeRow(
            icon = Icons.Outlined.WarningAmber,
            text = stringResource(R.string.preflight_microg),
            isWarning = true,
            onClick = { uriHandler.openUri(MICROG_DOWNLOAD_URL) }
        )
        FlatDivider()
    }
}

internal fun Context.isInstalled(packageName: String): Boolean =
    runCatching { packageManager.getPackageInfo(packageName, 0) }.isSuccess
