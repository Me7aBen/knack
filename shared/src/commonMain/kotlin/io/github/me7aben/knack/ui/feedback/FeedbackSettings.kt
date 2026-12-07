package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/** A tiny key-value store for user settings (SharedPreferences, NSUserDefaults or java.util.prefs). */
internal interface SettingsStore {
    fun getBoolean(
        key: String,
        default: Boolean,
    ): Boolean

    fun putBoolean(
        key: String,
        value: Boolean,
    )

    fun getInt(
        key: String,
        default: Int,
    ): Int

    fun putInt(
        key: String,
        value: Int,
    )

    /** The text stored under [key], or null when nothing was stored. */
    fun getString(key: String): String?

    fun putString(
        key: String,
        value: String,
    )
}

/** A [SettingsStore] that keeps everything in memory, as text; [initial] holds the values it starts with. */
internal class MemorySettingsStore(
    initial: Map<String, String> = emptyMap(),
) : SettingsStore {
    private val values = initial.toMutableMap()

    override fun getBoolean(
        key: String,
        default: Boolean,
    ) = values[key]?.toBooleanStrictOrNull() ?: default

    override fun putBoolean(
        key: String,
        value: Boolean,
    ) {
        values[key] = value.toString()
    }

    override fun getInt(
        key: String,
        default: Int,
    ) = values[key]?.toIntOrNull() ?: default

    override fun putInt(
        key: String,
        value: Int,
    ) {
        values[key] = value.toString()
    }

    override fun getString(key: String): String? = values[key]

    override fun putString(
        key: String,
        value: String,
    ) {
        values[key] = value
    }
}

/** The platform settings store. */
@Composable
internal expect fun rememberSettingsStore(): SettingsStore

internal const val SOUND_MUTED_KEY = "feedback.soundMuted"

/** The "sound muted" setting, read from and written to [store]. Sounds are on by default. */
internal class SoundMutedSetting(
    private val store: SettingsStore,
) {
    val state: MutableState<Boolean> = mutableStateOf(store.getBoolean(SOUND_MUTED_KEY, default = false))

    fun set(muted: Boolean) {
        state.value = muted
        store.putBoolean(SOUND_MUTED_KEY, muted)
    }
}

/**
 * Whether the user muted the feedback sounds, kept across launches. Pair it with [SoundToggle] and
 * pass the value to [ProvideFeedback].
 */
@Composable
fun rememberSoundMuted(): Pair<Boolean, (Boolean) -> Unit> = rememberSoundMuted(rememberSettingsStore())

/** The "sound muted" setting kept in [store]. */
@Composable
internal fun rememberSoundMuted(store: SettingsStore): Pair<Boolean, (Boolean) -> Unit> {
    val setting = remember(store) { SoundMutedSetting(store) }
    return setting.state.value to setting::set
}
