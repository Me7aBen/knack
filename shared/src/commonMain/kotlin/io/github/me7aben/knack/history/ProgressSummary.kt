package io.github.me7aben.knack.history

import io.github.me7aben.knack.engine.Mode

/**
 * What the progress screen shows, worked out from the saved attempts alone.
 *
 * A day counts when at least one practice or exam was finished on it, in the device's local time
 * of that moment. The streak is the run of such days that ends today, or yesterday if today has
 * nothing yet (it is still alive until the day ends).
 */
data class ProgressSummary(
    val streakDays: Int,
    val bestStreak: Int,
    /** This week, Monday first: true on the days that count. */
    val week: List<Boolean>,
    /**
     * The best finished exam per procedure id, 0–100. Practice runs never count here, and neither does
     * an exam failed by a critical mistake: its result says no grade is recorded.
     */
    val bestExamPercent: Map<String, Int>,
) {
    companion object {
        val Empty = ProgressSummary(0, 0, List(DAYS_IN_WEEK) { false }, emptyMap())

        fun of(
            attempts: List<Attempt>,
            today: LocalStamp,
        ): ProgressSummary {
            val finished = attempts.filter { it.completed }
            val sortedDays = finished.map { it.at.localDay }.distinct().sorted()
            val days = sortedDays.toSet()
            val todayDay = today.localDay
            val monday = todayDay - dayOfWeek(todayDay)
            return ProgressSummary(
                streakDays = currentRun(days, todayDay),
                bestStreak = longestRun(sortedDays),
                week = List(DAYS_IN_WEEK) { (monday + it) in days },
                bestExamPercent =
                    finished
                        .filter { it.mode == Mode.Exam && it.criticalErrors == 0 }
                        .groupBy { it.procedureId }
                        .mapValues { (_, exams) -> exams.maxOf { it.percent } },
            )
        }

        /** 0 for Monday … 6 for Sunday. Day 0 (1970-01-01) was a Thursday. */
        internal fun dayOfWeek(localDay: Long): Int = (localDay + THURSDAY).mod(DAYS_IN_WEEK.toLong()).toInt()

        private fun currentRun(
            days: Set<Long>,
            today: Long,
        ): Int {
            var day = if (today in days) today else today - 1
            var run = 0
            while (day in days) {
                run++
                day--
            }
            return run
        }

        private fun longestRun(sortedDays: List<Long>): Int {
            var best = 0
            var run = 0
            var previous: Long? = null
            for (day in sortedDays) {
                run = if (previous != null && day == previous + 1) run + 1 else 1
                best = maxOf(best, run)
                previous = day
            }
            return best
        }

        private const val DAYS_IN_WEEK = 7
        private const val THURSDAY = 3L
    }
}
