package io.github.me7aben.knack

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.Zone

/** Small procedures shared by the core tests. */
object Fixtures {
    fun text(en: String) = LocalizedText(en)

    fun choice(id: String) = Choice(id, text(id))

    fun zone(
        id: String,
        left: Float = 0.1f,
    ) = Zone(id, left, 0.1f, left + 0.2f, 0.3f)

    val order =
        Step.Order(
            id = "order",
            instruction = text("Order the wires"),
            items = listOf(choice("a"), choice("b"), choice("c")),
            correctOrder = listOf("a", "b", "c"),
            hint = text("Start with a"),
        )

    val tapZone =
        Step.TapZone(
            id = "tap",
            instruction = text("Tap the fault"),
            zones = listOf(zone("fault"), zone("ok", left = 0.5f)),
            correctZoneIds = setOf("fault"),
        )

    val tapSequence =
        Step.TapSequence(
            id = "sequence",
            instruction = text("Tighten in a star pattern"),
            zones = listOf(zone("n1"), zone("n2", 0.3f), zone("n3", 0.6f)),
            correctSequence = listOf("n1", "n3", "n2"),
        )

    val dragToTarget =
        Step.DragToTarget(
            id = "drag",
            instruction = text("Classify the joints"),
            pieces = listOf(choice("joint1"), choice("joint2")),
            targets = listOf(choice("good"), choice("cold")),
            placement = mapOf("joint1" to "good", "joint2" to "cold"),
        )

    val setValue =
        Step.SetValue(
            id = "value",
            instruction = text("Set 220 ohm"),
            min = 0.0,
            max = 1000.0,
            target = 220.0,
            tolerance = 10.0,
        )

    /** Critical: a bad crimp ruins the connector. */
    val hold =
        Step.Hold(
            id = "hold",
            instruction = text("Crimp"),
            fillMillis = 1500,
            windowStart = 0.7f,
            windowEnd = 0.9f,
            critical = true,
            hint = text("Release in the green band"),
        )

    val checklist =
        Step.Checklist(
            id = "check",
            instruction = text("Check before testing"),
            items = listOf(choice("x"), choice("y")),
        )

    val allSteps = listOf(order, tapZone, tapSequence, dragToTarget, setValue, hold, checklist)

    fun procedure(
        steps: List<Step> = allSteps,
        timeTargetSeconds: Int? = null,
    ) = Procedure(
        schemaVersion = Procedure.SCHEMA_VERSION,
        id = "sample",
        title = text("Sample"),
        summary = text("One step of each type"),
        steps = steps,
        timeTargetSeconds = timeTargetSeconds,
    )

    /** The right answer for each step of [allSteps], in order. */
    val rightAnswers =
        listOf(
            Answer.Ordered(listOf("a", "b", "c")),
            Answer.Tapped("fault"),
            Answer.TappedSequence(listOf("n1", "n3", "n2")),
            Answer.Placed(mapOf("joint1" to "good", "joint2" to "cold")),
            Answer.Value(221.0),
            Answer.Released(0.8f),
            Answer.Checked(setOf("x", "y")),
        )

    /** Starts [initial] at 0 and answers every step right, one second apart. */
    fun completeSample(initial: PracticeState): PracticeState {
        var state = Engine.reduce(initial, PracticeAction.Start(0))
        for ((i, answer) in rightAnswers.withIndex()) {
            state = Engine.reduce(state, PracticeAction.Submit(allSteps[i].id, answer, (i + 1) * 1_000L))
        }
        return state
    }
}
