package io.github.me7aben.knack.results

import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.GradeScale
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResultRecordTest {
    private val record = ResultRecord.from(ResultsFixtures.hintAndMistake(), "Lucía Quispe", GradeScale.Twenty)

    @Test
    fun summarizesTheAttempt() {
        assertEquals("rj45-t568b", record.procedureId)
        assertEquals("Crimp an RJ45 cable", record.procedureTitle.en)
        assertEquals(Mode.Practice, record.mode)
        assertTrue(record.completed)
        assertEquals(155, record.points)
        assertEquals(200, record.maxPoints)
        assertEquals(78, record.percent)
        assertTrue(record.passed)
        assertEquals("16/20", record.grade)
        assertEquals(ResultsFixtures.T0, record.startedAtMillis)
        assertEquals(ResultsFixtures.T0 + 21_000, record.finishedAtMillis)
    }

    @Test
    fun keepsTheDeductionsOfEveryStep() {
        val order = record.steps.first()
        assertEquals("order", order.stepId)
        assertEquals(55, order.points)
        assertEquals(listOf(Deduction.WrongAnswer, Deduction.HintUsed), order.deductions)
        assertEquals(15_250, order.millis)
        assertEquals(emptyList(), record.steps[1].deductions)
    }

    @Test
    fun gradeFollowsTheChosenScale() {
        val state = ResultsFixtures.hintAndMistake()
        assertEquals("C", ResultRecord.from(state, "x", GradeScale.Letter).grade)
        assertEquals("78%", ResultRecord.from(state, "x", GradeScale.Percent).grade)
    }

    @Test
    fun traceHashIsStableAndShort() {
        // SHA-1 of the trace, first 16 hex characters. Same value on every platform.
        assertEquals("8fb61410243f929d", record.traceHash)
        val again = ResultRecord.from(ResultsFixtures.hintAndMistake(), "Other", GradeScale.Percent)
        assertEquals(record.traceHash, again.traceHash)
        assertNotEquals(record.traceHash, ResultRecord.from(ResultsFixtures.clean(), "x", GradeScale.Percent).traceHash)
    }

    @Test
    fun unfinishedAttemptIsMarkedAndNeverPasses() {
        val started =
            Engine.reduce(
                Engine.newPractice(ResultsFixtures.procedure),
                PracticeAction.Start(ResultsFixtures.T0),
            )
        val partial = ResultRecord.from(started, "Ana", GradeScale.Percent)
        assertFalse(partial.completed)
        assertFalse(partial.passed)
        assertNull(partial.finishedAtMillis)
    }

    @Test
    fun serializesAndReadsBack() {
        val text = Json.encodeToString(ResultRecord.serializer(), record)
        assertEquals(record, Json.decodeFromString(ResultRecord.serializer(), text))
    }
}
