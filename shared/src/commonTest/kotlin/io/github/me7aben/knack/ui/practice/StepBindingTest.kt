package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Check
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.interaction.Mark
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StepBindingTest {
    private fun started(
        mode: Mode,
        vararg steps: io.github.me7aben.knack.model.Step,
    ): PracticeState =
        Engine.reduce(Engine.newPractice(Fixtures.procedure(steps.toList()), mode), PracticeAction.Start(0))

    private fun PracticeState.submit(
        answer: Answer,
        at: Long = 1_000,
    ) = Engine.reduce(this, PracticeAction.Submit(currentStep!!.id, answer, at))

    @Test
    fun everyStepTypeHasADraftThatBecomesItsAnswer() {
        Fixtures.allSteps.zip(Fixtures.rightAnswers).forEach { (step, right) ->
            val draft =
                when (right) {
                    is Answer.Ordered -> Draft.Ordered(right.itemIds)
                    is Answer.TappedSequence -> Draft.Path(right.zoneIds)
                    is Answer.Placed -> Draft.Placed(right.pieceToTarget)
                    is Answer.Value -> Draft.Value(right.value)
                    is Answer.Checked -> Draft.Checked(right.itemIds)
                    is Answer.Chosen -> Draft.Chosen(right.optionId)
                    is Answer.Explored ->
                        Draft.Explored(IntroTour(right.pointIds.toList(), right.pointIds, right.pointIds.firstOrNull()))
                    is Answer.Tapped, is Answer.Released -> Draft.Gesture
                }
            val answer =
                when (right) {
                    is Answer.Tapped -> StepBinding.tapped(right.zoneId)
                    is Answer.Released -> StepBinding.released(right.fraction)
                    else -> StepBinding.answerFor(step, draft)
                }
            assertEquals(right, answer, "step ${step.id}")
            assertTrue(Engine.isCorrect(step, answer!!), "step ${step.id}")
        }
    }

    @Test
    fun initialDraftsStartEmptyOrInThePackageOrder() {
        assertEquals(Draft.Ordered(listOf("a", "b", "c")), StepBinding.initialDraft(Fixtures.order))
        assertEquals(Draft.Checked(emptySet()), StepBinding.initialDraft(Fixtures.checklist))
        assertEquals(Draft.Value(0.0), StepBinding.initialDraft(Fixtures.setValue))
        assertEquals(Draft.Gesture, StepBinding.initialDraft(Fixtures.hold))
    }

    @Test
    fun incompleteDraftsCannotBeSubmitted() {
        assertNull(StepBinding.answerFor(Fixtures.tapSequence, Draft.Path(listOf("n1"))))
        assertNull(StepBinding.answerFor(Fixtures.dragToTarget, Draft.Placed(mapOf("joint1" to "good"))))
        assertNull(StepBinding.answerFor(Fixtures.order, Draft.Checked(emptySet())), "wrong draft type")
    }

    @Test
    fun gestureStepsAnswerWithoutACheckButton() {
        val onGesture = Fixtures.allSteps.filter(StepBinding::answersOnGesture).map { it.id }
        assertEquals(listOf("tap", "sequence", "hold"), onGesture)
    }

    @Test
    fun wrongIdsBecomeMarksAndCriticalStepsMarkCritical() {
        val check = Check(correct = false, wrongIds = setOf("b", "c"))
        assertEquals(mapOf("b" to Mark.Wrong, "c" to Mark.Wrong), StepBinding.marksFor(Fixtures.order, check))
        val critical = Fixtures.order.copy(critical = true)
        assertEquals(setOf(Mark.Critical), StepBinding.marksFor(critical, check).values.toSet())
        assertEquals(
            mapOf("hold" to Mark.Critical),
            StepBinding.marksFor(Fixtures.hold, Check(correct = false, delta = -0.2)),
            "single controls are marked under the step id",
        )
        assertEquals(emptyMap(), StepBinding.marksFor(Fixtures.order, Check(correct = true)))
        assertEquals(emptyMap(), StepBinding.marksFor(Fixtures.order, null))
    }

    @Test
    fun aMistakeUsesTheExplainOfTheFirstWrongElement() {
        val explained =
            Fixtures.order.copy(
                items =
                    listOf(
                        Choice("a", LocalizedText("a")),
                        Choice("b", LocalizedText("b"), explain = LocalizedText("b goes second")),
                        Choice("c", LocalizedText("c"), explain = LocalizedText("c goes last")),
                    ),
            )
        val mistake = StepBinding.mistakeFor(explained, Check(correct = false, wrongIds = setOf("c", "b")))
        assertEquals("b goes second", mistake?.explain?.en)
        assertEquals(-5.0, StepBinding.mistakeFor(Fixtures.setValue, Check(correct = false, delta = -5.0))?.delta)
        assertNull(StepBinding.mistakeFor(Fixtures.order, Check(correct = true)))
    }

    @Test
    fun aWrongAnswerStillOnScreenSoundsThroughItsMarksOnly() {
        val start = started(Mode.Practice, Fixtures.order, Fixtures.checklist)
        val wrong = start.submit(Answer.Ordered(listOf("b", "a", "c")))
        assertEquals(emptyList(), StepBinding.feedbackEvents(start, wrong))
    }

    @Test
    fun hintsAndFinishedStepsBecomeFeedback() {
        val start = started(Mode.Practice, Fixtures.order, Fixtures.checklist)
        val hinted = Engine.reduce(start, PracticeAction.ShowHint(500))
        assertEquals(listOf(FeedbackEvent.Hint), StepBinding.feedbackEvents(start, hinted))
        val stepDone = hinted.submit(Fixtures.rightAnswers[0])
        assertEquals(listOf(FeedbackEvent.StepComplete), StepBinding.feedbackEvents(hinted, stepDone))
        val finished = stepDone.submit(Answer.Checked(setOf("x", "y")), at = 2_000)
        assertEquals(
            listOf(FeedbackEvent.PracticeComplete),
            StepBinding.feedbackEvents(stepDone, finished),
            "the last step finishes the practice instead of sounding as a step",
        )
    }

    @Test
    fun examMistakesHaveNoMarksOnScreenSoTheySoundHere() {
        val start = started(Mode.Exam, Fixtures.order, Fixtures.hold, Fixtures.checklist)
        val wrong = start.submit(Answer.Ordered(listOf("c", "b", "a")))
        assertEquals(listOf(FeedbackEvent.Error), StepBinding.feedbackEvents(start, wrong))
        val critical = wrong.submit(Answer.Released(0.1f), at = 2_000)
        assertEquals(listOf(FeedbackEvent.Critical), StepBinding.feedbackEvents(wrong, critical))
    }

    @Test
    fun aCriticalMistakeInPracticeSoundsHereBecauseTheBenchPauses() {
        val start = started(Mode.Practice, Fixtures.hold, Fixtures.checklist)
        val critical = start.submit(Answer.Released(0.2f))
        assertEquals(listOf(FeedbackEvent.Critical), StepBinding.feedbackEvents(start, critical))
    }

    @Test
    fun thePlugSceneFillsSlotsAndAnswersWhenTheLastWireIsSeated() {
        val wires = (1..8).map { Choice("w$it", LocalizedText("w$it")) }
        val plug = Fixtures.order.copy(items = wires, correctOrder = wires.map { it.id }, scene = Scenes.RJ45_PLUG)
        assertEquals(Draft.Slots(List(8) { null }), StepBinding.initialDraft(plug))
        assertTrue(StepBinding.answersOnGesture(plug), "seating the last wire answers, no check button")
        assertNull(StepBinding.answerFor(plug, Draft.Slots(wires.map { it.id }.dropLast(1) + null)))
        assertEquals(Answer.Ordered(wires.map { it.id }), StepBinding.answerFor(plug, Draft.Slots(wires.map { it.id })))
        assertTrue(!StepBinding.answersOnGesture(Fixtures.order), "without a scene the order keeps its check button")
    }

    @Test
    fun aWrongFullPathIsReplacedByTheNextTapNotGrown() {
        val sequence = Fixtures.tapSequence
        val wrong = listOf("n2", "n1", "n3")
        assertEquals(listOf("n1"), StepBinding.extendPath(sequence, wrong, "n1"), "a full path starts over")
        assertEquals(listOf("n1", "n3"), StepBinding.extendPath(sequence, listOf("n1"), "n3"), "a short path grows")
    }

    @Test
    fun eachRetryOfATapSequenceCountsAsOneMistakeOnly() {
        var state = started(Mode.Practice, Fixtures.tapSequence, Fixtures.checklist)
        var path = emptyList<String>()
        for (id in listOf("n2", "n1", "n3", "n1", "n3", "n2")) {
            path = StepBinding.extendPath(Fixtures.tapSequence, path, id)
            StepBinding.answerFor(Fixtures.tapSequence, Draft.Path(path))?.let { state = state.submit(it) }
        }
        assertEquals(1, state.results.single().errors, "one wrong attempt, then the right one; no extra taps counted")
    }
}
