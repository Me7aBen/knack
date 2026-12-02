package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidedValue
import androidx.compose.runtime.key

/** The locale of the app's interface, e.g. "es" or "en_US"; it may differ from the device's. */
@Composable
internal expect fun currentAppLocale(): String

/**
 * Switches the app's locale to [tag] for what is provided under it (Android: the composition's
 * Configuration; iOS: AppleLanguages; desktop: the JVM default); null goes back to the device's.
 */
@Composable
internal expect fun appLocale(tag: String?): ProvidedValue<*>

/**
 * Shows [content] in [language]. A change of language rebuilds [content], so every string resource
 * and every kit text is read again in the new language.
 */
@Composable
internal fun ProvideAppLanguage(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(appLocale(language.tag)) {
        key(language) { content() }
    }
}

/** The language part of a locale such as "es_PE" or "en-US": "es", "en". */
internal fun languageOf(locale: String): String = locale.substringBefore('_').substringBefore('-').lowercase()
