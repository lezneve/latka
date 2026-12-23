package app.universal.patch.manager.network.autodl

import kotlin.test.*
import kotlinx.coroutines.runBlocking

// Hand-made examples only. APKMirror refused automated access. No recorded pages.
class ApkMirrorRecipeTest {
    private val recipe = ApkMirrorRecipe
    private val device = Device(listOf("arm64-v8a", "armeabi-v7a"), 33, 420)
    private fun row(id: String, fields: String) =
        """<div class="table-row"><a href="/apk/a/b/$id-android-apk-download/">1.2</a>$fields</div>"""

    private val youtube = "com.google.android.youtube"
    private fun result(path: String, title: String = path) = """
        <div class="appRow"><div class="table-row">
          <h5 title="$title" class="appRowTitle wrapText">
            <a class="fontBlack" href="/apk/$path/">$title</a>
          </h5>
        </div></div>
    """
    private fun play(id: String) =
        """<a title="View on Play Store" href="https://play.google.com/store/apps/details?hl=en&amp;id=$id">Play</a>"""

    @Test fun youtubeFirstAndListingReused() = runBlocking {
        val html = "<a href='/apk/ad/youtube/'>ad</a>" +
            result("yuliskov/youtube-for-android-tv", "ATV Smart YouTube TV Bridge") +
            result("ogmods/ogyoutube-3", "OGYouTube") + result("google-inc/youtube", "YouTube")
        val expected = "${recipe.site}/apk/google-inc/youtube/"
        val requests = mutableListOf<String>()
        val match = recipe.app(html, youtube, null) { requests.add(it); play(youtube) }
        assertEquals(listOf(expected), requests)
        assertEquals(expected to play(youtube), match)
        assertTrue(recipe.releaseSearch(expected, "21.35.448").endsWith("s=youtube+21.35.448"))
    }

    @Test fun labelThenPageOrderWithExactPlayId() = runBlocking {
        val html = result("a/missing") + result("b/right") + result("c/wrong", "YouTube")
        val requests = mutableListOf<String>()
        val match = recipe.app(html, youtube, "YouTube") {
            requests.add(it)
            when (requests.size) {
                1 -> play("$youtube.tv")
                2 -> "<p>No Play link</p>"
                else -> play(youtube)
            }
        }
        assertEquals(listOf("c/wrong/", "a/missing/", "b/right/"), requests.map { it.substringAfter("/apk/") })
        assertEquals(requests.last(), match?.first)
    }

    @Test fun fourDistinctPagesAndStopOnFailure() = runBlocking {
        val html = result("a/1") + (1..5).joinToString("") { result("a/$it") }
        val requests = mutableListOf<String>()
        assertNull(recipe.app(html, youtube, null) { requests.add(it); "" })
        assertEquals((1..4).map { "${recipe.site}/apk/a/$it/" }, requests)
        requests.clear()
        assertFailsWith<IllegalStateException> {
            recipe.app(html, youtube, null) { requests.add(it); error("refused") }
        }
        assertEquals(1, requests.size)
    }

    @Test fun ignoreDownloadOutsideTable() {
        val html = """<div class="table-row">APK universal Android 10+ nodpi</div></table>""" +
            """<a href="/apk/a/b/other-android-apk-download/">other</a>"""
        assertNull(recipe.choose(html, device))
    }

    @Test fun exactRelease() {
        val app = "${recipe.site}/apk/a/b/"
        val list = "<a href='/apk/a/b/b-11-2-release/'><a href='/apk/a/b/b-1-2-release/'>"
        assertEquals(app + "b-1-2-release/", recipe.release(list, app, "1.2"))
        assertNull(recipe.release(list, app, "2.1"))
    }

    @Test fun compatibleApkFirst() {
        val html = row("bundle", "BUNDLE arm64-v8a Android 8.0+ nodpi") +
            row("apk", "APK armeabi-v7a Android 10+ 320-480dpi 30 MB")
        assertEquals("30 MB", recipe.choose(html, device)?.size)
        assertTrue(recipe.choose(html, device.copy(dpi = 560))!!.bundle)
    }

    @Test fun incompatible() {
        assertNull(recipe.choose(row("a", "APK x86 Android 8+ nodpi") +
            row("b", "APK universal Android 15+ nodpi"), device))
    }

    @Test fun fileLinks() {
        val base = recipe.site
        assertNull(recipe.download("<a href='https://evil.test/download/?key=a'>", base))
        assertEquals("$base/download/?key=a&b=c", recipe.download("<a href='/download/?key=a&amp;b=c'>", base))
    }

    @Test fun fragmentLinkIsNotTheFile() {
        val base = "${recipe.site}/apk/a/b/c/download/?key=a"
        val html = "<a href='#'></a><a href='/wp-content/themes/APKMirror/download.php?id=1&amp;key=b'>"
        assertEquals("${recipe.site}/wp-content/themes/APKMirror/download.php?id=1&key=b", recipe.download(html, base))
        assertNull(recipe.download("<a href='#'>", base))
    }
}
