package io.github.me7aben.knack.ui.system

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

/** The default locale before the app chose a language; null while the app follows the device. */
private var deviceDefault: Locale? = null

@Composable
internal actual fun currentAppLocale(): String = LocalConfiguration.current.locales[0].toString()

@Composable
internal actual fun appLocale(tag: String?): ProvidedValue<*> {
    val configuration = LocalConfiguration.current
    if (tag == null) {
        deviceDefault?.let(Locale::setDefault)
        deviceDefault = null
        return LocalConfiguration provides configuration
    }
    val locale = Locale.forLanguageTag(tag)
    if (deviceDefault == null) deviceDefault = Locale.getDefault()
    Locale.setDefault(locale)
    val localized = remember(configuration, locale) { Configuration(configuration).apply { setLocale(locale) } }
    return LocalConfiguration provides localized
}
