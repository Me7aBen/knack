package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

private val LocalAppLocale = staticCompositionLocalOf<String?> { null }

/** The JVM default before the app chose a language; null while the app follows it. */
private var deviceDefault: Locale? = null

@Composable
internal actual fun currentAppLocale(): String = LocalAppLocale.current ?: Locale.getDefault().toString()

@Composable
internal actual fun appLocale(tag: String?): ProvidedValue<*> {
    if (tag == null) {
        deviceDefault?.let(Locale::setDefault)
        deviceDefault = null
    } else {
        if (deviceDefault == null) deviceDefault = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
    }
    return LocalAppLocale provides Locale.getDefault().toString()
}
