package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step

/** Which list of a question step an edit is about. */
enum class QuestionList {
    /** The cards of a swipe step, or the left column of a match step. */
    Pieces,

    /** The two piles of a swipe step, or the right column of a match step. */
    Targets,

    /** The answers of a choose step. */
    Options,
}

/**
 * Edits of the question steps, as their cards in the step editor make them: a swipe step (cards
 * and their pile), a match step (pairs, kept one to one) and a choose step (answers and the right
 * one). Each item can say why it is wrong (`explain`). Edits that do not fit the step return it as
 * it was.
 */
object QuestionEdits {
    /** The items of [list] in [step], or null when the step has no such list. */
    fun choices(
        step: Step,
        list: QuestionList,
    ): List<Choice>? =
        when {
            step is Step.Choose && list == QuestionList.Options -> step.options
            step is Step.DragToTarget && list == QuestionList.Pieces -> step.pieces
            step is Step.DragToTarget && list == QuestionList.Targets -> step.targets
            else -> null
        }

    fun setLabel(
        step: Step,
        list: QuestionList,
        index: Int,
        language: String,
        value: String,
    ): Step = change(step, list, index) { it.copy(label = it.label.with(language, value)) }

    /** The explanation for [language]; a blank one removes it. */
    fun setExplain(
        step: Step,
        list: QuestionList,
        index: Int,
        language: String,
        value: String,
    ): Step =
        change(step, list, index) {
            it.copy(explain = if (value.isBlank()) null else (it.explain ?: text(value)).with(language, value))
        }

    /** Puts the card at [index] of a swipe step on the pile at [pile] (0 left, 1 right). */
    fun setPile(
        step: Step,
        index: Int,
        pile: Int,
    ): Step {
        val swipe = step as? Step.DragToTarget
        val card = swipe?.pieces?.getOrNull(index)
        val target = swipe?.targets?.getOrNull(pile)
        return if (card == null ||
            target == null
        ) {
            step
        } else {
            swipe.copy(placement = swipe.placement + (card.id to target.id))
        }
    }

    /** Makes the answer at [index] the right one of a choose step. */
    fun setCorrect(
        step: Step,
        index: Int,
    ): Step {
        val option = (step as? Step.Choose)?.options?.getOrNull(index)
        return if (option == null) step else step.copy(correctOptionIds = setOf(option.id))
    }

    /**
     * Adds a card on the left pile (swipe), a pair (match: a new item and its new match) or a wrong
     * answer (choose), labeled [label].
     */
    fun add(
        step: Step,
        label: String,
    ): Step =
        when {
            step is Step.Choose ->
                step.copy(options = step.options + Choice(freshId("answer", step.options.map { it.id }), text(label)))
            step is Step.DragToTarget && step.scene == Scenes.MATCH -> {
                val piece = Choice(freshId("item", step.pieces.map { it.id }), text(label))
                val target = Choice(freshId("match", step.targets.map { it.id }), text(label))
                step.copy(
                    pieces = step.pieces + piece,
                    targets = step.targets + target,
                    placement = step.placement + (piece.id to target.id),
                )
            }
            step is Step.DragToTarget && step.targets.isNotEmpty() -> {
                val card = Choice(freshId("card", step.pieces.map { it.id }), text(label))
                step.copy(
                    pieces = step.pieces + card,
                    placement = step.placement + (card.id to step.targets.first().id),
                )
            }
            else -> step
        }

    /** Removes the card, the pair (both sides) or the answer at [index]. */
    fun remove(
        step: Step,
        index: Int,
    ): Step =
        when (step) {
            is Step.Choose -> {
                val gone = step.options.getOrNull(index) ?: return step
                step.copy(options = step.options - gone, correctOptionIds = step.correctOptionIds - gone.id)
            }
            is Step.DragToTarget -> {
                val gone = step.pieces.getOrNull(index) ?: return step
                val partner = step.placement[gone.id].takeIf { step.scene == Scenes.MATCH }
                step.copy(
                    pieces = step.pieces - gone,
                    targets = step.targets.filter { it.id != partner },
                    placement = step.placement - gone.id,
                )
            }
            else -> step
        }

    private fun change(
        step: Step,
        list: QuestionList,
        index: Int,
        edit: (Choice) -> Choice,
    ): Step {
        val items = choices(step, list)?.takeIf { index in it.indices } ?: return step
        val changed = items.mapIndexed { i, c -> if (i == index) edit(c) else c }
        return when (step) {
            is Step.Choose -> step.copy(options = changed)
            is Step.DragToTarget ->
                if (list == QuestionList.Pieces) step.copy(pieces = changed) else step.copy(targets = changed)
            else -> step
        }
    }
}
