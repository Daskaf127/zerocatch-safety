package eu.zerocatch.safety.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LocaleHelper {
    val supportedTags = listOf(
        "el", "en", "es", "fr", "de", "it", "pt", "nl", "pl", "ro",
        "bg", "sv", "cs", "hu", "hr", "da", "fi", "sk", "no", "sl",
        "lt", "lv", "et", "uk",
    )

    fun deviceDefaultTag(): String {
        val language = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (language in supportedTags) language else "en"
    }

    fun apply(tag: String) {
        val resolved = if (tag in supportedTags) tag else deviceDefaultTag()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(resolved))
    }

    fun currentTag(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        val tag = if (!locales.isEmpty) locales[0]?.language else null
        return tag?.takeIf { it in supportedTags } ?: deviceDefaultTag()
    }
}
