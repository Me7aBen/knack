package io.github.me7aben.knack.ui.system

import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.history.LocalStamp.Companion.MILLIS_PER_DAY
import io.github.me7aben.knack.history.LocalStamp.Companion.MILLIS_PER_MINUTE
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ReminderTimeTest {
    /** 2026-11-25 00:00 UTC. */
    private val midnightUtc = 20_782L * MILLIS_PER_DAY

    private fun at(
        hour: Int,
        minute: Int,
    ) = (hour * 60L + minute) * MILLIS_PER_MINUTE

    @Test
    fun laterTodayFiresToday() {
        val now = LocalStamp(midnightUtc + at(9, 0), utcOffsetMinutes = 0)
        assertEquals(midnightUtc + at(19, 0), ReminderTime(19, 0).nextAfter(now))
    }

    @Test
    fun aTimeAlreadyPastFiresTomorrow() {
        val now = LocalStamp(midnightUtc + at(20, 0), utcOffsetMinutes = 0)
        assertEquals(midnightUtc + MILLIS_PER_DAY + at(19, 0), ReminderTime(19, 0).nextAfter(now))
    }

    @Test
    fun exactlyAtTheTimeTheNextOneIsTomorrow() {
        val now = LocalStamp(midnightUtc + at(19, 0), utcOffsetMinutes = 0)
        assertEquals(midnightUtc + MILLIS_PER_DAY + at(19, 0), ReminderTime(19, 0).nextAfter(now))
    }

    @Test
    fun theTimeIsOnTheLocalClock() {
        // Lima is UTC−5: at 23:00 UTC it is 18:00 there, so 19:00 in Lima is 00:00 UTC the next day.
        val now = LocalStamp(midnightUtc + at(23, 0), utcOffsetMinutes = -300)
        assertEquals(midnightUtc + MILLIS_PER_DAY, ReminderTime(19, 0).nextAfter(now))
    }

    @Test
    fun aheadOfUtcTheLocalDayStartsEarlier() {
        // Madrid in winter is UTC+1: at 23:30 UTC it is already 00:30 of the next day there.
        val now = LocalStamp(midnightUtc + at(23, 30), utcOffsetMinutes = 60)
        val expected = midnightUtc + MILLIS_PER_DAY + at(7, 0) - 60 * MILLIS_PER_MINUTE
        assertEquals(expected, ReminderTime(7, 0).nextAfter(now))
    }

    @Test
    fun hoursWrapAroundMidnight() {
        assertEquals(ReminderTime(0, 15), ReminderTime(23, 15).plusHours(1))
        assertEquals(ReminderTime(23, 15), ReminderTime(0, 15).plusHours(-1))
    }

    @Test
    fun minuteOfDayGoesBothWays() {
        assertEquals(19 * 60 + 30, ReminderTime(19, 30).minuteOfDay)
        assertEquals(ReminderTime(19, 30), ReminderTime.ofMinuteOfDay(19 * 60 + 30))
        assertNull(ReminderTime.ofMinuteOfDay(24 * 60))
        assertNull(ReminderTime.ofMinuteOfDay(-1))
    }

    @Test
    fun itReadsLikeAClock() {
        assertEquals("07:05", ReminderTime(7, 5).toString())
        assertFailsWith<IllegalArgumentException> { ReminderTime(24, 0) }
    }

    @Test
    fun theLanguageOfALocaleIsItsFirstPart() {
        assertEquals("es", languageOf("es_PE"))
        assertEquals("en", languageOf("en-US"))
        assertEquals("es", languageOf("es"))
    }
}
