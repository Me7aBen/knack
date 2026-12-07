package io.github.me7aben.knack.history

import io.github.me7aben.knack.engine.Mode
import kotlin.test.Test
import kotlin.test.assertEquals

class StreakNoteTest {
    private val dayMillis = 86_400_000L

    /** Tuesday 2026-11-24, 10:00 in Lima (UTC−5). */
    private val today = LocalStamp(1_795_532_400_000L, -300)

    private fun daysAgo(days: Int) = today.copy(epochMillis = today.epochMillis - days * dayMillis)

    private fun attempt(at: LocalStamp) =
        Attempt(0, "rj45-t568b", Mode.Practice, at, completed = true, passed = true, percent = 100, criticalErrors = 0)

    private fun noteFor(vararg daysAgo: Int): StreakNote {
        val attempts = daysAgo.map { attempt(daysAgo(it)) }
        return StreakNote.of(ProgressSummary.of(attempts, today), today)
    }

    @Test
    fun withNothingFinishedTheBuddyInvitesToStart() = assertEquals(StreakNote.Start, noteFor())

    @Test
    fun aKitFinishedTodayMeansTheDayIsDone() = assertEquals(StreakNote.DoneToday, noteFor(0, 1))

    @Test
    fun aStreakThatEndedYesterdayStillCanBeKept() = assertEquals(StreakNote.KeepItAlive, noteFor(1, 2))

    @Test
    fun aStreakBrokenBeforeYesterdayStartsOver() = assertEquals(StreakNote.Restart, noteFor(3, 4))
}
