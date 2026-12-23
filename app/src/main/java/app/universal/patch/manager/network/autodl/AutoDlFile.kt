package app.universal.patch.manager.network.autodl

import android.content.Context
import android.webkit.*
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.*

private const val MAX_BYTES = 2_147_483_648L
private const val MAX_REDIRECTS = 5

internal fun fileUrl(url: String, location: String? = null): URI {
    val uri = URI(url).let { if (location == null) it else it.resolve(location) }
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrEmpty() && uri.userInfo == null)
    return uri
}

internal fun fileStop(code: Int, mime: String?, challenge: Boolean): Reply? = when {
    code == 403 || code == 429 -> Reply.Refused(code)
    challenge -> Reply.Challenge(code)
    code != 200 -> throw IOException("Unexpected file response $code")
    mime.orEmpty().startsWith("text/", true) || mime.orEmpty().contains("html", true) -> Reply.Challenge(code)
    else -> null
}

private sealed interface Navigation {
    data class Redirect(val url: String) : Navigation
    data class Download(val url: String, val agent: String) : Navigation
    data class Stop(val reply: Reply) : Navigation
}

// Stop at each redirect so the next navigation can be paced and checked before it starts.
private suspend fun navigate(context: Context, url: String): Navigation = withContext(Dispatchers.Main.immediate) {
    val view = WebView(context)
    val result = CompletableDeferred<Navigation>()
    try {
        view.settings.apply {
            javaScriptEnabled = false
            allowFileAccess = false
            allowContentAccess = false
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_NO_CACHE
        }
        view.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.isForMainFrame) {
                    result.complete(if (request.isRedirect) Navigation.Redirect(request.url.toString())
                        else Navigation.Stop(Reply.Challenge(200)))
                }
                return true
            }

            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                if (request.isForMainFrame && request.url.scheme == "https") null
                else WebResourceResponse("text/plain", "utf-8", null)

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame)
                    result.completeExceptionally(IOException("File navigation failed ${error.errorCode}"))
            }

            override fun onReceivedHttpError(view: WebView, request: WebResourceRequest, response: WebResourceResponse) {
                if (!request.isForMainFrame) return
                val code = response.statusCode
                if (code == 403 || code == 429) result.complete(Navigation.Stop(Reply.Refused(code)))
                else if (response.responseHeaders?.get("cf-mitigated") == "challenge")
                    result.complete(Navigation.Stop(Reply.Challenge(code)))
                else result.completeExceptionally(IOException("File navigation HTTP $code"))
            }

            override fun onPageCommitVisible(view: WebView, url: String) {
                result.complete(Navigation.Stop(Reply.Challenge(200)))
            }
        }
        view.setDownloadListener { target, agent, _, mime, _ ->
            val stop = fileStop(200, mime, false)
            result.complete(if (stop == null) Navigation.Download(target, agent) else Navigation.Stop(stop))
        }
        view.loadUrl(fileUrl(url).toString())
        withTimeout(30_000L) { result.await() }
    } finally {
        result.cancel()
        view.stopLoading()
        view.destroy()
    }
}

internal suspend fun downloadFile(context: Context, url: String, file: File, progress: (Long, Long) -> Unit): Reply =
    withTimeout(600_000L) {
        var next = url
        repeat(MAX_REDIRECTS + 1) {
            when (val step = navigate(context, next)) {
                is Navigation.Stop -> return@withTimeout step.reply
                is Navigation.Redirect -> next = fileUrl(step.url).toString()
                is Navigation.Download -> {
                    delay(3000)
                    return@withTimeout streamFile(fileUrl(step.url), step.agent, file, progress)
                }
            }
            delay(3000)
        }
        throw IOException("Too many file redirects")
    }

private suspend fun streamFile(start: URI, agent: String, file: File, progress: (Long, Long) -> Unit): Reply =
    withContext(Dispatchers.IO) {
        var url = start
        repeat(MAX_REDIRECTS + 1) {
            val connection = url.toURL().openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.connectTimeout = 30_000
                connection.readTimeout = 30_000
                connection.useCaches = false
                connection.setRequestProperty("User-Agent", agent)
                val code = connection.responseCode
                val challenge = connection.getHeaderField("cf-mitigated") == "challenge"
                if (!challenge && code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")
                    if (location.isNullOrBlank()) throw IOException("Missing file location")
                    url = fileUrl(url.toString(), location)
                } else {
                    fileStop(code, connection.contentType, challenge)?.let { return@withContext it }
                    val total = connection.contentLengthLong.coerceAtLeast(0)
                    if (total > MAX_BYTES) throw IOException("Input too large")
                    connection.inputStream.use { input ->
                        file.outputStream().buffered().use { output ->
                            val buffer = ByteArray(64 * 1024)
                            var written = 0L
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                written += count
                                if (written > MAX_BYTES) throw IOException("Input too large")
                                output.write(buffer, 0, count)
                                progress(written, total)
                            }
                        }
                    }
                    return@withContext Reply.Saved
                }
            } finally {
                connection.disconnect()
            }
            delay(3000)
        }
        throw IOException("Too many file redirects")
    }
