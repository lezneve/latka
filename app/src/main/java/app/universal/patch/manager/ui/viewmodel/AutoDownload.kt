package app.universal.patch.manager.ui.viewmodel

import app.universal.patch.manager.util.PM
import app.universal.patch.manager.domain.repository.verifyOriginal
import android.os.Build
import android.util.Log
import app.universal.patch.manager.R
import androidx.compose.runtime.*
import app.universal.patch.manager.domain.repository.AutoApk
import app.universal.patch.manager.network.autodl.*
import app.universal.patch.manager.ui.model.SelectedApp
import java.io.File
import kotlinx.coroutines.*

internal enum class MirrorStep(val label: Int) {
    AppSearch(R.string.auto_step_0),
    AppPage(R.string.auto_step_1),
    Release(R.string.auto_step_2),
    ReleaseSearch(R.string.auto_step_3),
    Variants(R.string.auto_step_4),
    DownloadPage(R.string.auto_step_5),
    File(R.string.auto_step_6),
    Verification(R.string.auto_step_7)
}

internal enum class AutoStage { Resolving, Downloading, Verifying, Confirm, Ready, Submitting, Refused, Failed }

internal data class AutoState(
    val target: AutoApk,
    val stage: AutoStage,
    val url: String = ApkMirrorRecipe.search(target.name),
    val bytes: Long = 0,
    val total: Long = 0,
    val step: MirrorStep = MirrorStep.AppSearch,
    val signer: String? = null
)

internal class AutoDownload(
    private val pm: PM,
    private val dir: File,
    private val scope: CoroutineScope,
    private val accept: (SelectedApp.Local) -> Unit
) {
    var state by mutableStateOf<AutoState?>(null)
        private set
    private val app get() = pm.application
    private val session get() = AutoDlSession.forApp(app)
    private var job: Job? = null
    private var confirmation: CompletableDeferred<Unit>? = null

    fun cancel() {
        job?.cancel()
        confirmation = null
        state = null
    }

    fun submitting(submission: Job) {
        if (state?.stage != AutoStage.Ready) return
        state = state?.copy(stage = AutoStage.Submitting)
        job = submission
        submission.invokeOnCompletion {
            scope.launch { if (job === submission) state = null }
        }
    }

    fun confirm() { confirmation?.complete(Unit) }

    private class Stop : Exception()

    private class Trace {
        var page: String? = null
        var reply = "pending"
    }

    private suspend fun capture(html: String?) = withContext(Dispatchers.IO) {
        runCatching {
            app.externalCacheDir?.let {
                val file = File(it, "autodl-failed.html")
                if (html == null) file.delete() else file.writeText(html)
            }
        }.onFailure { Log.w("latka-autodl", "Failed to update diagnostic file", it) }
        Unit
    }

    fun start(target: AutoApk) {
        if (state != null) return
        state = AutoState(target, AutoStage.Resolving)
        job = scope.launch {
            val trace = Trace()
            try {
                trace.resolve(target)
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                val failed = state ?: return@launch
                Log.w("latka-autodl", "${failed.step} ${failed.url} ${trace.reply}", e)
                trace.page?.let { capture(it) }
                state = state?.copy(stage = if (e is Stop) AutoStage.Refused else AutoStage.Failed)
            }
        }
    }

    private suspend fun Trace.request(step: MirrorStep, url: String, file: File? = null): String? {
        page = null
        reply = "no response"
        state = state?.copy(url = url, step = step)
        val owner = currentCoroutineContext().job
        var lastUpdate = -1L
        val reply = session.get(url, file) { bytes, total ->
            val update = bytes / 100_000
            if (update != lastUpdate || bytes == total) {
                lastUpdate = update
                scope.launch {
                    if (owner.isActive && state?.stage == AutoStage.Downloading)
                        state = state?.copy(bytes = bytes, total = total)
                }
            }
        }
        this.reply = when (reply) {
            is Reply.Page -> "Page HTTP 200 length=${reply.html.length}"
            is Reply.Refused -> "Refused HTTP ${reply.code}"
            Reply.Saved -> "Saved HTTP 200"
            is Reply.Challenge -> "Challenge HTTP ${reply.code} length=${reply.length}"
        }
        Log.w("latka-autodl", "$step $url ${this.reply}")
        page = (reply as? Reply.Page)?.html
        return when (reply) {
            is Reply.Page -> reply.html
            Reply.Saved -> null
            else -> throw Stop()
        }
    }

    private suspend fun Trace.resolve(target: AutoApk) {
        val name = target.name
        val version = requireNotNull(target.version)
        val build = session.resolve(name, version) {
            with(ApkMirrorRecipe) {
                val results = request(MirrorStep.AppSearch, search(name))!!
                val label = withContext(Dispatchers.IO) {
                    runCatching { with(pm) { getPackageInfo(name)?.label() } }.getOrNull()
                }
                val (base, listing) = requireNotNull(app(results, name, label) { url ->
                    request(MirrorStep.AppPage, url)!!
                })
                state = state?.copy(step = MirrorStep.Release)
                val release = release(listing, base, version)
                    ?: requireNotNull(release(request(MirrorStep.ReleaseSearch, releaseSearch(base, version))!!, base, version))
                val device = Device(Build.SUPPORTED_ABIS.toList(), Build.VERSION.SDK_INT,
                    this@AutoDownload.app.resources.displayMetrics.densityDpi)
                val variant = requireNotNull(choose(request(MirrorStep.Variants, release)!!, device))
                val page = request(MirrorStep.DownloadPage, variant.url)!!
                variant.copy(url = requireNotNull(download(page, variant.url)), size = variant.size ?: size(page))
            }
        }
        page = null
        reply = "no response"
        state = AutoState(target, AutoStage.Downloading, build.url, step = MirrorStep.File)
        val file = File.createTempFile("original-", if (build.bundle) ".apkm" else ".apk", dir)
        var retained = false
        try {
            val link = if (ApkMirrorRecipe.isFileLink(build.url)) build.url else {
                val landing = request(MirrorStep.DownloadPage, build.url)!!
                requireNotNull(ApkMirrorRecipe.download(landing, build.url)).also {
                    require(ApkMirrorRecipe.isFileLink(it))
                }
            }
            require(request(MirrorStep.File, link, file) == null)
            state = state?.copy(stage = AutoStage.Verifying, step = MirrorStep.Verification)
            val verified = verifyOriginal(pm, file, target)
            if (verified.confirm != null) {
                val gate = CompletableDeferred<Unit>()
                confirmation = gate
                state = state?.copy(stage = AutoStage.Confirm, signer = verified.confirm)
                gate.await()
            }
            currentCoroutineContext().ensureActive()
            capture(null)
            accept(verified.local)
            retained = true
            state = state?.copy(stage = AutoStage.Ready)
        } finally {
            if (!retained) file.delete()
        }
    }
}
