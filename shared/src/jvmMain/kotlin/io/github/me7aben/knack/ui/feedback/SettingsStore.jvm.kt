package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

private object JvmSettingsStore : SettingsStore {
    private val prefs = Preferences.userRoot().node("io/github/me7aben/knack")

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = prefs.getBoolean(key, default)

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) = prefs.putBoolean(key, value)

    override fun getInt(
        key: String,
        default: Int,
    ) = prefs.getInt(key, default)

    override fun putInt(
        key: String,
        value: Int,
    ) = prefs.putInt(key, value)

    override fun getString(key: String): String? = prefs.get(key, null)

    override fun putString(
        key: String,
        value: String,
    ) = prefs.put(key, value)
}

/** Data folder of the tests; while it is set, settings never touch the user's own preferences. */
private const val DATA_DIR_PROPERTY = "knack.data.dir"

/** Prefix of the system properties that seed the test settings, e.g. `knack.settings.app.firstRunDone`. */
private const val SEED_PREFIX = "knack.settings."

/** Under tests each app starts from the `knack.settings.*` system properties and keeps changes in memory. */
@Composable
internal actual fun rememberSettingsStore(): SettingsStore =
    remember {
        if (System.getProperty(DATA_DIR_PROPERTY) == null) {
            JvmSettingsStore
        } else {
            val props = System.getProperties()
            MemorySettingsStore(
                props
                    .stringPropertyNames()
                    .filter { it.startsWith(SEED_PREFIX) }
                    .associate { it.removePrefix(SEED_PREFIX) to props.getProperty(it) },
            )
        }
    }
