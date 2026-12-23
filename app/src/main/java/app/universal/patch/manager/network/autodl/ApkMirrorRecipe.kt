package app.universal.patch.manager.network.autodl

import java.net.URI
import java.net.URLEncoder

internal data class MirrorBuild(val url: String, val label: String, val bundle: Boolean, val size: String?)
internal data class Device(val abis: List<String>, val sdk: Int, val dpi: Int)

internal object ApkMirrorRecipe {
    const val site = "https://www.apkmirror.com"
    fun search(query: String) = "$site/?post_type=app_release&searchtype=app&s=" + URLEncoder.encode(query, "UTF-8")

    fun releaseSearch(app: String, version: String): String {
        val slug = app.trimEnd('/').substringAfterLast('/').replace('-', ' ')
        return "$site/?post_type=app_release&searchtype=apk&s=" + URLEncoder.encode("$slug $version", "UTF-8")
    }

    fun safe(url: String): String {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.userInfo == null && uri.port == -1 &&
            (uri.host == "apkmirror.com" || uri.host?.endsWith(".apkmirror.com") == true))
        return url
    }

    private val href = Regex("""<a\b[^>]*?\shref\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val row = Regex("""<div\b[^>]*class=["'][^"']*\btable-row\b[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val bytes = Regex("""\b\d+(?:[.,]\d+)?\s*(?:MB|GB|KB)\b""", RegexOption.IGNORE_CASE)
    private fun plain(html: String) = html.replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ")
        .replace(Regex("""\s+"""), " ").trim()
    private fun links(html: String, base: String = site) = href.findAll(html).mapNotNull {
        runCatching { safe(URI(base).resolve(it.groupValues[1].replace("&amp;", "&")).toString()) }.getOrNull()
    }

    private val appRow = Regex("""<div\b[^>]*\sclass=["'][^"']*\bappRow\b[^"']*["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val heading = Regex("""(?is)<h5\b[^>]*\sclass=["'][^"']*\bappRowTitle\b[^"']*["'][^>]*>(.*?)</h5>""")
    private val appUrl = Regex("""https://www\.apkmirror\.com/apk/[\w-]+/[\w-]+/""")

    private fun playPackage(html: String): String? {
        val details = "https://play.google.com/store/apps/details?"
        val link = href.findAll(html).map { it.groupValues[1] }.firstOrNull { it.startsWith(details) }
            ?: return null
        return link.removePrefix(details).substringBefore('#').replace("&amp;", "&").split('&')
            .singleOrNull { it.startsWith("id=") }?.removePrefix("id=")
    }

    suspend fun app(html: String, name: String, label: String?, load: suspend (String) -> String): Pair<String, String>? {
        val slug = name.substringAfterLast('.')
        val candidates = appRow.split(html).drop(1).mapNotNull { block ->
            val title = heading.find(block)?.groupValues?.get(1) ?: return@mapNotNull null
            val url = links(title).firstOrNull { appUrl.matches(it) } ?: return@mapNotNull null
            val preferred = url.endsWith("/$slug/", ignoreCase = true) || plain(title).equals(label, ignoreCase = true)
            url to preferred
        }.sortedByDescending { it.second }.distinctBy { it.first }

        for ((url, _) in candidates.take(4)) {
            val page = load(url)
            if (playPackage(page) == name) return url to page
        }
        return null
    }

    fun release(html: String, app: String, version: String): String? {
        val slug = version.lowercase().replace(Regex("[^a-z0-9]+"), "-")
        return links(html).firstOrNull {
            it.startsWith(app) && it.substringBefore('?').trimEnd('/').endsWith("-$slug-release")
        }
    }

    fun choose(html: String, device: Device): MirrorBuild? =
        row.split(html).drop(1).mapNotNull { block ->
            val variant = block.substringBefore("</table>").take(12000)
            val url = links(variant).firstOrNull { "-android-apk-download/" in it } ?: return@mapNotNull null
            val text = plain(variant)
            val sdk = Regex("""API\s*(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
                ?: Regex("""Android\s+(\d+)(?:\.(\d+))?""").find(text)?.let {
                    val major = it.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                    when (major) {
                        5 -> 21
                        6 -> 23
                        7 -> 24
                        8 -> 26
                        in 9..16 -> major + 19
                        else -> return@mapNotNull null
                    } + if (it.groupValues[2] == "1") 1 else 0
                } ?: return@mapNotNull null
            if (sdk > device.sdk) return@mapNotNull null
            val abi = device.abis.indexOfFirst { it in text.split(Regex("""[^\w-]+""")) }
            if (abi < 0 && !text.contains("universal", true)) return@mapNotNull null
            val density = Regex("""(\d+)(?:\s*-\s*(\d+))?\s*dpi""").find(text)
            if (density != null) {
                val low = density.groupValues[1].toIntOrNull() ?: return@mapNotNull null
                if (device.dpi !in low..(density.groupValues[2].toIntOrNull() ?: low)) return@mapNotNull null
            } else if (!text.contains("nodpi", true)) return@mapNotNull null
            val bundle = Regex("""\b(BUNDLE|APKM)\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)
            if (!bundle && !Regex("""\bAPK\b""").containsMatchIn(text)) return@mapNotNull null
            MirrorBuild(url, text.take(140), bundle, bytes.find(text)?.value) to
                (if (abi < 0) Int.MAX_VALUE else abi)
        }.minWithOrNull(compareBy({ it.first.bundle }, { it.second }))?.first

    fun size(html: String) = bytes.find(plain(html))?.value
    fun isFileLink(url: String) = URI(url).path == "/wp-content/themes/APKMirror/download.php"

    fun download(html: String, base: String): String? {
        // href="#" resolves to the current page, which already contains /download/ and key=.
        val current = base.substringBefore('#')
        val found = links(html, base).filter { it.substringBefore('#') != current }.toList()
        return found.firstOrNull(::isFileLink)
            ?: found.firstOrNull { "/download/" in it && "key=" in it }
    }
}
