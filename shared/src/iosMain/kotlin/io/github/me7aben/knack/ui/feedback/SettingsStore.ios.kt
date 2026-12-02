package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.Foundation.NSUserDefaults

private object IosSettingsStore : SettingsStore {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = if (defaults.objectForKey(key) == null) default else defaults.boolForKey(key)

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) = defaults.setBool(value, forKey = key)

    override fun getInt(
        key: String,
        default: Int,
    ) = if (defaults.objectForKey(key) == null) default else defaults.integerForKey(key).toInt()

    override fun putInt(
        key: String,
        value: Int,
    ) = defaults.setInteger(value.toLong(), forKey = key)

    override fun getString(key: String): String? = defaults.stringForKey(key)

    override fun putString(
        key: String,
        value: String,
    ) = defaults.setObject(value, forKey = key)
}

@Composable
internal actual fun rememberSettingsStore(): SettingsStore = remember { IosSettingsStore }
