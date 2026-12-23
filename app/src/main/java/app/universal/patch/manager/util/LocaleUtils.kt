package app.universal.patch.manager.util

import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import app.universal.patch.manager.R
import java.util.Locale

data class AppLanguageOption(val code: String, @StringRes val labelRes: Int)

val appLanguageOptions = listOf(
    AppLanguageOption("system", R.string.language_option_system),
    AppLanguageOption("en", R.string.language_option_english),
    AppLanguageOption("uk", R.string.language_option_ukrainian),
)

private fun normalizeTag(tag: String): String =
    tag.trim()
        .replace('_', '-')
        .lowercase(Locale.ROOT)

fun resolveAppLanguageCode(preference: String): String {
    val tag = normalizeTag(preference)
    if (tag.isBlank() || tag == "system") return "system"
    return if (tag.substringBefore('-') == "uk") "uk" else "en"
}

fun isAppLanguageApplied(
    code: String,
    appliedLanguageTags: String = AppCompatDelegate.getApplicationLocales().toLanguageTags()
): Boolean {
    val normalized = resolveAppLanguageCode(code)
    if (normalized == "system") {
        return appliedLanguageTags.isBlank()
    }
    val appliedTag = appliedLanguageTags.substringBefore(',').takeIf { it.isNotBlank() }
        ?: return false
    return normalized == Locale.forLanguageTag(appliedTag).language
}

fun applyAppLanguage(code: String) {
    val normalized = resolveAppLanguageCode(code)

    if (normalized == "system") {
        // Reset to follow the device (AppCompat will use system locales if we set an empty list).
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        LocaleListCompat.getAdjustedDefault().get(0)?.let { Locale.setDefault(it) }
        return
    }

    val localeList = LocaleListCompat.forLanguageTags(normalized)
    localeList.get(0)?.let { Locale.setDefault(it) }
    AppCompatDelegate.setApplicationLocales(localeList)
}
