package io.github.me7aben.knack.ui.system

import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.feedback.SettingsStore

/**
 * The [AppSettings] and the first-run flag, kept in a [SettingsStore] across launches. Sound is not
 * here: it is the "sound muted" setting of the feedback layer.
 */
internal class StoredSettings(
    private val store: SettingsStore,
) {
    /** The saved settings, or the defaults for anything never saved or no longer understood. */
    fun load(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            language =
                AppLanguage.entries.firstOrNull { it.name == store.getString(LANGUAGE_KEY) } ?: defaults.language,
            vibration = store.getBoolean(VIBRATION_KEY, defaults.vibration),
            reminder = store.getBoolean(REMINDER_KEY, defaults.reminder),
            reminderTime =
                ReminderTime.ofMinuteOfDay(store.getInt(REMINDER_TIME_KEY, defaults.reminderTime.minuteOfDay))
                    ?: defaults.reminderTime,
            showCharacter = store.getBoolean(CHARACTER_KEY, defaults.showCharacter),
            gradeScale =
                GradeScale.entries.firstOrNull { it.name == store.getString(GRADE_SCALE_KEY) } ?: defaults.gradeScale,
        )
    }

    fun save(settings: AppSettings) {
        store.putString(LANGUAGE_KEY, settings.language.name)
        store.putBoolean(VIBRATION_KEY, settings.vibration)
        store.putBoolean(REMINDER_KEY, settings.reminder)
        store.putInt(REMINDER_TIME_KEY, settings.reminderTime.minuteOfDay)
        store.putBoolean(CHARACTER_KEY, settings.showCharacter)
        store.putString(GRADE_SCALE_KEY, settings.gradeScale.name)
    }

    /** Whether the first-run screen was already shown and closed with Start. */
    var firstRunDone: Boolean
        get() = store.getBoolean(FIRST_RUN_DONE_KEY, default = false)
        set(value) = store.putBoolean(FIRST_RUN_DONE_KEY, value)

    companion object {
        const val LANGUAGE_KEY = "settings.language"
        const val VIBRATION_KEY = "settings.vibration"
        const val REMINDER_KEY = "settings.reminder"
        const val REMINDER_TIME_KEY = "settings.reminderMinuteOfDay"
        const val CHARACTER_KEY = "settings.showCharacter"
        const val GRADE_SCALE_KEY = "settings.gradeScale"
        const val FIRST_RUN_DONE_KEY = "app.firstRunDone"
    }
}
