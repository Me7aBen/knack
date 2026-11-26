package io.github.me7aben.knack.ui.feedback

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

private class AndroidSettingsStore(
    context: Context,
) : SettingsStore {
    private val prefs = context.getSharedPreferences("knack.settings", Context.MODE_PRIVATE)

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = prefs.getBoolean(key, default)

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) = prefs.edit().putBoolean(key, value).apply()

    override fun getInt(
        key: String,
        default: Int,
    ) = prefs.getInt(key, default)

    override fun putInt(
        key: String,
        value: Int,
    ) = prefs.edit().putInt(key, value).apply()

    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(
        key: String,
        value: String,
    ) = prefs.edit().putString(key, value).apply()
}

/** The app's settings in its SharedPreferences, also for code that runs with no composition. */
internal fun androidSettingsStore(context: Context): SettingsStore = AndroidSettingsStore(context.applicationContext)

@Composable
internal actual fun rememberSettingsStore(): SettingsStore {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidSettingsStore(context) }
}
