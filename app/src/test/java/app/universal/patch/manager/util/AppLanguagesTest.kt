package app.universal.patch.manager.util

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppLanguagesTest {
    @Test
    fun `saved language is pending until its locale is active`() {
        assertFalse(isAppLanguageApplied("uk", "en"))
        assertFalse(isAppLanguageApplied("uk", ""))
        assertTrue(isAppLanguageApplied("uk", "uk-UA"))
        assertFalse(isAppLanguageApplied("system", "ru"))
        assertTrue(isAppLanguageApplied("system", ""))
        assertEquals("system", resolveAppLanguageCode(" "))
    }

    @Test
    fun `picker contains only supported languages and the system option`() {
        assertEquals(listOf("system", "en", "uk"), appLanguageOptions.map { it.code })
        appLanguageOptions.forEach { assertEquals(it.code, resolveAppLanguageCode(it.code)) }
    }

    @Test
    fun `regional tags resolve and removed preferences fall back to English`() {
        assertEquals("en", resolveAppLanguageCode("en-GB"))
        assertEquals("uk", resolveAppLanguageCode("uk_UA"))
        for (code in listOf("ru", "ru-RU", "it", "it-IT", "in", "id", "zh-CN", "pt-BR", "unknown")) {
            assertEquals("en", resolveAppLanguageCode(code))
            assertTrue(isAppLanguageApplied(code, "en"))
            assertFalse(isAppLanguageApplied(code, code))
        }
    }

    @Test
    fun `every nonempty translation locale appears in the picker`() {
        val resources = File("src/main/res").takeIf { it.isDirectory } ?: File("app/src/main/res")
        assertTrue(resources.isDirectory, "Cannot find app resources")
        val listedTags = appLanguageOptions.filterNot { it.code == "system" }
            .map { Locale.forLanguageTag(it.code).toLanguageTag().lowercase(Locale.ROOT) }
        val localeDirectory = Regex("values-([a-z]{2,3})(?:-r([A-Z]{2}))?")
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        val translatedTags = resources.listFiles().orEmpty().mapNotNull { directory ->
            val match = localeDirectory.matchEntire(directory.name) ?: return@mapNotNull null
            val strings = File(directory, "strings.xml")
            if (!strings.isFile) return@mapNotNull null
            val document = parser.parse(strings)
            if (document.getElementsByTagName("string").length == 0) return@mapNotNull null
            val language = match.groupValues[1]
            val region = match.groupValues[2]
            Locale.forLanguageTag(if (region.isEmpty()) language else "$language-$region")
                .toLanguageTag().lowercase(Locale.ROOT)
        }
        assertTrue(translatedTags.isNotEmpty())
        translatedTags.forEach { tag ->
            assertTrue(
                tag in listedTags || tag.substringBefore('-') in listedTags,
                "Missing picker language for translated locale $tag"
            )
        }
    }
}
