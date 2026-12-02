package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Status
import io.github.me7aben.knack.engine.Verdict
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.Scoring
import io.github.me7aben.knack.ui.feedback.FeedbackSink
import io.github.me7aben.knack.ui.interaction.Mark

/**
 * The panel shown over the step after an answer, until the learner taps Continue (or Retry). It is
 * screen state only: the engine already moved on (or stayed), so the trace does not change.
 */
sealed interface StepFeedback {
    val stepId: String

    /** Practice: a right answer; [streak] counts right answers in a row. */
    data class Correct(
        override val stepId: String,
        val streak: Int,
    ) : StepFeedback

    /** Practice: a wrong answer; the learner retries the step. */
    data class Mistake(
        override val stepId: String,
    ) : StepFeedback

    /** Practice: a wrong answer on a critical step. */
    data class Critical(
        override val stepId: String,
    ) : StepFeedback

    /** Exam: the answer is recorded, right or wrong, without saying which until the result. */
    data class Saved(
        override val stepId: String,
    ) : StepFeedback
}

/**
 * One practice on screen: the engine state, the learner's draft for the current step and what the
 * last answer marked. Every action goes through [Engine.reduce]; after each one the new engine
 * events become feedback events on [feedback] (see [StepBinding.feedbackEvents]).
 *
 * After each answer the screen pauses on the answered step: [stepFeedback] says which panel to
 * show and [displayedStep] keeps that step (and its draft) on screen, frozen, until
 * [continueAfterFeedback]. The engine is not held back, so traces and scores are unchanged.
 *
 * Plain Compose state with no coroutines, so it works the same in a composition and in a test.
 * [clock] gives the time in milliseconds; tests pass a fake one.
 */
@Stable
class PracticeSession(
    procedure: Procedure,
    val mode: Mode,
    private val clock: () -> Long,
    private val feedback: FeedbackSink = FeedbackSink {},
) {
    var state: PracticeState by mutableStateOf(Engine.reduce(Engine.newPractice(procedure, mode), start()))
        private set

    var draft: Draft by mutableStateOf(state.currentStep?.let(StepBinding::initialDraft) ?: Draft.Gesture)
        private set

    /** True while the last wrong answer is shown; editing the draft or retrying hides it. */
    var showingMistake: Boolean by mutableStateOf(false)
        private set

    /** The panel to show after the last answer, or null while the learner is working on a step. */
    var stepFeedback: StepFeedback? by mutableStateOf(null)
        private set

    /** Right answers in a row (practice); a wrong answer resets it. */
    var streak: Int by mutableStateOf(0)
        private set

    private var frozenStep: Step? by mutableStateOf(null)
    private var frozenDraft: Draft? by mutableStateOf(null)

    /** The step to draw: the answered one while its panel shows (and after the last one), else the current one. */
    val displayedStep: Step?
        get() = if (stepFeedback != null || finished) frozenStep ?: step else step

    /** The draft to draw with [displayedStep]. */
    val displayedDraft: Draft
        get() = if (stepFeedback != null || finished) frozenDraft ?: draft else draft

    /** The 0-based position of [displayedStep] in the procedure. */
    val displayedIndex: Int
        get() = procedure.steps.indexOfFirst { it.id == displayedStep?.id }.coerceAtLeast(0)

    /** The practice is over and its last panel was dismissed: time for the result. */
    val completed: Boolean get() = finished && stepFeedback == null

    val procedure: Procedure get() = state.procedure

    /** The step on screen, or null once the practice is finished. */
    val step: Step? get() = state.currentStep

    val finished: Boolean get() = state.status == Status.Finished

    val score: Score get() = Scoring.score(state)

    /** True while a critical mistake pauses the step (practice mode); the learner must retry. */
    val criticalPause: Boolean
        get() = showingMistake && state.lastVerdict == Verdict.CriticalWrong

    val marks: Map<String, Mark>
        get() = step?.takeIf { showingMistake }?.let { StepBinding.marksFor(it, state.lastCheck) }.orEmpty()

    val mistake: Mistake?
        get() = step?.takeIf { showingMistake }?.let { StepBinding.mistakeFor(it, state.lastCheck) }

    /** The hint button is offered in practice mode, when the step has a hint that is not shown yet. */
    val canShowHint: Boolean
        get() = mode == Mode.Practice && step?.hint != null && !state.hintVisible

    /** The answer the draft would submit now, or null while it is incomplete. */
    val pendingAnswer: Answer?
        get() = step?.let { StepBinding.answerFor(it, draft) }

    private fun start() = PracticeAction.Start(clock())

    /** The learner changed the draft: it replaces the old one and hides the last mistake. */
    fun edit(newDraft: Draft) {
        draft = newDraft
        showingMistake = false
    }

    /** Dismisses the critical pause so the learner can try the step again. */
    fun retry() {
        showingMistake = false
    }

    /**
     * The learner tapped Continue (or Retry) on the panel. After a right answer or in an exam the
     * next step shows; after a mistake the same step stays, with its marks; after a critical mistake
     * the pause is lifted too.
     */
    fun continueAfterFeedback() {
        if (stepFeedback is StepFeedback.Critical) retry()
        stepFeedback = null
    }

    /** Submits the draft of the step [stepId] (check button). Does nothing while it is incomplete. */
    fun submitDraft(stepId: String) {
        pendingAnswer?.let { submit(stepId, it) }
    }

    /**
     * Submits [answer] for the step [stepId], the step the control was drawn for. A second tap that
     * lands after the step changed still carries the old id, so the engine ignores it instead of
     * judging it against the next step.
     */
    fun submit(
        stepId: String,
        answer: Answer,
    ) = dispatch(PracticeAction.Submit(stepId, answer, clock()))

    fun showHint() = dispatch(PracticeAction.ShowHint(clock()))

    private fun dispatch(action: PracticeAction) {
        val before = state
        val after = Engine.reduce(before, action)
        if (after == before) return
        val answered = before.currentStep
        val draftBefore = draft
        state = after
        val next = after.currentStep
        val moved = next?.id != answered?.id
        if (moved) {
            draft = next?.let(StepBinding::initialDraft) ?: Draft.Gesture
        }
        if (action is PracticeAction.Submit && answered != null) {
            showingMistake = !moved && after.lastCheck?.correct == false
            frozenStep = answered
            frozenDraft = draftBefore
            // Exploring is not a question: it moves on without a verdict and leaves the streak alone.
            val explored = answered is Step.Explore
            if (!explored) streak = if (after.lastVerdict == Verdict.Correct) streak + 1 else 0
            stepFeedback = if (explored) null else feedbackFor(answered.id, after.lastVerdict)
        }
        StepBinding.feedbackEvents(before, after).forEach(feedback::onEvent)
    }

    private fun feedbackFor(
        stepId: String,
        verdict: Verdict?,
    ): StepFeedback =
        when {
            mode == Mode.Exam -> StepFeedback.Saved(stepId)
            verdict == Verdict.Correct -> StepFeedback.Correct(stepId, streak)
            verdict == Verdict.CriticalWrong -> StepFeedback.Critical(stepId)
            else -> StepFeedback.Mistake(stepId)
        }
}
