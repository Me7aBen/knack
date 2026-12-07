package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Immutable
import io.github.me7aben.knack.scoring.GradeScale

/** The best exam grade of one kit; null when it was never taken in exam mode. */
@Immutable
data class KitProgress(
    val id: String,
    val title: String,
    val bestPercent: Int?,
)

/** The language of the interface and of the kits; [System] follows the device. */
enum class AppLanguage(
    /** The language tag, or null to follow the device. */
    val tag: String?,
) {
    System(null),
    English("en"),
    Spanish("es"),

    /** Southern Quechua, chosen in the settings; few devices are set to it. */
    Quechua("qu"),
}

/** A time of day on the device's clock, e.g. 19:00 for the daily reminder. */
@Immutable
data class ReminderTime(
    val hour: Int,
    val minute: Int,
) {
    init {
        require(hour in 0..<HOURS_PER_DAY && minute in 0..<MINUTES_PER_HOUR) { "No such time: $hour:$minute" }
    }

    /** Minutes since midnight. */
    val minuteOfDay: Int get() = hour * MINUTES_PER_HOUR + minute

    /** The same minute, [hours] later or earlier, wrapping around midnight. */
    fun plusHours(hours: Int): ReminderTime = copy(hour = (hour + hours).mod(HOURS_PER_DAY))

    override fun toString(): String = "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"

    companion object {
        const val HOURS_PER_DAY = 24
        const val MINUTES_PER_HOUR = 60

        val Default = ReminderTime(19, 0)

        /** The time [minutes] after midnight, or null when there is no such minute in a day. */
        fun ofMinuteOfDay(minutes: Int): ReminderTime? =
            if (minutes in 0..<HOURS_PER_DAY * MINUTES_PER_HOUR) {
                ReminderTime(minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR)
            } else {
                null
            }
    }
}

/** The app's own settings, as the screen shows and edits them. */
@Immutable
data class AppSettings(
    val language: AppLanguage = AppLanguage.System,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    val reminder: Boolean = false,
    val reminderTime: ReminderTime = ReminderTime.Default,
    val showCharacter: Boolean = true,
    /** How grades are written on the result: percent by default. */
    val gradeScale: GradeScale = GradeScale.Percent,
)
