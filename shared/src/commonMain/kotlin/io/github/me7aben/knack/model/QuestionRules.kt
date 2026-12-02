package io.github.me7aben.knack.model

/** A problem found by [QuestionRules]: its code, the English text and the code's arguments. */
internal class QuestionProblem(
    val code: ValidationCode,
    val message: String,
    val args: List<String> = emptyList(),
)

/**
 * The rules of the question steps, apart from [ProcedureValidator] so each stays short: a
 * drag-to-target step shown as swipe cards or as lines to match, and a choose step.
 */
internal object QuestionRules {
    /** How many options a choose step can have. */
    val chooseOptions: IntRange = 3..4

    /** The shape a swipe or match scene needs; null for other scenes or when it is fine. */
    fun sceneShape(step: Step.DragToTarget): QuestionProblem? =
        when (step.scene) {
            Scenes.SWIPE ->
                targetCount(step, Scenes.SWIPE_PILES)
                    ?: pieceCount(step, Scenes.swipeCards)
            Scenes.MATCH -> pieceCount(step, Scenes.matchPairs) ?: oneToOne(step)
            else -> null
        }

    fun choose(step: Step.Choose): QuestionProblem? {
        val ids = step.options.mapTo(mutableSetOf()) { it.id }
        val unknown = step.correctOptionIds.filterNot { it in ids }
        val count = step.options.size
        return when {
            count !in chooseOptions ->
                QuestionProblem(
                    ValidationCode.OptionCount,
                    "a choose step needs ${chooseOptions.first} to ${chooseOptions.last} options, found $count",
                    listOf(chooseOptions.first.toString(), chooseOptions.last.toString(), count.toString()),
                )
            step.correctOptionIds.isEmpty() ->
                QuestionProblem(
                    ValidationCode.NoCorrectOption,
                    "there is no correct option",
                )
            unknown.isNotEmpty() ->
                unknown.joinToString().let {
                    QuestionProblem(ValidationCode.UnknownOptionIds, "unknown option ids: $it", listOf(it))
                }
            ids.all { it in step.correctOptionIds } ->
                QuestionProblem(ValidationCode.NoWrongOption, "every option is correct: add a wrong one")
            else -> null
        }
    }

    private fun targetCount(
        step: Step.DragToTarget,
        needed: Int,
    ): QuestionProblem? {
        val found = step.targets.size
        return if (found == needed) {
            null
        } else {
            QuestionProblem(
                ValidationCode.SceneTargetCount,
                "scene ${step.scene} needs $needed targets, found $found",
                listOf(step.scene.orEmpty(), needed.toString(), found.toString()),
            )
        }
    }

    private fun pieceCount(
        step: Step.DragToTarget,
        range: IntRange,
    ): QuestionProblem? {
        val found = step.pieces.size
        return if (found in range) {
            null
        } else {
            QuestionProblem(
                ValidationCode.ScenePieceCount,
                "scene ${step.scene} needs ${range.first} to ${range.last} pieces, found $found",
                listOf(step.scene.orEmpty(), range.first.toString(), range.last.toString(), found.toString()),
            )
        }
    }

    /** Every target used by exactly one piece (the placement is already complete and known). */
    private fun oneToOne(step: Step.DragToTarget): QuestionProblem? {
        val used = step.placement.values
        val matched = step.targets.size == step.pieces.size && used.toSet().size == used.size
        return if (matched) {
            null
        } else {
            QuestionProblem(
                ValidationCode.MatchNotOneToOne,
                "each piece must match a different target, with no target left over",
            )
        }
    }
}
