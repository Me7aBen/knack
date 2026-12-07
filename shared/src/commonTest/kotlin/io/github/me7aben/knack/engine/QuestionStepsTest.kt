package io.github.me7aben.knack.engine

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.QuestionFixtures
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.Scoring
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The question steps through the checker, the engine and the scoring, like every other step. */
class QuestionStepsTest {
    private val swipeRight =
        Answer.Placed(mapOf("wet-hands" to "danger", "power-off" to "safe", "bare-wire" to "danger"))
    private val matchRight =
        Answer.Placed(mapOf("crimper" to "seat-plug", "tester" to "check-pins", "stripper" to "remove-jacket"))

    private fun start(
        vararg steps: Step,
        mode: Mode = Mode.Practice,
    ) = Engine.reduce(Engine.newPractice(Fixtures.procedure(steps.toList()), mode), PracticeAction.Start(0))

    private fun PracticeState.answer(
        answer: Answer,
        at: Long = 1_000,
    ) = Engine.reduce(this, PracticeAction.Submit(currentStep!!.id, answer, at))

    @Test
    fun choosingTheRightOptionIsCorrect() {
        assertEquals(Check(correct = true), Checker.check(QuestionFixtures.choose, Answer.Chosen("same")))
    }

    @Test
    fun aWrongOptionIsTheWrongId() {
        assertEquals(
            Check(correct = false, wrongIds = setOf("wire")),
            Checker.check(QuestionFixtures.choose, Answer.Chosen("wire")),
        )
    }

    @Test
    fun anyOfSeveralRightOptionsIsCorrect() {
        val two = QuestionFixtures.choose.copy(correctOptionIds = setOf("same", "bigger"))
        assertTrue(Checker.check(two, Answer.Chosen("bigger")).correct)
    }

    @Test
    fun aChooseStepTakesOnlyAChosenAnswer() {
        assertFailsWith<IllegalArgumentException> { Checker.check(QuestionFixtures.choose, Answer.Tapped("same")) }
    }

    @Test
    fun swipedCardsOnTheWrongPileAreWrong() {
        val wrong = Answer.Placed(swipeRight.pieceToTarget + ("power-off" to "danger"))
        assertEquals(
            Check(correct = false, wrongIds = setOf("power-off")),
            Checker.check(QuestionFixtures.swipe, wrong),
        )
        assertTrue(Checker.check(QuestionFixtures.swipe, swipeRight).correct)
    }

    @Test
    fun crossedLinesMarkBothLeftItems() {
        val crossed = Answer.Placed(matchRight.pieceToTarget + ("crimper" to "check-pins") + ("tester" to "seat-plug"))
        assertEquals(
            Check(correct = false, wrongIds = setOf("crimper", "tester")),
            Checker.check(QuestionFixtures.match, crossed),
        )
        assertTrue(Checker.check(QuestionFixtures.match, matchRight).correct)
    }

    @Test
    fun practiceRetriesAWrongPickThenMovesOn() {
        val wrong = start(QuestionFixtures.choose).answer(Answer.Chosen("bigger"))
        assertEquals(Verdict.Wrong, wrong.lastVerdict)
        assertEquals(Status.InProgress, wrong.status)
        val right = wrong.answer(Answer.Chosen("same"), at = 2_000)
        assertEquals(Status.Finished, right.status)
        assertEquals(
            listOf(Deduction.WrongAnswer),
            Scoring
                .score(right)
                .steps
                .single()
                .deductions,
        )
        assertEquals(Scoring.POINTS_PER_STEP - Scoring.ERROR_PENALTY, Scoring.score(right).points)
    }

    @Test
    fun aWrongPileOnACriticalSwipeFailsThePractice() {
        val critical = QuestionFixtures.swipe.copy(critical = true)
        val wrong = start(critical).answer(Answer.Placed(swipeRight.pieceToTarget + ("wet-hands" to "safe")))
        assertEquals(Verdict.CriticalWrong, wrong.lastVerdict)
        val done = wrong.answer(swipeRight, at = 2_000)
        val score = Scoring.score(done)
        assertEquals(1, score.criticalErrors)
        assertEquals(0, score.points)
        assertFalse(score.passed)
    }

    @Test
    fun anExamRecordsAWrongMatchAndMovesOn() {
        val wrong =
            Answer.Placed(
                matchRight.pieceToTarget + ("crimper" to "remove-jacket") + ("stripper" to "seat-plug"),
            )
        val state = start(QuestionFixtures.match, QuestionFixtures.choose, mode = Mode.Exam).answer(wrong)
        assertEquals(QuestionFixtures.choose.id, state.currentStep?.id)
        assertFalse(state.results.single().passed)
        val done = state.answer(Answer.Chosen("same"), at = 2_000)
        assertEquals(Scoring.POINTS_PER_STEP, Scoring.score(done).points)
        assertFalse(Scoring.score(done).passed)
    }

    @Test
    fun aHintOnAQuestionCostsItsPoints() {
        val hinted = Engine.reduce(start(QuestionFixtures.choose), PracticeAction.ShowHint(500))
        val done = hinted.answer(Answer.Chosen("same"))
        assertEquals(Scoring.POINTS_PER_STEP - Scoring.HINT_PENALTY, Scoring.score(done).points)
    }
}
