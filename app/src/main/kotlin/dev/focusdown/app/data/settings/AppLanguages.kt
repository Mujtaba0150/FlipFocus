package dev.focusdown.app.data.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/** A language the app can be switched to. [nativeName] is shown as-is, in its own script. */
data class AppLanguage(val tag: String, val nativeName: String)

/**
 * Per-app language, stored by AppCompat rather than our own settings: on Android 13+ it's the
 * same value as the system's Settings → Apps → Language page; on older versions AppCompat
 * persists it itself (see the AppLocalesMetadataHolderService entry in the manifest).
 *
 * Adding a language: add it to [supported], to res/xml/locales_config.xml, and add a
 * res/values-<tag>/strings.xml with its translations.
 */
object AppLanguages {

    val supported: List<AppLanguage> = listOf(
        AppLanguage("en", "English"),
        AppLanguage("es", "Español"),
        AppLanguage("fr", "Français"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("hi", "हिन्दी"),
    )

    /** The chosen language, or `null` when following the system language. */
    fun current(): AppLanguage? {
        val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
            .substringBefore(',')
            .takeIf { it.isNotEmpty() }
            ?: return null
        return supported.firstOrNull { it.tag == tag }
            ?: supported.firstOrNull { it.tag == tag.substringBefore('-') }
    }

    /** Switches language (`null` = follow the system). Android recreates the activity to apply it. */
    fun apply(language: AppLanguage?) {
        AppCompatDelegate.setApplicationLocales(
            if (language == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(language.tag),
        )
    }
}
