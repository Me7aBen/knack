package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.reminder_body
import io.github.me7aben.knack.resources.reminder_title
import io.github.me7aben.knack.resources.settings_reminder
import org.jetbrains.compose.resources.stringResource

/** What the daily reminder says, in the app's language; [channel] names the reminders where the system lists them. */
internal data class ReminderNote(
    val title: String,
    val body: String,
    val channel: String,
)

/** Shows a local notification every day at a chosen time: AlarmManager, UNUserNotificationCenter or the tray. */
internal interface ReminderScheduler {
    /**
     * Asks for permission to notify, where the platform needs it; called when the user turns the
     * reminder on. [onResult] gets, on the main thread, whether notifications are allowed.
     */
    fun requestPermission(onResult: (granted: Boolean) -> Unit)

    /** Shows [note] every day at [time] from now on, replacing any earlier reminder. */
    fun schedule(
        time: ReminderTime,
        note: ReminderNote,
    )

    /** Stops the reminder. */
    fun cancel()
}

/** The platform's reminder scheduler. */
@Composable
internal expect fun rememberReminderScheduler(): ReminderScheduler

/**
 * The next moment the reminder for [this] time goes off after [now], in epoch milliseconds: today if
 * the time is still ahead, tomorrow otherwise. Uses the device's offset from UTC at [now].
 */
internal fun ReminderTime.nextAfter(now: LocalStamp): Long {
    val offset = now.utcOffsetMinutes * LocalStamp.MILLIS_PER_MINUTE
    val local = now.epochMillis + offset
    val today = local.floorDiv(LocalStamp.MILLIS_PER_DAY) * LocalStamp.MILLIS_PER_DAY
    val at = today + minuteOfDay * LocalStamp.MILLIS_PER_MINUTE
    return (if (at > local) at else at + LocalStamp.MILLIS_PER_DAY) - offset
}

/**
 * Keeps the platform reminder in step with [settings]: scheduled with the buddy's words in the
 * current language while it is on, cancelled while it is off.
 */
@Composable
internal fun DailyReminder(
    settings: AppSettings,
    scheduler: ReminderScheduler,
) {
    val note =
        ReminderNote(
            title = stringResource(Res.string.reminder_title),
            body = stringResource(Res.string.reminder_body),
            channel = stringResource(Res.string.settings_reminder),
        )
    LaunchedEffect(scheduler, settings.reminder, settings.reminderTime, note) {
        if (settings.reminder) scheduler.schedule(settings.reminderTime, note) else scheduler.cancel()
    }
}
