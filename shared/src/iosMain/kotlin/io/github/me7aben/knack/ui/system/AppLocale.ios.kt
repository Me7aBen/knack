package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

/** The user default that orders the app's languages; Compose reads its first one. */
private const val LANGUAGES_KEY = "AppleLanguages"

private val LocalAppLocale = staticCompositionLocalOf<String?> { null }

private fun preferredLanguage(): String = NSLocale.preferredLanguages.firstOrNull() as? String ?: "en"

@Composable
internal actual fun currentAppLocale(): String = LocalAppLocale.current ?: preferredLanguage()

@Composable
internal actual fun appLocale(tag: String?): ProvidedValue<*> {
    val defaults = NSUserDefaults.standardUserDefaults
    if (tag == null) {
        defaults.removeObjectForKey(LANGUAGES_KEY)
    } else {
        defaults.setObject(listOf(tag), forKey = LANGUAGES_KEY)
    }
    return LocalAppLocale provides (tag ?: preferredLanguage())
}
