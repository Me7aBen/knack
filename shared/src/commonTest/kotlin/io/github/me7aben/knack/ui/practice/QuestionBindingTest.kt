package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.QuestionFixtures
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Check
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.joined
import io.github.me7aben.knack.ui.interaction.swipeSide
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** How the question steps map to their controls, and the pure rules inside those controls. */
class QuestionBindingTest {
    @Test
    fun aChooseStepStartsWithNothingPickedAndAnswersWithThePick() {
        val step = QuestionFixtures.choose
        assertEquals(Draft.Chosen(null), StepBinding.initialDraft(step))
        assertNull(StepBinding.answerFor(step, Draft.Chosen(null)))
        assertEquals(Answer.Chosen("same"), StepBinding.answerFor(step, Draft.Chosen("same")))
        assertFalse(StepBinding.answersOnGesture(step))
    }

    @Test
    fun aWrongPickIsMarkedAndExplained() {
        val step = QuestionFixtures.choose
        val check = Check(correct = false, wrongIds = setOf("bigger"))
        assertEquals(mapOf("bigger" to Mark.Wrong), StepBinding.marksFor(step, check))
        assertEquals("why bigger", StepBinding.mistakeFor(step, check)?.explain?.en)
        assertEquals(mapOf("bigger" to Mark.Critical), StepBinding.marksFor(step.copy(critical = true), check))
    }

    @Test
    fun aSwipeIsCheckedOnlyOnceEveryCardIsSorted() {
        val step = QuestionFixtures.swipe
        assertNull(StepBinding.answerFor(step, Draft.Placed(mapOf("wet-hands" to "danger"))))
        val all = Draft.Placed(step.placement)
        assertEquals(Answer.Placed(step.placement), StepBinding.answerFor(step, all))
        assertEquals(
            "why power-off",
            StepBinding.mistakeFor(step, Check(correct = false, wrongIds = setOf("power-off")))?.explain?.en,
        )
    }

    @Test
    fun aSessionRetriesAWrongPickInPracticeOnly() {
        val practice = PracticeSession(Fixtures.procedure(listOf(QuestionFixtures.choose)), Mode.Practice, { 0L })
        practice.edit(Draft.Chosen("wire"))
        practice.submitDraft("choose")
        assertTrue(practice.showingMistake)
        assertEquals(mapOf("wire" to Mark.Wrong), practice.marks)
        practice.edit(Draft.Chosen("same"))
        practice.submitDraft("choose")
        assertTrue(practice.finished)
        val exam = PracticeSession(Fixtures.procedure(listOf(QuestionFixtures.choose)), Mode.Exam, { 0L })
        exam.edit(Draft.Chosen("wire"))
        exam.submitDraft("choose")
        assertTrue(exam.finished)
        assertTrue(exam.marks.isEmpty())
    }

    @Test
    fun theMatchColumnIsMixedTheSameWayEveryTime() {
        val step = QuestionFixtures.match
        val right = StepItems.matchTargets(step, "en").map { it.id }
        assertEquals(right, StepItems.matchTargets(step, "en").map { it.id })
        assertEquals(step.targets.map { it.id }.toSet(), right.toSet())
        val partners = step.pieces.map { step.placement.getValue(it.id) }
        for (index in partners.indices) {
            assertNotEquals(partners[index], right[index], "row $index is across from its partner")
        }
    }

    @Test
    fun mixingNeverLeavesAnIdInPlace() {
        for (n in 2..8) {
            val ids = (1..n).map { "id-$it" }
            val mixed = StepItems.mixed(ids)
            assertEquals(ids.toSet(), mixed.toSet())
            for (index in ids.indices) assertNotEquals(ids[index], mixed[index], "$n ids")
        }
        assertEquals(listOf("only"), StepItems.mixed(listOf("only")))
    }

    @Test
    fun joiningKeepsEveryItemToOneLine() {
        val pairs = mapOf("a" to "x", "b" to "y")
        assertEquals(mapOf("a" to "y"), joined(pairs, "a", "y"))
        assertEquals(mapOf("b" to "y"), joined(pairs, "a", "x"))
        assertEquals(mapOf("a" to "x", "b" to "y", "c" to "z"), joined(pairs, "c", "z"))
    }

    @Test
    fun aCardLandsOnAPileOnlyPastTheThreshold() {
        assertEquals(0, swipeSide(20f, 400f))
        assertEquals(-1, swipeSide(-150f, 400f))
        assertEquals(1, swipeSide(150f, 400f))
        assertEquals(0, swipeSide(150f, 0f))
    }
}
