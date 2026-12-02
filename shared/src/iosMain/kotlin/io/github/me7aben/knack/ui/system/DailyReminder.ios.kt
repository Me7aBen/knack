package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

/** The iOS reminder: one repeating calendar notification, replaced whenever the time or the words change. */
private object IosReminderScheduler : ReminderScheduler {
    private const val REQUEST_ID = "io.github.me7aben.knack.daily-reminder"
    private val center get() = UNUserNotificationCenter.currentNotificationCenter()

    override fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            // The answer comes on a background queue; the settings are state of the main thread.
            dispatch_async(dispatch_get_main_queue()) { onResult(granted) }
        }
    }

    override fun schedule(
        time: ReminderTime,
        note: ReminderNote,
    ) {
        // iOS asks the user only once; afterwards this answers at once with their choice.
        center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
            if (granted) add(time, note)
        }
    }

    private fun add(
        time: ReminderTime,
        note: ReminderNote,
    ) {
        val content =
            UNMutableNotificationContent().apply {
                setTitle(note.title)
                setBody(note.body)
                setSound(UNNotificationSound.defaultSound)
            }
        val components =
            NSDateComponents().apply {
                setHour(time.hour.toLong())
                setMinute(time.minute.toLong())
            }
        val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(components, repeats = true)
        center.addNotificationRequest(
            UNNotificationRequest.requestWithIdentifier(REQUEST_ID, content, trigger),
            withCompletionHandler = null,
        )
    }

    override fun cancel() {
        center.removePendingNotificationRequestsWithIdentifiers(listOf(REQUEST_ID))
    }
}

@Composable
internal actual fun rememberReminderScheduler(): ReminderScheduler = IosReminderScheduler
