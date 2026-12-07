package io.github.me7aben.knack.ui.system

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.me7aben.knack.history.localNow
import io.github.me7aben.knack.shared.R
import io.github.me7aben.knack.ui.buddy.BuddyOrange
import io.github.me7aben.knack.ui.feedback.androidSettingsStore

private const val CHANNEL_ID = "daily-reminder"
private const val NOTIFICATION_ID = 1
private const val PERMISSION_REQUEST = 41

/** The system may deliver the alarm up to this late, which lets it batch wake-ups. */
private const val WINDOW_MILLIS = 10 * 60_000L

private const val ON_KEY = "reminder.on"
private const val TIME_KEY = "reminder.minuteOfDay"
private const val TITLE_KEY = "reminder.title"
private const val BODY_KEY = "reminder.body"
private const val CHANNEL_KEY = "reminder.channel"

/**
 * The scheduled reminder, kept apart from the settings so the receivers can set the next alarm and
 * show the note with no app running.
 */
private class ScheduledReminder(
    context: Context,
) {
    private val app = context.applicationContext
    private val store = androidSettingsStore(app)

    fun save(
        time: ReminderTime,
        note: ReminderNote,
    ) {
        store.putBoolean(ON_KEY, value = true)
        store.putInt(TIME_KEY, time.minuteOfDay)
        store.putString(TITLE_KEY, note.title)
        store.putString(BODY_KEY, note.body)
        store.putString(CHANNEL_KEY, note.channel)
    }

    fun clear() = store.putBoolean(ON_KEY, value = false)

    private val time: ReminderTime?
        get() =
            if (store.getBoolean(
                    ON_KEY,
                    default = false,
                )
            ) {
                ReminderTime.ofMinuteOfDay(store.getInt(TIME_KEY, -1))
            } else {
                null
            }

    /** Sets the alarm for the next time the reminder is due, if it is on. */
    fun setNextAlarm() {
        val time = time ?: return
        app.getSystemService(AlarmManager::class.java).setWindow(
            AlarmManager.RTC_WAKEUP,
            time.nextAfter(localNow()),
            WINDOW_MILLIS,
            alarmIntent(),
        )
    }

    fun cancelAlarm() {
        app.getSystemService(AlarmManager::class.java).cancel(alarmIntent())
    }

    /** Posts the note, unless notifications are not allowed. */
    fun show() {
        if (time == null || !canNotify(app)) return
        val manager = app.getSystemService(NotificationManager::class.java)
        val channel = store.getString(CHANNEL_KEY) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, channel, NotificationManager.IMPORTANCE_DEFAULT),
        )
        val open =
            app.packageManager.getLaunchIntentForPackage(app.packageName)?.let {
                PendingIntent.getActivity(app, 0, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
        val notification =
            Notification
                .Builder(app, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_knack)
                .setColor(BuddyOrange.toArgb())
                .setContentTitle(store.getString(TITLE_KEY))
                .setContentText(store.getString(BODY_KEY))
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(): PendingIntent =
        PendingIntent.getBroadcast(
            app,
            0,
            Intent(app, ReminderReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

/** Whether notifications reach the user: on Android 13+ that needs the permission, before it the app's switch. */
private fun canNotify(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

/** Shows the reminder when its alarm goes off and sets the one for the next day. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val reminder = ScheduledReminder(context)
        reminder.show()
        reminder.setNextAlarm()
    }
}

/** Alarms do not survive a reboot or an update: this sets the reminder again after either. */
class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            ScheduledReminder(context).setNextAlarm()
        }
    }
}

private class AndroidReminderScheduler(
    private val context: Context,
) : ReminderScheduler {
    private val reminder = ScheduledReminder(context)

    /** Waits for the user's answer to the permission dialog, read when the activity is back in front. */
    private var pending: ((Boolean) -> Unit)? = null

    override fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        val activity = context.findActivity()
        if (canNotify(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || activity == null) {
            onResult(canNotify(context))
            return
        }
        pending = onResult
        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), PERMISSION_REQUEST)
    }

    /** The permission dialog closed (or was never shown, when the user had said no for good). */
    fun onResumed() {
        val onResult = pending ?: return
        pending = null
        onResult(canNotify(context))
    }

    override fun schedule(
        time: ReminderTime,
        note: ReminderNote,
    ) {
        reminder.save(time, note)
        reminder.setNextAlarm()
    }

    override fun cancel() {
        reminder.clear()
        reminder.cancelAlarm()
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
internal actual fun rememberReminderScheduler(): ReminderScheduler {
    val context = LocalContext.current
    val scheduler = remember(context) { AndroidReminderScheduler(context) }
    LifecycleResumeEffect(scheduler) {
        scheduler.onResumed()
        onPauseOrDispose { }
    }
    return scheduler
}
