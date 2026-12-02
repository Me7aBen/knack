package io.github.me7aben.knack.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * One step of a procedure. In JSON the `type` field picks the subtype (`"order"`, `"tapZone"`…).
 * Any step can be [critical]: a wrong answer there is a safety mistake and the practice cannot pass.
 */
@Serializable
sealed interface Step {
    val id: String
    val instruction: LocalizedText
    val hint: LocalizedText?
    val critical: Boolean
    val image: String?

    /** Drag the tiles into the right order. */
    @Serializable
    @SerialName("order")
    data class Order(
        override val id: String,
        override val instruction: LocalizedText,
        val items: List<Choice>,
        val correctOrder: List<String>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
        /** A drawn scene to order on instead of the tile list (see [Scenes]); null keeps the tiles. */
        val scene: String? = null,
    ) : Step

    /** Tap the part of the image where something is (for example, the fault). */
    @Serializable
    @SerialName("tapZone")
    data class TapZone(
        override val id: String,
        override val instruction: LocalizedText,
        val zones: List<Zone>,
        val correctZoneIds: Set<String>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
        /** A drawn scene to tap on instead of the image (see [Scenes]); null keeps the image. */
        val scene: String? = null,
    ) : Step

    /** Tap points of the image in the right order. */
    @Serializable
    @SerialName("tapSequence")
    data class TapSequence(
        override val id: String,
        override val instruction: LocalizedText,
        val zones: List<Zone>,
        val correctSequence: List<String>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
    ) : Step

    /**
     * Drop pieces on targets: place a part, or classify it into a bin. With the scene
     * [Scenes.SWIPE] the pieces are cards swiped into two piles; with [Scenes.MATCH] they are
     * joined by lines to the targets, one to one.
     */
    @Serializable
    @SerialName("dragToTarget")
    data class DragToTarget(
        override val id: String,
        override val instruction: LocalizedText,
        val pieces: List<Choice>,
        val targets: List<Choice>,
        /** Piece id → target id. Every piece must be placed. */
        val placement: Map<String, String>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
        /** A drawn scene to place the pieces on instead of the bins (see [Scenes]); null keeps the bins. */
        val scene: String? = null,
    ) : Step

    /** Turn a dial or move a slider to a value within a tolerance. */
    @Serializable
    @SerialName("setValue")
    data class SetValue(
        override val id: String,
        override val instruction: LocalizedText,
        val min: Double,
        val max: Double,
        val target: Double,
        val tolerance: Double,
        val step: Double = 0.0,
        val unit: String? = null,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
        /** How it is shown: a dial when null, or a drawn scene such as a cable on a ruler. */
        val scene: String? = null,
    ) : Step

    /** Press and hold while a gauge fills; release inside the window (fractions 0..1 of the gauge). */
    @Serializable
    @SerialName("hold")
    data class Hold(
        override val id: String,
        override val instruction: LocalizedText,
        val fillMillis: Long,
        val windowStart: Float,
        val windowEnd: Float,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
        /** A drawn tool to squeeze instead of the hold button (see [Scenes]); null keeps the button. */
        val scene: String? = null,
    ) : Step

    /** Check things in the real world. Every item must be checked. */
    @Serializable
    @SerialName("checklist")
    data class Checklist(
        override val id: String,
        override val instruction: LocalizedText,
        val items: List<Choice>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
    ) : Step

    /**
     * Answer a short question (the [instruction]) by picking one of a few [options]. Picking any of
     * [correctOptionIds] is right; a wrong option can say why with its `explain`.
     */
    @Serializable
    @SerialName("choose")
    data class Choose(
        override val id: String,
        override val instruction: LocalizedText,
        val options: List<Choice>,
        val correctOptionIds: Set<String>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
    ) : Step

    /**
     * Learn before the questions: a drawing (the kit's art for this step, or [image]) with numbered
     * [points]. Each one opens its explanation; the step is done once every point has been opened.
     * There is no wrong answer.
     */
    @Serializable
    @SerialName("explore")
    data class Explore(
        override val id: String,
        override val instruction: LocalizedText,
        val points: List<ExplorePoint>,
        override val hint: LocalizedText? = null,
        override val critical: Boolean = false,
        override val image: String? = null,
    ) : Step
}
