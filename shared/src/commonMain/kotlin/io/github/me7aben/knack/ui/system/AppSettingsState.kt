package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The settings of the app, kept in [stored] across launches, and whether the first run is over. */
@Stable
internal class AppSettingsState(
    private val stored: StoredSettings,
    private val reminders: ReminderScheduler,
) {
    var settings by mutableStateOf(stored.load())
        private set

    var firstRunDone by mutableStateOf(stored.firstRunDone)
        private set

    /** True after the reminder was turned on and the system said no to notifications. */
    var notificationsBlocked by mutableStateOf(false)
        private set

    fun change(changed: AppSettings) {
        val turnedOn = changed.reminder && !settings.reminder
        save(changed)
        if (!turnedOn) return
        notificationsBlocked = false
        // Asked when the user turns the reminder on, not at every launch.
        reminders.requestPermission { granted ->
            if (!granted && settings.reminder) {
                notificationsBlocked = true
                save(settings.copy(reminder = false))
            }
        }
    }

    fun finishFirstRun() {
        stored.firstRunDone = true
        firstRunDone = true
    }

    private fun save(changed: AppSettings) {
        settings = changed
        stored.save(changed)
    }
}
