package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Checker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The explore step: its rules, and that it is done once every point has been opened. */
class ExploreRulesTest {
    private fun point(
        id: String,
        x: Float = 0.5f,
        y: Float = 0.5f,
        explain: String = "What $id is",
    ) = ExplorePoint(id, LocalizedText(id, id), LocalizedText(explain, explain), x, y)

    private val explore =
        Step.Explore("look", LocalizedText("Tap each point"), listOf(point("a"), point("b"), point("c")))

    private fun codes(step: Step) = ProcedureValidator.validate(Fixtures.procedure(listOf(step))).map { it.code }

    @Test
    fun aGoodExploreStepIsValid() {
        assertEquals(emptyList(), codes(explore))
    }

    @Test
    fun itNeedsTwoToEightPoints() {
        assertEquals(listOf(ValidationCode.ExplorePointCount), codes(explore.copy(points = listOf(point("a")))))
        val nine = (1..9).map { point("p$it") }
        assertEquals(listOf(ValidationCode.ExplorePointCount), codes(explore.copy(points = nine)))
    }

    @Test
    fun pointsAreUniqueInsideTheDrawingAndExplained() {
        assertEquals(
            listOf(ValidationCode.DuplicatePointIds),
            codes(explore.copy(points = listOf(point("a"), point("a")))),
        )
        assertEquals(
            listOf(ValidationCode.PointOutsideDrawing),
            codes(explore.copy(points = listOf(point("a"), point("b", x = 1.2f)))),
        )
        assertEquals(
            listOf(ValidationCode.EmptyPointText),
            codes(explore.copy(points = listOf(point("a"), point("b", explain = " ")))),
        )
    }

    @Test
    fun itIsDoneOnlyWhenEveryPointWasOpened() {
        val some = Checker.check(explore, Answer.Explored(setOf("a", "b")))
        assertFalse(some.correct)
        assertEquals(setOf("c"), some.wrongIds)
        assertTrue(Checker.check(explore, Answer.Explored(setOf("a", "b", "c"))).correct)
    }
}
