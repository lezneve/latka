package app.universal.patch.manager.network.autodl

import android.content.Context
import android.webkit.JavascriptInterface
import android.webkit.WebView
import java.io.File
import java.io.IOException
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject

internal sealed interface Reply {
    data class Page(val html: String) : Reply
    data class Refused(val code: Int) : Reply
    data class Challenge(val code: Int, val length: Int = 0) : Reply
    data object Saved : Reply
}

internal class AutoDlSession(
    private val clock: () -> Long = { System.nanoTime() / 1_000_000 },
    private val pause: suspend (Long) -> Unit = { delay(it) },
    private val transport: suspend (String, File?, (Long, Long) -> Unit) -> Reply
) {
    private val lock = Mutex()
    private var next: Long? = null
    private val cache = mutableMapOf<Pair<String, String>, MirrorBuild>()

    suspend fun resolve(name: String, version: String, load: suspend () -> MirrorBuild): MirrorBuild =
        cache.getOrPut(name to version) { load() }

    suspend fun get(url: String, file: File? = null, progress: (Long, Long) -> Unit = { _, _ -> }) =
        lock.withLock {
            ApkMirrorRecipe.safe(url)
            next?.let { deadline -> (deadline - clock()).takeIf { it > 0 }?.let { pause(it) } }
            currentCoroutineContext().ensureActive()
            try {
                val reply = transport(url, file, progress)
                if (reply is Reply.Page && challenge.containsMatchIn(reply.html)) Reply.Challenge(200, reply.html.length) else reply
            } finally {
                next = clock() + 3000
            }
        }

    companion object {
        private val challenge = Regex(
            "cf-chl-|challenge-platform|just a moment\\.|verify you are human|captcha|access denied|attention required|enable javascript and cookies",
            RegexOption.IGNORE_CASE
        )
        private var shared: AutoDlSession? = null

        @Synchronized fun forApp(app: Context): AutoDlSession {
            val context = app.applicationContext
            return shared ?: AutoDlSession { url, file, progress ->
                if (file == null) webRequest(context, url) else downloadFile(context, url, file, progress)
            }.also { shared = it }
        }
    }
}

// Only local code executes. Site markup is data, never loaded into the frame.
// Manual redirects fail closed since WebView hides their destination from fetch.
private suspend fun webRequest(context: Context, url: String): Reply =
    withContext(Dispatchers.Main.immediate) {
        val view = WebView(context)
        val result = CompletableDeferred<Reply>()
        try {
            view.settings.apply {
                javaScriptEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                blockNetworkImage = true
            }
            view.addJavascriptInterface(object {
                @JavascriptInterface fun finish(code: Int, text: String) {
                    when (code) {
                        -1 -> result.completeExceptionally(IOException("WebView request failed"))
                        -2 -> result.complete(Reply.Challenge(text.toInt()))
                        200 -> result.complete(Reply.Page(text))
                        else -> result.complete(Reply.Refused(code))
                    }
                }
            }, "sink")
            val encoded = JSONObject.quote(url).replace("<", "\\u003c")
            view.loadDataWithBaseURL(ApkMirrorRecipe.site + "/", """
                <!doctype html><meta http-equiv="Content-Security-Policy"
                    content="default-src 'none'; script-src 'unsafe-inline'; connect-src 'self' https://*.apkmirror.com">
                <script>
                (async () => {
                    const r = await fetch($encoded, {redirect:'manual', cache:'no-store'});
                    if (r.status === 403 || r.status === 429) return sink.finish(r.status,'');
                    if (r.headers.get('cf-mitigated') === 'challenge') return sink.finish(-2,String(r.status));
                    if (r.status !== 200) return sink.finish(r.status || 0,'');
                    const reader = r.body.getReader();
                    const decoder = new TextDecoder();
                    let html = '';
                    for (;;) {
                        const {value, done} = await reader.read();
                        if (done) break;
                        html += decoder.decode(value, {stream:true});
                        if (html.length > 4194304) throw Error();
                    }
                    sink.finish(200,html);
                })().catch(() => sink.finish(-1,''));
                </script>
            """.trimIndent(), "text/html", "UTF-8", null)
            withTimeout(30_000L) { result.await() }
        } finally {
            result.cancel()
            view.stopLoading()
            view.destroy()
        }
    }
