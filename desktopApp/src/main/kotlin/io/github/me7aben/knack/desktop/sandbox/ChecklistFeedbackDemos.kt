package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.interaction.Checklist
import io.github.me7aben.knack.ui.interaction.ChecklistItem
import io.github.me7aben.knack.ui.interaction.Mark

private val BeforeCrimping =
    listOf(
        ChecklistItem("cut", "Cable cut square"),
        ChecklistItem("strip", "Jacket stripped about 12 mm"),
        ChecklistItem("flat", "Wires untwisted, flat and in order"),
        ChecklistItem("clip", "Connector clip facing down"),
    )

@Composable
internal fun ChecklistDemo(modifier: Modifier = Modifier) {
    var checked by remember { mutableStateOf(emptySet<String>()) }
    var marks by remember { mutableStateOf(emptyMap<String, Mark>()) }

    DemoCard("Checklist", "Before crimping, check each item on the bench.", modifier) {
        Checklist(
            items = BeforeCrimping,
            checked = checked,
            onCheckedChange = { id, now ->
                checked = if (now) checked + id else checked - id
                marks = emptyMap()
            },
            marks = marks,
            modifier = Modifier.fillMaxWidth().testTag("checklist"),
        )
        Button(onClick = {
            marks = BeforeCrimping.associate { it.id to if (it.id in checked) Mark.Correct else Mark.Critical }
        }) { Text("Check") }
        Status("${checked.size} / ${BeforeCrimping.size} checked", "checklist-status")
    }
}

@Composable
internal fun FeedbackDemo(modifier: Modifier = Modifier) {
    val feedback = rememberFeedback()
    var last by remember { mutableStateOf<FeedbackEvent?>(null) }

    DemoCard("Feedback", "Every event plays a haptic and a short synthesized sound (unless muted).", modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (event in FeedbackEvent.entries) {
                FilledTonalButton(
                    onClick = {
                        feedback.play(event)
                        last = event
                    },
                    modifier = Modifier.testTag("event-${event.name}"),
                ) { Text(event.name) }
            }
        }
        Status(last?.let { "Played: ${it.name}" } ?: "Nothing played yet", "feedback-status")
    }
}
