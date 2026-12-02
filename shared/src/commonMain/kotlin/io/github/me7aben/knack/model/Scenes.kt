package io.github.me7aben.knack.model

/**
 * Drawn scenes a step can ask for with its optional `scene` field. A scene only changes how the
 * step is shown: the answer, the checking and the scoring stay those of the step type. The app
 * draws the generic component when a step has no scene.
 */
object Scenes {
    /** An order step done by seating the wires of an RJ45 plug, pin 1 to pin 8. */
    const val RJ45_PLUG = "rj45-plug"

    /** A hold step done by squeezing the handles of a crimping tool. */
    const val CRIMPER = "crimper"

    /**
     * A breadboard seen from above: a drag-to-target step places parts on spans of holes, and a
     * tap-zone step taps parts of the finished circuit (for example the supply switch).
     */
    const val BREADBOARD = "breadboard"

    /**
     * A set-value step done by sliding a cutter along a cable on a ruler: how much of the outer
     * jacket to strip, measured from the cable's end.
     */
    const val CABLE_STRIP = "cable-strip"

    /**
     * A set-value step done by sliding a cutter across the untwisted wires on a ruler: how long they
     * stay out of the jacket, measured from its edge.
     */
    const val CABLE_TRIM = "cable-trim"

    /**
     * A drag-to-target step done by swiping a stack of statement cards (the pieces) left or right
     * into two piles (the targets: the first one is the left pile).
     */
    const val SWIPE = "swipe"

    /**
     * A drag-to-target step done by drawing lines from a left column (the pieces) to a right column
     * (the targets), one to one.
     */
    const val MATCH = "match"

    /** The scenes a set-value step accepts. */
    val forSetValue: Set<String> = setOf(CABLE_STRIP, CABLE_TRIM)

    /** The scenes an order step accepts. */
    val forOrder: Set<String> = setOf(RJ45_PLUG)

    /** The scenes a hold step accepts. */
    val forHold: Set<String> = setOf(CRIMPER)

    /** The scenes a drag-to-target step accepts. */
    val forDragToTarget: Set<String> = setOf(BREADBOARD, SWIPE, MATCH)

    /** The scenes a tap-zone step accepts. */
    val forTapZone: Set<String> = setOf(BREADBOARD)

    /** The plug has eight slots, so its order step must have eight items. */
    const val RJ45_PLUG_SLOTS = 8

    /** The swipe scene has a left and a right pile. */
    const val SWIPE_PILES = 2

    /** How many cards a swipe step can have. */
    val swipeCards: IntRange = 3..8

    /** How many pairs a match step can have. */
    val matchPairs: IntRange = 2..6
}
