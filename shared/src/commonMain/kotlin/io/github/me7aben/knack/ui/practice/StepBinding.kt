package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Check
import io.github.me7aben.knack.engine.PracticeEvent
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.engine.Verdict
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.TapZone

/**
 * What the learner has built on the current step and not submitted yet. Each step type has one
 * draft type; [StepBinding.answerFor] turns it into the engine's [Answer].
 */
sealed interface Draft {
    data class Ordered(
        val itemIds: List<String>,
    ) : Draft

    /** An order step on a scene with slots (the RJ45 plug): the item in each slot, null while empty. */
    data class Slots(
        val itemIds: List<String?>,
    ) : Draft

    /** Tap-zone and hold steps answer on the gesture itself, so they keep nothing in between. */
    data object Gesture : Draft

    data class Path(
        val zoneIds: List<String>,
    ) : Draft

    data class Placed(
        val pieceToTarget: Map<String, String>,
    ) : Draft

    data class Value(
        val value: Double,
    ) : Draft

    data class Checked(
        val itemIds: Set<String>,
    ) : Draft

    /** An explore step: the points opened so far and the one showing. */
    data class Explored(
        val tour: IntroTour,
    ) : Draft

    /** A choose step: the option picked so far, null before the first pick. */
    data class Chosen(
        val optionId: String?,
    ) : Draft
}

/** Why the last answer was wrong, in the package's own words when it has them. */
data class Mistake(
    /** The `explain` text of the first wrong element, if the package wrote one. */
    val explain: LocalizedText?,
    /** For value steps: negative when the answer was too low, positive when too high. */
    val delta: Double?,
)

/**
 * The mapping between procedure steps and the interaction components. Pure functions: no Compose
 * state, no clock, so the same step always maps the same way on every platform and in tests.
 */
object StepBinding {
    /**
     * The draft a step starts with: the items as the package lists them (or empty slots on a scene),
     * nothing checked, the dial at min.
     */
    fun initialDraft(step: Step): Draft =
        when (step) {
            is Step.Order ->
                if (step.scene ==
                    Scenes.RJ45_PLUG
                ) {
                    Draft.Slots(List(step.items.size) { null })
                } else {
                    Draft.Ordered(step.items.map { it.id })
                }
            is Step.TapZone, is Step.Hold -> Draft.Gesture
            is Step.TapSequence -> Draft.Path(emptyList())
            is Step.DragToTarget -> Draft.Placed(emptyMap())
            is Step.SetValue -> Draft.Value(step.min)
            is Step.Checklist -> Draft.Checked(emptySet())
            is Step.Choose -> Draft.Chosen(null)
            is Step.Explore -> Draft.Explored(IntroTour(step.points.map { it.id }))
        }

    /**
     * True for steps answered by the gesture itself (a tap, a release, the last tap of a path, the
     * last wire seated on a scene); the others are submitted with a check button.
     */
    fun answersOnGesture(step: Step): Boolean =
        step is Step.TapZone ||
            step is Step.Hold ||
            step is Step.TapSequence ||
            (step is Step.Order && step.scene != null)

    /**
     * The answer [draft] gives for [step], or null while it cannot be submitted yet (a path shorter
     * than the expected one, a piece not placed). Gesture steps build their answer with [tapped] or
     * [released] instead.
     */
    fun answerFor(
        step: Step,
        draft: Draft,
    ): Answer? =
        when {
            step is Step.Order -> orderAnswer(draft)
            step is Step.TapSequence && draft is Draft.Path ->
                draft.zoneIds.takeIf { it.size >= step.correctSequence.size }?.let(Answer::TappedSequence)
            step is Step.SetValue && draft is Draft.Value -> Answer.Value(draft.value)
            step is Step.Checklist && draft is Draft.Checked -> Answer.Checked(draft.itemIds)
            else -> questionAnswer(step, draft)
        }

    /** A tile order, or a full set of slots read from pin 1; null while a slot is empty. */
    private fun orderAnswer(draft: Draft): Answer? =
        when (draft) {
            is Draft.Ordered -> Answer.Ordered(draft.itemIds)
            is Draft.Slots ->
                draft.itemIds
                    .takeIf { ids ->
                        ids.all { it != null }
                    }?.let { Answer.Ordered(it.filterNotNull()) }
            else -> null
        }

    /**
     * The path after tapping [zoneId] on a tap-sequence step. A path already as long as the expected
     * one was submitted (and was wrong, or the step would have moved on), so the tap starts a new
     * path instead of growing the old one: every attempt has the expected length.
     */
    fun extendPath(
        step: Step.TapSequence,
        path: List<String>,
        zoneId: String,
    ): List<String> = (if (path.size >= step.correctSequence.size) emptyList() else path) + zoneId

    fun tapped(zoneId: String): Answer = Answer.Tapped(zoneId)

    fun released(fraction: Float): Answer = Answer.Released(fraction)

    /**
     * The marks for the elements of [step] after [check]: every wrong id gets [Mark.Wrong], or
     * [Mark.Critical] on a critical step. Steps with a single control (value, hold) mark it under the
     * step id. Nothing is marked when there is no check or it was right.
     */
    fun marksFor(
        step: Step,
        check: Check?,
    ): Map<String, Mark> {
        if (check == null || check.correct) return emptyMap()
        val mark = if (step.critical) Mark.Critical else Mark.Wrong
        return if (step is Step.SetValue || step is Step.Hold) {
            mapOf(step.id to mark)
        } else {
            check.wrongIds.associateWith { mark }
        }
    }

    /** What to tell the learner about [check] on [step]; null when it was right. */
    fun mistakeFor(
        step: Step,
        check: Check?,
    ): Mistake? {
        if (check == null || check.correct) return null
        val explains: Map<String, LocalizedText?> =
            when (step) {
                is Step.Order -> step.items.associate { it.id to it.explain }
                is Step.DragToTarget -> step.pieces.associate { it.id to it.explain }
                is Step.Checklist -> step.items.associate { it.id to it.explain }
                is Step.TapZone -> step.zones.associate { it.id to it.explain }
                is Step.TapSequence -> step.zones.associate { it.id to it.explain }
                is Step.Choose -> step.options.associate { it.id to it.explain }
                is Step.Explore -> step.points.associate { it.id to it.explain }
                is Step.SetValue, is Step.Hold -> emptyMap()
            }
        val explain = check.wrongIds.sorted().firstNotNullOfOrNull { explains[it] }
        return Mistake(explain, check.delta)
    }

    /**
     * The feedback events for going from [before] to [after], read from the engine's new events
     * (see the hook described on `FeedbackSink`):
     * - a hint shown → [FeedbackEvent.Hint];
     * - a step done → [FeedbackEvent.StepComplete], or [FeedbackEvent.PracticeComplete] when it was the last;
     * - a wrong answer whose marks are not on screen → [FeedbackEvent.Error], or
     *   [FeedbackEvent.Critical] on a critical step. That happens in exam mode (the engine moves on
     *   at once) and after a critical answer in practice mode (the frame pauses the bench, so the
     *   marked component is not drawn). A wrong answer that stays marked on screen sounds through the
     *   component itself, so it adds nothing here.
     */
    fun feedbackEvents(
        before: PracticeState,
        after: PracticeState,
    ): List<FeedbackEvent> {
        val new = after.events.drop(before.events.size)
        val finished = new.any { it is PracticeEvent.Finished }
        return new.mapNotNull { event ->
            when (event) {
                is PracticeEvent.HintShown -> FeedbackEvent.Hint
                is PracticeEvent.Answered -> unmarkedVerdict(event, after)
                is PracticeEvent.StepDone -> if (finished) null else FeedbackEvent.StepComplete.takeIf { event.passed }
                is PracticeEvent.Finished -> FeedbackEvent.PracticeComplete
                is PracticeEvent.Started -> null
            }
        }
    }

    private fun unmarkedVerdict(
        event: PracticeEvent.Answered,
        after: PracticeState,
    ): FeedbackEvent? {
        val stillOnStep = after.currentStep?.id == event.stepId
        return when {
            event.verdict == Verdict.Correct -> null
            event.verdict == Verdict.CriticalWrong -> FeedbackEvent.Critical
            stillOnStep -> null
            else -> FeedbackEvent.Error
        }
    }
}

/** The answer of a drag, choose or explore step; null while it is incomplete. */
private fun questionAnswer(
    step: Step,
    draft: Draft,
): Answer? =
    when {
        step is Step.DragToTarget && draft is Draft.Placed ->
            draft.pieceToTarget.takeIf { it.keys.containsAll(step.pieces.map { p -> p.id }) }?.let(Answer::Placed)
        step is Step.Choose && draft is Draft.Chosen -> draft.optionId?.let(Answer::Chosen)
        step is Step.Explore && draft is Draft.Explored ->
            draft.tour.takeIf { it.allSeen }?.let { Answer.Explored(it.seen) }
        else -> null
    }
