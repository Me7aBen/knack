package io.github.me7aben.knack

import io.github.me7aben.knack.Fixtures.choice
import io.github.me7aben.knack.Fixtures.text
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step

/** The question steps (swipe, match, choose), apart from [Fixtures] so its sample keeps one step per type. */
object QuestionFixtures {
    private fun explained(id: String) = Choice(id, text(id), explain = text("why $id"))

    val swipe =
        Step.DragToTarget(
            id = "swipe",
            instruction = text("Safe or dangerous?"),
            pieces = listOf(explained("wet-hands"), explained("power-off"), explained("bare-wire")),
            targets = listOf(choice("danger"), choice("safe")),
            placement = mapOf("wet-hands" to "danger", "power-off" to "safe", "bare-wire" to "danger"),
            scene = Scenes.SWIPE,
        )

    val match =
        Step.DragToTarget(
            id = "match",
            instruction = text("Match each tool with its use"),
            pieces = listOf(explained("crimper"), explained("tester"), explained("stripper")),
            targets = listOf(choice("seat-plug"), choice("check-pins"), choice("remove-jacket")),
            placement = mapOf("crimper" to "seat-plug", "tester" to "check-pins", "stripper" to "remove-jacket"),
            scene = Scenes.MATCH,
        )

    val choose =
        Step.Choose(
            id = "choose",
            instruction = text("Which fuse do you fit?"),
            options = listOf(choice("same"), explained("bigger"), explained("wire")),
            correctOptionIds = setOf("same"),
            hint = text("The fuse protects the cable"),
        )

    val all = listOf(swipe, match, choose)
}
