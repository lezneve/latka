package app.universal.patch.manager.network.autodl

import java.io.IOException
import kotlinx.coroutines.*
import kotlin.test.*

class AutoDlSessionTest {
    private val url = ApkMirrorRecipe.site
    @Test fun fileDestinations() {
        val cdn = "https://cdn.example/file.apk?token=a%2Fb"
        assertEquals(cdn, fileUrl(cdn).toString())
        assertEquals(cdn, fileUrl(url, "//cdn.example/file.apk?token=a%2Fb").toString())
        assertEquals("https://cdn.example/next", fileUrl(cdn, "next").toString())
        for (bad in listOf("http://cdn.example/file", "file:///data", "https://user@cdn.example/file")) {
            assertFailsWith<IllegalArgumentException> { fileUrl(bad) }
            assertFailsWith<IllegalArgumentException> { fileUrl(cdn, bad) }
        }
    }

    @Test fun fileResponses() {
        assertNull(fileStop(200, "application/octet-stream", false))
        assertEquals(Reply.Challenge(200), fileStop(200, "text/html; charset=utf-8", false))
        assertEquals(Reply.Challenge(503), fileStop(503, null, true))
        for (code in listOf(403, 429)) assertEquals(Reply.Refused(code), fileStop(code, null, false))
        for (code in listOf(0, 304, 500)) assertFailsWith<IOException> { fileStop(code, null, false) }
    }

    @Test fun refusalAndDelay() = runBlocking {
        var now = 0L
        val calls = mutableListOf<Long>()
        val session = AutoDlSession({ now }, { now += it }) { _, _, _ ->
            calls.add(now)
            Reply.Refused(429)
        }
        assertEquals(Reply.Refused(429), session.get(url))
        assertEquals(listOf(0L), calls)
        session.get(url)
        assertEquals(listOf(0L, 3000L), calls)
    }

    @Test fun challenge() = runBlocking {
        val session = AutoDlSession { _, _, _ -> Reply.Page("<title>Just a moment...</title>") }
        assertEquals(Reply.Challenge(200, "<title>Just a moment...</title>".length), session.get(url))
    }

    @Test fun offline() = runBlocking {
        var calls = 0
        val session = AutoDlSession { _, _, _ -> calls++; throw IOException() }
        assertFailsWith<IOException> { session.get(url) }
        assertEquals(1, calls)
    }

    @Test fun cacheIsScopedToPackageAndVersion() = runBlocking {
        var calls = 0
        val session = AutoDlSession { _, _, _ -> error("unexpected transport") }
        suspend fun lookup(name: String, version: String) = session.resolve(name, version) {
            calls++
            MirrorBuild(url, "apk", false, null)
        }
        lookup("a", "1")
        lookup("a", "1")
        lookup("b", "1")
        lookup("a", "2")
        assertEquals(3, calls)
    }

    @Test fun cancel() = runBlocking {
        val session = AutoDlSession { _, _, _ -> awaitCancellation() }
        val job = launch(start = CoroutineStart.UNDISPATCHED) { session.get(url) }
        job.cancelAndJoin()
        assertTrue(job.isCancelled)
    }
}
