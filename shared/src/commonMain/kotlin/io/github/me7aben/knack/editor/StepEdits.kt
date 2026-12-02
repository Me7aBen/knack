package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.practice.StepItems

/** Edits of one step, as the step cards make them: its texts, whether it is critical, its list and numbers. */
object StepEdits {
    fun setInstruction(
        step: Step,
        language: String,
        value: String,
    ): Step = step.rebuild(instruction = step.instruction.with(language, value))

    /** The hint for [language]; a blank hint removes it. */
    fun setHint(
        step: Step,
        language: String,
        value: String,
    ): Step =
        step.rebuild(
            hint =
                when {
                    value.isBlank() -> null
                    else -> (step.hint ?: text(value)).with(language, value)
                },
        )

    fun setCritical(
        step: Step,
        critical: Boolean,
    ): Step = step.rebuild(critical = critical)

    /**
     * The items a teacher writes as a list: the things to check, or the tiles to order (written in
     * the right order; the phones shuffle them). Null for steps whose answer needs a picture.
     */
    fun items(step: Step): List<Choice>? =
        when (step) {
            is Step.Checklist -> step.items
            is Step.Order ->
                step.correctOrder.mapNotNull { id -> step.items.firstOrNull { it.id == id } } +
                    step.items.filter { it.id !in step.correctOrder }
            else -> null
        }

    /** [step] with its list replaced by [items]; for an order step, the list order is the right order. */
    fun withItems(
        step: Step,
        items: List<Choice>,
    ): Step =
        when (step) {
            is Step.Checklist -> step.copy(items = items)
            // The right order is kept apart; the tiles are stored mixed, so the step never starts solved.
            is Step.Order -> {
                val right = items.map { it.id }
                val shown = StepItems.mixed(right).mapNotNull { id -> items.firstOrNull { it.id == id } }
                step.copy(items = shown, correctOrder = right)
            }
            else -> step
        }

    fun setItemLabel(
        step: Step,
        index: Int,
        language: String,
        value: String,
    ): Step {
        val items = items(step) ?: return step
        return withItems(
            step,
            items.mapIndexed { i, c ->
                if (i ==
                    index
                ) {
                    c.copy(label = c.label.with(language, value))
                } else {
                    c
                }
            },
        )
    }

    fun addItem(
        step: Step,
        label: String,
    ): Step {
        val items = items(step) ?: return step
        return withItems(step, items + Choice(freshId("item", items.map { it.id }), text(label)))
    }

    fun removeItem(
        step: Step,
        index: Int,
    ): Step {
        val items = items(step) ?: return step
        return withItems(step, items.filterIndexed { i, _ -> i != index })
    }

    fun moveItem(
        step: Step,
        index: Int,
        by: Int,
    ): Step {
        val items = items(step) ?: return step
        return withItems(step, items.moved(index, by))
    }

    /** The numbers of a value step, any of them left as it was when null. */
    fun setValues(
        step: Step.SetValue,
        min: Double? = null,
        max: Double? = null,
        target: Double? = null,
        tolerance: Double? = null,
        unit: String? = null,
    ): Step.SetValue =
        step.copy(
            min = min ?: step.min,
            max = max ?: step.max,
            target = target ?: step.target,
            tolerance = tolerance ?: step.tolerance,
            unit = unit?.ifBlank { null } ?: step.unit.takeIf { unit == null },
        )

    private fun Step.rebuild(
        instruction: LocalizedText = this.instruction,
        hint: LocalizedText? = this.hint,
        critical: Boolean = this.critical,
    ): Step =
        when (this) {
            is Step.Order -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.TapZone -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.TapSequence -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.DragToTarget -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.SetValue -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.Hold -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.Checklist -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.Choose -> copy(instruction = instruction, hint = hint, critical = critical)
            is Step.Explore -> copy(instruction = instruction, hint = hint, critical = critical)
        }
}
