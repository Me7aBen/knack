package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.QuestionEdits
import io.github.me7aben.knack.editor.QuestionList
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.QuestionRules
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_add_card
import io.github.me7aben.knack.resources.editor_add_option
import io.github.me7aben.knack.resources.editor_add_pair
import io.github.me7aben.knack.resources.editor_card
import io.github.me7aben.knack.resources.editor_cards
import io.github.me7aben.knack.resources.editor_explain
import io.github.me7aben.knack.resources.editor_item
import io.github.me7aben.knack.resources.editor_match
import io.github.me7aben.knack.resources.editor_new_item
import io.github.me7aben.knack.resources.editor_option
import io.github.me7aben.knack.resources.editor_options
import io.github.me7aben.knack.resources.editor_pairs
import io.github.me7aben.knack.resources.editor_pile_left
import io.github.me7aben.knack.resources.editor_pile_right
import io.github.me7aben.knack.resources.editor_piles
import io.github.me7aben.knack.resources.editor_right_answer
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.BenchSwitch
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A swipe step: the names of the two piles, then each card with its pile and why it goes there. */
@Composable
internal fun SwipeFields(
    step: Step.DragToTarget,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
) {
    SectionLabel(stringResource(Res.string.editor_piles), Modifier.padding(top = 4.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, label) in listOf(Res.string.editor_pile_left, Res.string.editor_pile_right).withIndex()) {
            val pile = step.targets.getOrNull(i) ?: continue
            EditorField(
                pile.label.forLanguage(language),
                { onStepChange(QuestionEdits.setLabel(step, QuestionList.Targets, i, language, it)) },
                stringResource(label),
                Modifier.weight(1f).testTag("editor-step-$number-pile-${i + 1}"),
            )
        }
    }
    SectionLabel(stringResource(Res.string.editor_cards), Modifier.padding(top = 4.dp))
    val piles = step.targets.take(Scenes.SWIPE_PILES).mapIndexed { i, t -> i to t.label.forLanguage(language) }
    for ((i, card) in step.pieces.withIndex()) {
        QuestionItem(step, QuestionList.Pieces, i, card, Res.string.editor_card, number, language, onStepChange) {
            BenchSegmented(
                piles,
                selected = step.targets.indexOfFirst { it.id == step.placement[card.id] },
                onSelect = { onStepChange(QuestionEdits.setPile(step, i, it)) },
                optionTag = { "editor-step-$number-card-${i + 1}-pile-${it + 1}" },
            )
        }
    }
    AddButton(step, Res.string.editor_add_card, step.pieces.size < Scenes.swipeCards.last, number, onStepChange)
}

/** A match step: each pair as an item and its match, with why a wrong line is wrong. */
@Composable
internal fun MatchFields(
    step: Step.DragToTarget,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
) {
    SectionLabel(stringResource(Res.string.editor_pairs), Modifier.padding(top = 4.dp))
    for ((i, item) in step.pieces.withIndex()) {
        val partner = step.targets.indexOfFirst { it.id == step.placement[item.id] }
        QuestionItem(step, QuestionList.Pieces, i, item, Res.string.editor_item, number, language, onStepChange) {
            step.targets.getOrNull(partner)?.let { match ->
                EditorField(
                    match.label.forLanguage(language),
                    { onStepChange(QuestionEdits.setLabel(step, QuestionList.Targets, partner, language, it)) },
                    stringResource(Res.string.editor_match, i + 1),
                    Modifier.fillMaxWidth().testTag("editor-step-$number-match-${i + 1}"),
                )
            }
        }
    }
    AddButton(step, Res.string.editor_add_pair, step.pieces.size < Scenes.matchPairs.last, number, onStepChange)
}

/** A choose step: each answer, which one is right, and why the others are wrong. */
@Composable
internal fun ChooseFields(
    step: Step.Choose,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
) {
    SectionLabel(stringResource(Res.string.editor_options), Modifier.padding(top = 4.dp))
    for ((i, option) in step.options.withIndex()) {
        val right = option.id in step.correctOptionIds
        QuestionItem(step, QuestionList.Options, i, option, Res.string.editor_option, number, language, onStepChange) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BenchSwitch(
                    right,
                    { if (it) onStepChange(QuestionEdits.setCorrect(step, i)) },
                    Modifier.testTag("editor-step-$number-answer-${i + 1}-right"),
                )
                Text(
                    stringResource(Res.string.editor_right_answer),
                    style = KnackTheme.type.small,
                    color = KnackTheme.bench.onPaper,
                )
            }
        }
    }
    AddButton(
        step,
        Res.string.editor_add_option,
        step.options.size < QuestionRules.chooseOptions.last,
        number,
        onStepChange,
    )
}

/** One item of a question list: its text, what is particular to it ([extra]) and why it is wrong. */
@Composable
private fun QuestionItem(
    step: Step,
    list: QuestionList,
    index: Int,
    item: Choice,
    label: StringResource,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
    extra: @Composable () -> Unit,
) {
    val count = QuestionEdits.choices(step, list)?.size ?: 0
    val fewest =
        when {
            step is Step.Choose -> QuestionRules.chooseOptions.first
            (step as? Step.DragToTarget)?.scene == Scenes.MATCH -> Scenes.matchPairs.first
            else -> Scenes.swipeCards.first
        }
    val tag = "editor-step-$number-${list.name.lowercase()}-${index + 1}"
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditorField(
                item.label.forLanguage(language),
                { onStepChange(QuestionEdits.setLabel(step, list, index, language, it)) },
                stringResource(label, index + 1),
                Modifier.weight(1f).testTag(tag),
            )
            if (count > fewest) SmallRemove { onStepChange(QuestionEdits.remove(step, index)) }
        }
        extra()
        val right = step is Step.Choose && item.id in step.correctOptionIds
        if (!right) {
            EditorField(
                item.explain?.forLanguage(language).orEmpty(),
                { onStepChange(QuestionEdits.setExplain(step, list, index, language, it)) },
                stringResource(Res.string.editor_explain),
                Modifier.fillMaxWidth().testTag("$tag-explain"),
                singleLine = false,
            )
        }
    }
}

@Composable
private fun SmallRemove(onRemove: () -> Unit) = MoveButtons(0, 1, {}, onRemove)

@Composable
private fun AddButton(
    step: Step,
    text: StringResource,
    room: Boolean,
    number: Int,
    onStepChange: (Step) -> Unit,
) {
    if (!room) return
    val newItem = stringResource(Res.string.editor_new_item)
    BenchOutlinedButton(
        stringResource(text),
        { onStepChange(QuestionEdits.add(step, newItem)) },
        Modifier.testTag("editor-step-$number-add-item"),
        color = KnackTheme.bench.ink,
        textColor = KnackTheme.bench.onPaper,
    )
}
