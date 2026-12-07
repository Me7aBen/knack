package io.github.me7aben.knack.engine

import io.github.me7aben.knack.model.Step
import kotlin.math.abs

/**
 * The result of checking one answer. Besides right or wrong it says *what* was wrong, so the UI can
 * mark those elements and the buddy can explain them instead of only saying "try again".
 */
data class Check(
    val correct: Boolean,
    /** Ids of the items, zones or pieces that are wrong or missing. Empty when correct. */
    val wrongIds: Set<String> = emptySet(),
    /**
     * For values: how far the answer is from the accepted range (negative = too low, positive = too
     * high, 0 inside). Null for the step types without a value.
     */
    val delta: Double? = null,
)

/** Checks answers against steps. Pure functions. */
object Checker {
    /** Checks [answer] for [step]. Throws IllegalArgumentException if the answer type does not match. */
    fun check(
        step: Step,
        answer: Answer,
    ): Check =
        when (step) {
            is Step.Order -> order(step, answer.expect<Answer.Ordered>(step))
            is Step.TapZone -> tapZone(step, answer.expect<Answer.Tapped>(step))
            is Step.TapSequence -> sequence(step, answer.expect<Answer.TappedSequence>(step))
            is Step.DragToTarget -> placement(step, answer.expect<Answer.Placed>(step))
            is Step.SetValue -> value(step, answer.expect<Answer.Value>(step))
            is Step.Hold -> hold(step, answer.expect<Answer.Released>(step))
            is Step.Checklist -> checklist(step, answer.expect<Answer.Checked>(step))
            is Step.Choose -> choose(step, answer.expect<Answer.Chosen>(step))
            is Step.Explore -> explore(step, answer.expect<Answer.Explored>(step))
        }

    private inline fun <reified T : Answer> Answer.expect(step: Step): T =
        requireNotNull(this as? T) {
            "Step ${step.id} (${step::class.simpleName}) cannot take ${this::class.simpleName}"
        }

    /** Items not in their place, plus missing ones. */
    private fun order(
        step: Step.Order,
        answer: Answer.Ordered,
    ): Check {
        val misplaced =
            step.correctOrder.filterIndexedTo(mutableSetOf()) { index, id -> answer.itemIds.getOrNull(index) != id }
        return Check(misplaced.isEmpty(), misplaced)
    }

    private fun tapZone(
        step: Step.TapZone,
        answer: Answer.Tapped,
    ): Check =
        if (answer.zoneId in
            step.correctZoneIds
        ) {
            Check(correct = true)
        } else {
            Check(correct = false, wrongIds = setOf(answer.zoneId))
        }

    /** Taps that do not match the expected zone at their position; a short path also misses the rest. */
    private fun sequence(
        step: Step.TapSequence,
        answer: Answer.TappedSequence,
    ): Check {
        val wrongTaps =
            answer.zoneIds.filterIndexedTo(mutableSetOf()) { index, id -> step.correctSequence.getOrNull(index) != id }
        val missing = step.correctSequence.drop(answer.zoneIds.size)
        val wrong = wrongTaps + missing
        return Check(wrong.isEmpty(), wrong)
    }

    /** Pieces on the wrong target or not placed. */
    private fun placement(
        step: Step.DragToTarget,
        answer: Answer.Placed,
    ): Check {
        val wrong =
            step.placement
                .filterTo(
                    mutableMapOf(),
                ) { (piece, target) -> answer.pieceToTarget[piece] != target }
                .keys
        val extra = answer.pieceToTarget.keys - step.placement.keys
        val all = wrong + extra
        return Check(all.isEmpty(), all)
    }

    /** Inside target ± tolerance (edges included). */
    private fun value(
        step: Step.SetValue,
        answer: Answer.Value,
    ): Check {
        val low = step.target - step.tolerance
        val high = step.target + step.tolerance
        val delta =
            when {
                answer.value < low -> answer.value - low
                answer.value > high -> answer.value - high
                else -> 0.0
            }
        return Check(delta == 0.0 || abs(delta) < EPSILON, delta = delta)
    }

    /** Released inside the window (edges included). */
    private fun hold(
        step: Step.Hold,
        answer: Answer.Released,
    ): Check {
        val delta =
            when {
                answer.fraction < step.windowStart -> (answer.fraction - step.windowStart).toDouble()
                answer.fraction > step.windowEnd -> (answer.fraction - step.windowEnd).toDouble()
                else -> 0.0
            }
        return Check(delta == 0.0, delta = delta)
    }

    /** Every item checked; the unchecked ones are wrong. */
    private fun checklist(
        step: Step.Checklist,
        answer: Answer.Checked,
    ): Check {
        val missing = step.items.mapTo(mutableSetOf()) { it.id } - answer.itemIds
        return Check(missing.isEmpty(), missing)
    }

    /** One of the right options; a wrong pick is the wrong id, so its `explain` can be shown. */
    private fun choose(
        step: Step.Choose,
        answer: Answer.Chosen,
    ): Check =
        if (answer.optionId in
            step.correctOptionIds
        ) {
            Check(correct = true)
        } else {
            Check(correct = false, wrongIds = setOf(answer.optionId))
        }

    /** Every point opened; the unopened ones are missing. */
    private fun explore(
        step: Step.Explore,
        answer: Answer.Explored,
    ): Check {
        val missing = step.points.mapTo(mutableSetOf()) { it.id } - answer.pointIds
        return Check(missing.isEmpty(), missing)
    }

    /** Values that differ by less than this are equal (floating point noise from dials). */
    private const val EPSILON = 1e-9
}
