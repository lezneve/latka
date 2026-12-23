package app.universal.patch.manager.util

import android.content.Context
import android.widget.Toast

internal fun Context.showInstallProgressToast(message: CharSequence): Toast =
    Toast.makeText(this, message, Toast.LENGTH_SHORT).apply { show() }
