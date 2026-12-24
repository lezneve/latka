package app.universal.patch.manager.domain.installer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CompletableDeferred

class InstallerActivityProxyActivity : ComponentActivity() {
    private var requestId: String? = null
    private var resultDelivered = false

    private val launcher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result -> finishWithResult(result) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestId = intent.getStringExtra(EXTRA_REQUEST_ID)
        if (savedInstanceState != null) return

        val targetIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_TARGET_INTENT, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_TARGET_INTENT)
        }
        if (requestId == null || targetIntent == null ||
            requestId?.let(pendingResults::containsKey) != true
        ) {
            finishWithResult(ActivityResult(Activity.RESULT_CANCELED, null))
            return
        }

        runCatching {
            launcher.launch(
                Intent(targetIntent).apply {
                    removeFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }.onFailure { error ->
            // Failure to open the installer is not a dismissal by the user.
            finishWithResult(ActivityResult(Activity.RESULT_FIRST_USER,
                Intent().putExtra(PackageInstaller.EXTRA_STATUS_MESSAGE, error.message ?: error.javaClass.simpleName)))
        }
    }

    private fun finishWithResult(result: ActivityResult) {
        if (resultDelivered) return
        requestId?.let { pendingResults[it]?.result?.complete(result) }
        finishActivity()
    }

    private fun finishActivity() {
        if (resultDelivered) return
        resultDelivered = true
        requestId?.let(pendingResults::remove)
        super.finish()
    }

    override fun finish() {
        if (!resultDelivered && requestId != null) {
            finishWithResult(ActivityResult(Activity.RESULT_CANCELED, null))
            return
        }
        super.finish()
    }

    companion object {
        private const val EXTRA_REQUEST_ID =
            "app.universal.patch.manager.extra.INSTALLER_ACTIVITY_REQUEST_ID"
        private const val EXTRA_TARGET_INTENT =
            "app.universal.patch.manager.extra.INSTALLER_ACTIVITY_TARGET_INTENT"

        private class PendingResult {
            val result = CompletableDeferred<ActivityResult>()
        }

        private val pendingResults = ConcurrentHashMap<String, PendingResult>()

        suspend fun launch(
            context: Context,
            target: Intent,
            onLaunched: () -> Unit = {},
            onResultReceived: () -> Unit = {},
        ): ActivityResult {
            val requestId = UUID.randomUUID().toString()
            val pending = PendingResult()
            pendingResults[requestId] = pending
            try {
                context.startActivity(
                    Intent(context, InstallerActivityProxyActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        putExtra(EXTRA_REQUEST_ID, requestId)
                        putExtra(EXTRA_TARGET_INTENT, target)
                    }
                )
                onLaunched()
                val result = pending.result.await()
                onResultReceived()
                return result
            } catch (error: Throwable) {
                pendingResults.remove(requestId, pending)
                throw error
            }
        }
    }
}
