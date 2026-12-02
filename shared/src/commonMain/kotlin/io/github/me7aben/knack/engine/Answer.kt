package io.github.me7aben.knack.engine

/** What the learner submits for a step. Each step type accepts one answer type. */
sealed interface Answer {
    /** For [io.github.me7aben.knack.model.Step.Order]. */
    data class Ordered(
        val itemIds: List<String>,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.TapZone]. */
    data class Tapped(
        val zoneId: String,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.TapSequence]. */
    data class TappedSequence(
        val zoneIds: List<String>,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.DragToTarget]: piece id → target id. */
    data class Placed(
        val pieceToTarget: Map<String, String>,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.SetValue]. */
    data class Value(
        val value: Double,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.Hold]: how full the gauge was on release (0..1). */
    data class Released(
        val fraction: Float,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.Checklist]. */
    data class Checked(
        val itemIds: Set<String>,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.Choose]: the option picked. */
    data class Chosen(
        val optionId: String,
    ) : Answer

    /** For [io.github.me7aben.knack.model.Step.Explore]: the points opened. */
    data class Explored(
        val pointIds: Set<String>,
    ) : Answer
}
