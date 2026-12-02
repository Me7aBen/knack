package io.github.me7aben.knack.history

import io.github.me7aben.knack.engine.Mode
import kotlin.test.Test
import kotlin.test.assertEquals

class ProgressSummaryTest {
    /** Monday 2026-11-23, 10:00 in Lima (UTC-5). */
    private val monday = LocalStamp(1_795_442_400_000L + 1 * HOUR, LIMA)

    private fun on(
        daysFromMonday: Int,
        hour: Int = 10,
        mode: Mode = Mode.Practice,
        percent: Int = 80,
        completed: Boolean = true,
        procedureId: String = "rj45",
        criticalErrors: Int = 0,
    ) = Attempt(
        id = 0,
        procedureId = procedureId,
        mode = mode,
        at = LocalStamp(monday.epochMillis + daysFromMonday * DAY + (hour - 10) * HOUR, LIMA),
        completed = completed,
        passed = percent >= 60,
        percent = percent,
        criticalErrors = criticalErrors,
    )

    @Test
    fun dayOfWeekStartsOnMonday() {
        assertEquals(0, ProgressSummary.dayOfWeek(monday.localDay))
        assertEquals(3, ProgressSummary.dayOfWeek(0)) // 1970-01-01 was a Thursday
    }

    @Test
    fun noAttemptsIsEmpty() {
        assertEquals(ProgressSummary.Empty, ProgressSummary.of(emptyList(), monday))
    }

    @Test
    fun streakCountsBackFromToday() {
        val summary = ProgressSummary.of(listOf(on(-2), on(-1), on(0), on(0, hour = 12)), monday)
        assertEquals(3, summary.streakDays)
        assertEquals(3, summary.bestStreak)
        assertEquals(listOf(true, false, false, false, false, false, false), summary.week)
    }

    @Test
    fun streakStaysAliveUntilTheDayEnds() {
        val wednesday = LocalStamp(monday.epochMillis + 2 * DAY, LIMA)
        assertEquals(2, ProgressSummary.of(listOf(on(0), on(1)), wednesday).streakDays)
        val thursday = LocalStamp(monday.epochMillis + 3 * DAY, LIMA)
        val broken = ProgressSummary.of(listOf(on(0), on(1)), thursday)
        assertEquals(0, broken.streakDays)
        assertEquals(2, broken.bestStreak)
    }

    @Test
    fun localTimeDecidesTheDay() {
        // 22:00 on Sunday in Lima is already Monday in UTC: it still counts for Sunday.
        val lateSunday = on(-1, hour = 22)
        val summary = ProgressSummary.of(listOf(lateSunday), monday)
        assertEquals(1, summary.streakDays)
        assertEquals(List(7) { false }, summary.week)
    }

    @Test
    fun unfinishedAttemptsDoNotCount() {
        val summary = ProgressSummary.of(listOf(on(0, completed = false, mode = Mode.Exam, percent = 100)), monday)
        assertEquals(0, summary.streakDays)
        assertEquals(emptyMap(), summary.bestExamPercent)
    }

    @Test
    fun bestGradeComesFromExamsOnly() {
        val attempts =
            listOf(
                on(0, mode = Mode.Practice, percent = 100),
                on(0, mode = Mode.Exam, percent = 70),
                on(1, mode = Mode.Exam, percent = 85),
                on(1, mode = Mode.Exam, percent = 90, procedureId = "breadboard-led"),
            )
        val summary = ProgressSummary.of(attempts, monday)
        assertEquals(mapOf("rj45" to 85, "breadboard-led" to 90), summary.bestExamPercent)
    }

    @Test
    fun anExamFailedByACriticalMistakeRecordsNoGrade() {
        val attempts =
            listOf(
                on(0, mode = Mode.Exam, percent = 86, criticalErrors = 1),
                on(0, mode = Mode.Exam, percent = 60, procedureId = "breadboard-led"),
            )
        val summary = ProgressSummary.of(attempts, monday)
        assertEquals(mapOf("breadboard-led" to 60), summary.bestExamPercent)
        // The day still counts for the streak: the exam was finished.
        assertEquals(1, summary.streakDays)
    }

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 24 * HOUR
        const val LIMA = -300
    }
}
