package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * The kit as the step editor sees it: the [Procedure] read from the text even when the phones would
 * still reject it, so a half-finished kit can be fixed step by step. Every edit returns a new
 * procedure; [write] turns it back into the `procedure.json` the editor saves. Texts are edited in
 * one language at a time ([language], "en" or "es"); the other language is kept as it was.
 */
object KitEdits {
    private val json =
        Json {
            ignoreUnknownKeys = true
            prettyPrint = true
            prettyPrintIndent = "  "
        }

    /** The procedure in [text], or null when it is not valid JSON for a kit. */
    fun read(text: String): Procedure? =
        try {
            json.decodeFromString<Procedure>(text)
        } catch (_: SerializationException) {
            null
        } catch (_: IllegalArgumentException) {
            null
        }

    fun write(procedure: Procedure): String = json.encodeToString(Procedure.serializer(), procedure)

    fun setTitle(
        procedure: Procedure,
        language: String,
        value: String,
    ): Procedure = procedure.copy(title = procedure.title.with(language, value))

    fun setSummary(
        procedure: Procedure,
        language: String,
        value: String,
    ): Procedure = procedure.copy(summary = procedure.summary.with(language, value))

    fun updateStep(
        procedure: Procedure,
        index: Int,
        change: (Step) -> Step,
    ): Procedure =
        procedure.copy(
            steps =
                procedure.steps.mapIndexed { i, step ->
                    if (i ==
                        index
                    ) {
                        change(step)
                    } else {
                        step
                    }
                },
        )

    fun moveStep(
        procedure: Procedure,
        index: Int,
        by: Int,
    ): Procedure = procedure.copy(steps = procedure.steps.moved(index, by))

    fun removeStep(
        procedure: Procedure,
        index: Int,
    ): Procedure = procedure.copy(steps = procedure.steps.filterIndexed { i, _ -> i != index })

    /**
     * Adds a new step of [kind] at the end, with a fresh id and one item to start from; a question
     * step starts with as many items as it needs to be valid ([leftPile] and [rightPile] name the
     * piles of a swipe step).
     */
    fun addStep(
        procedure: Procedure,
        kind: NewStep,
        instruction: String,
        firstItem: String,
        leftPile: String = "Yes",
        rightPile: String = "No",
    ): Procedure {
        val id = freshId("step", procedure.steps.map { it.id })
        val text = text(instruction)
        val item = Choice(freshId("item", emptyList()), text(firstItem))
        val step =
            when (kind) {
                NewStep.Checklist -> Step.Checklist(id, text, listOf(item))
                NewStep.Order -> Step.Order(id, text, listOf(item), listOf(item.id))
                NewStep.Value ->
                    Step.SetValue(
                        id,
                        text,
                        min = 0.0,
                        max = 10.0,
                        target = 5.0,
                        tolerance = 0.5,
                        step = 0.5,
                    )
                NewStep.Hold ->
                    Step.Hold(
                        id,
                        text,
                        fillMillis = HOLD_MILLIS,
                        windowStart = HOLD_WINDOW_START,
                        windowEnd = HOLD_WINDOW_END,
                    )
                NewStep.Swipe, NewStep.Match, NewStep.Choose ->
                    questionStep(kind, id, text, firstItem, leftPile to rightPile)
            }
        return procedure.copy(steps = procedure.steps + step)
    }

    /** A swipe step with three cards, a match step with two pairs, a question with three answers (the first right). */
    private fun questionStep(
        kind: NewStep,
        id: String,
        instruction: LocalizedText,
        item: String,
        piles: Pair<String, String>,
    ): Step {
        fun choices(
            base: String,
            count: Int,
        ) = List(count) { Choice("$base-${it + 1}", text(item)) }
        return when (kind) {
            NewStep.Swipe -> {
                val targets = listOf(Choice("pile-1", text(piles.first)), Choice("pile-2", text(piles.second)))
                val cards = choices("card", NEW_CARDS)
                val placement = cards.mapIndexed { i, c -> c.id to targets[if (i < NEW_CARDS - 1) 0 else 1].id }.toMap()
                Step.DragToTarget(id, instruction, cards, targets, placement, scene = Scenes.SWIPE)
            }
            NewStep.Match -> {
                val left = choices("item", NEW_PAIRS)
                val right = choices("match", NEW_PAIRS)
                val placement = left.zip(right) { l, r -> l.id to r.id }.toMap()
                Step.DragToTarget(id, instruction, left, right, placement, scene = Scenes.MATCH)
            }
            else -> {
                val options = choices("answer", NEW_OPTIONS)
                Step.Choose(id, instruction, options, setOf(options.first().id))
            }
        }
    }

    private const val NEW_CARDS = 3
    private const val NEW_PAIRS = 2
    private const val NEW_OPTIONS = 3
    private const val HOLD_MILLIS = 3_000L
    private const val HOLD_WINDOW_START = 0.6f
    private const val HOLD_WINDOW_END = 0.85f
}

/** The kinds of step a teacher can add from the step editor: the ones that need no picture. */
enum class NewStep { Checklist, Order, Value, Hold, Swipe, Match, Choose }
