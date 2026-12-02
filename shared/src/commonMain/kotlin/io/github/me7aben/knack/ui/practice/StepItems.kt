package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.Zone
import io.github.me7aben.knack.ui.interaction.AnswerOption
import io.github.me7aben.knack.ui.interaction.ChecklistItem
import io.github.me7aben.knack.ui.interaction.DragPiece
import io.github.me7aben.knack.ui.interaction.DropTarget
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.Swatch
import io.github.me7aben.knack.ui.interaction.TapZone

/** What the interaction components show for a step, in the learner's [language] ("en" or "es"). Pure. */
object StepItems {
    /** The tiles of an order step; [swatchFor] gives a color chip for known items (e.g. wires). */
    fun orderItems(
        step: Step.Order,
        draft: Draft.Ordered,
        language: String,
        swatchFor: (String) -> Swatch? = { null },
    ): List<OrderItem> {
        val byId = step.items.associateBy { it.id }
        return draft.itemIds.mapNotNull { id ->
            byId[id]?.let { OrderItem(id, it.label.forLanguage(language), swatchFor(id)) }
        }
    }

    fun checklistItems(
        step: Step.Checklist,
        language: String,
    ): List<ChecklistItem> = step.items.map { ChecklistItem(it.id, it.label.forLanguage(language)) }

    fun tapZones(zones: List<Zone>): List<TapZone> = zones.map { TapZone(it.id, it.left, it.top, it.right, it.bottom) }

    fun dragPieces(
        step: Step.DragToTarget,
        language: String,
    ): List<DragPiece> = step.pieces.map { DragPiece(it.id, it.label.forLanguage(language)) }

    fun dropTargets(
        step: Step.DragToTarget,
        language: String,
    ): List<DropTarget> = step.targets.map { DropTarget(it.id, it.label.forLanguage(language)) }

    fun answerOptions(
        step: Step.Choose,
        language: String,
    ): List<AnswerOption> = step.options.map { AnswerOption(it.id, it.label.forLanguage(language)) }

    /**
     * The right column of a match step, mixed so that no item sits across from its partner: the
     * same step always shows the same way, so runs are repeatable (see [mixed]).
     */
    fun matchTargets(
        step: Step.DragToTarget,
        language: String,
    ): List<DropTarget> {
        val byId = step.targets.associateBy { it.id }
        val partners = step.pieces.mapNotNull { step.placement[it.id] }.distinct()
        val rest = step.targets.map { it.id }.filter { it !in partners }
        return (mixed(partners) + rest).mapNotNull(byId::get).map { DropTarget(it.id, it.label.forLanguage(language)) }
    }

    /**
     * [ids] in an order that looks random but is always the same (sorted by a hash of each id),
     * with no id left at its own position when there are two or more.
     */
    fun mixed(ids: List<String>): List<String> {
        val order = ids.sortedWith(compareBy<String> { stableHash(it) }.thenBy { it }).toMutableList()
        if (order.size < 2) return order
        for (i in order.indices) {
            if (order[i] == ids[i]) {
                val j = (i + 1) % order.size
                order[i] = order[j].also { order[j] = order[i] }
            }
        }
        return order
    }

    /** The same number for the same text on every platform. */
    private fun stableHash(text: String): Int = text.fold(HASH_SEED) { h, c -> h * HASH_FACTOR + c.code }

    private const val HASH_SEED = 7
    private const val HASH_FACTOR = 31
}
