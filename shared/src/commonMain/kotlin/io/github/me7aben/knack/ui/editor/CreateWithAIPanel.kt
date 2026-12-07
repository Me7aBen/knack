package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.KitPrompt
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_ai_copied
import io.github.me7aben.knack.resources.editor_ai_copy
import io.github.me7aben.knack.resources.editor_ai_material
import io.github.me7aben.knack.resources.editor_ai_no_kit
import io.github.me7aben.knack.resources.editor_ai_note
import io.github.me7aben.knack.resources.editor_ai_reply
import io.github.me7aben.knack.resources.editor_ai_step1
import io.github.me7aben.knack.resources.editor_ai_step2
import io.github.me7aben.knack.resources.editor_ai_use
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import org.jetbrains.compose.resources.stringResource

/**
 * Making a kit with a chat assistant, in two moves: copy instructions plus the teacher's manual
 * ([onCopy] puts the text on the clipboard), then paste the assistant's reply and use the kit in it
 * ([onKit] gets its JSON). Nothing here talks to the network.
 */
@Composable
internal fun CreateWithAIPanel(
    onCopy: (String) -> Unit,
    onKit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    // On paper like the step cards, so the field labels sit on light ground.
    PaperCard(modifier.testTag("editor-ai")) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CopyInstructions(onCopy)
            UseReply(onKit)
            PaperNote(stringResource(Res.string.editor_ai_note))
        }
    }
}

/** First move: the manual, and the button that copies it with the instructions. */
@Composable
private fun CopyInstructions(onCopy: (String) -> Unit) {
    var material by rememberSaveable { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }
    Heading(stringResource(Res.string.editor_ai_step1))
    EditorField(
        material,
        {
            material = it
            copied = false
        },
        stringResource(Res.string.editor_ai_material),
        Modifier.fillMaxWidth().testTag("editor-ai-material"),
        singleLine = false,
        minLines = FIELD_LINES,
    )
    BrassButton(
        stringResource(Res.string.editor_ai_copy),
        {
            onCopy(KitPrompt.build(material))
            copied = true
        },
        Modifier.testTag("editor-ai-copy"),
    )
    if (copied) PaperNote(stringResource(Res.string.editor_ai_copied))
}

/** Second move: the assistant's reply, and the button that takes the kit out of it. */
@Composable
private fun UseReply(onKit: (String) -> Unit) {
    var reply by rememberSaveable { mutableStateOf("") }
    var noKit by remember { mutableStateOf(false) }
    Heading(stringResource(Res.string.editor_ai_step2), Modifier.padding(top = 12.dp))
    EditorField(
        reply,
        {
            reply = it
            noKit = false
        },
        stringResource(Res.string.editor_ai_reply),
        Modifier.fillMaxWidth().testTag("editor-ai-reply"),
        singleLine = false,
        minLines = FIELD_LINES,
    )
    BrassButton(
        stringResource(Res.string.editor_ai_use),
        {
            val json = KitPrompt.extractJson(reply)
            noKit = json == null
            json?.let(onKit)
        },
        Modifier.testTag("editor-ai-use"),
        enabled = reply.isNotBlank(),
    )
    if (noKit) {
        Text(
            stringResource(Res.string.editor_ai_no_kit),
            style = KnackTheme.type.small,
            color = KnackTheme.feedback.mistake,
        )
    }
}

@Composable
private fun Heading(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(text, style = KnackTheme.type.bodyBold, color = KnackTheme.bench.onPaper, modifier = modifier)
}

@Composable
private fun PaperNote(text: String) {
    Text(text, style = KnackTheme.type.small, color = KnackTheme.bench.onPaperMuted)
}

private const val FIELD_LINES = 6
