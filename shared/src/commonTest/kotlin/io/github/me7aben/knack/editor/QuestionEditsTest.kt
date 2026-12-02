package io.github.me7aben.knack.editor

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.QuestionFixtures
import io.github.me7aben.knack.model.ProcedureValidator
import io.github.me7aben.knack.model.Step
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class QuestionEditsTest {
    private fun valid(step: Step) = ProcedureValidator.validate(Fixtures.procedure(listOf(step))).isEmpty()

    @Test
    fun labelsAndExplanationsAreEditedInOneLanguage() {
        val swipe = QuestionFixtures.swipe
        val renamed = QuestionEdits.setLabel(swipe, QuestionList.Targets, 0, "es", "Peligro")
        val pile = assertIs<Step.DragToTarget>(renamed).targets[0]
        assertEquals("danger", pile.label.en)
        assertEquals("Peligro", pile.label.es)
        val explained = QuestionEdits.setExplain(swipe, QuestionList.Pieces, 1, "en", "Power off is the safe way")
        assertEquals("Power off is the safe way", assertIs<Step.DragToTarget>(explained).pieces[1].explain?.en)
        val cleared = QuestionEdits.setExplain(explained, QuestionList.Pieces, 1, "en", " ")
        assertNull(assertIs<Step.DragToTarget>(cleared).pieces[1].explain)
    }

    @Test
    fun aCardMovesToTheOtherPile() {
        val moved = assertIs<Step.DragToTarget>(QuestionEdits.setPile(QuestionFixtures.swipe, 1, 0))
        assertEquals("danger", moved.placement["power-off"])
        assertEquals(QuestionFixtures.swipe, QuestionEdits.setPile(QuestionFixtures.swipe, 1, 5))
    }

    @Test
    fun aNewCardGoesOnTheLeftPileAndRemovingItKeepsTheStepValid() {
        val added = assertIs<Step.DragToTarget>(QuestionEdits.add(QuestionFixtures.swipe, "Wet floor"))
        assertEquals(4, added.pieces.size)
        assertEquals("danger", added.placement[added.pieces.last().id])
        assertEquals(true, valid(added))
        val removed = assertIs<Step.DragToTarget>(QuestionEdits.remove(added, 0))
        assertEquals(null, removed.placement["wet-hands"])
        assertEquals(true, valid(removed))
    }

    @Test
    fun pairsAreAddedAndRemovedWithBothSides() {
        val added = assertIs<Step.DragToTarget>(QuestionEdits.add(QuestionFixtures.match, "Tester"))
        assertEquals(4, added.targets.size)
        assertEquals(true, valid(added))
        val removed = assertIs<Step.DragToTarget>(QuestionEdits.remove(added, 0))
        assertEquals(listOf("check-pins", "remove-jacket", "match-1"), removed.targets.map { it.id })
        assertEquals(true, valid(removed))
    }

    @Test
    fun theRightAnswerCanBeChangedAndAnswersAdded() {
        val choose = QuestionFixtures.choose
        val switched = assertIs<Step.Choose>(QuestionEdits.setCorrect(choose, 2))
        assertEquals(setOf("wire"), switched.correctOptionIds)
        val added = assertIs<Step.Choose>(QuestionEdits.add(switched, "A thicker cable"))
        assertEquals(4, added.options.size)
        assertEquals(setOf("wire"), added.correctOptionIds)
        assertEquals(true, valid(added))
        val removedRight = assertIs<Step.Choose>(QuestionEdits.remove(added, 2))
        assertEquals(emptySet(), removedRight.correctOptionIds)
    }

    @Test
    fun editsThatDoNotFitTheStepLeaveItAsItWas() {
        assertNull(QuestionEdits.choices(Fixtures.checklist, QuestionList.Options))
        assertEquals(Fixtures.checklist, QuestionEdits.add(Fixtures.checklist, "x"))
        assertEquals(Fixtures.checklist, QuestionEdits.setLabel(Fixtures.checklist, QuestionList.Pieces, 0, "en", "x"))
        assertEquals(QuestionFixtures.choose, QuestionEdits.setPile(QuestionFixtures.choose, 0, 0))
    }

    @Test
    fun theNewQuestionStepsAreValidAndTyped() {
        val base = Fixtures.procedure(listOf(Fixtures.checklist))
        val kinds = listOf(NewStep.Swipe, NewStep.Match, NewStep.Choose)
        val steps = kinds.map { KitEdits.addStep(base, it, "Do it", "Thing", "Sí", "No").steps.last() }
        assertEquals(listOf("swipe", "match", null), steps.map { (it as? Step.DragToTarget)?.scene })
        assertEquals("Sí", assertIs<Step.DragToTarget>(steps[0]).targets[0].label.en)
        assertIs<Step.Choose>(steps[2])
        steps.forEach { assertEquals(true, valid(it), "$it") }
    }
}
