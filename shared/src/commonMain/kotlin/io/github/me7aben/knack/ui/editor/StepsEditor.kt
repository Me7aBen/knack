package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.KitEdits
import io.github.me7aben.knack.editor.NewStep
import io.github.me7aben.knack.editor.StepEdits
import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_add_item
import io.github.me7aben.knack.resources.editor_add_step
import io.github.me7aben.knack.resources.editor_critical
import io.github.me7aben.knack.resources.editor_drawn_note
import io.github.me7aben.knack.resources.editor_hint
import io.github.me7aben.knack.resources.editor_hold_note
import io.github.me7aben.knack.resources.editor_instruction
import io.github.me7aben.knack.resources.editor_item
import io.github.me7aben.knack.resources.editor_items_check
import io.github.me7aben.knack.resources.editor_items_order
import io.github.me7aben.knack.resources.editor_kit_summary
import io.github.me7aben.knack.resources.editor_kit_title
import io.github.me7aben.knack.resources.editor_language_note
import io.github.me7aben.knack.resources.editor_language_note_en
import io.github.me7aben.knack.resources.editor_move_down
import io.github.me7aben.knack.resources.editor_move_up
import io.github.me7aben.knack.resources.editor_new_item
import io.github.me7aben.knack.resources.editor_new_pile_left
import io.github.me7aben.knack.resources.editor_new_pile_right
import io.github.me7aben.knack.resources.editor_new_step
import io.github.me7aben.knack.resources.editor_remove
import io.github.me7aben.knack.resources.editor_step_number
import io.github.me7aben.knack.resources.editor_value_max
import io.github.me7aben.knack.resources.editor_value_min
import io.github.me7aben.knack.resources.editor_value_target
import io.github.me7aben.knack.resources.editor_value_tolerance
import io.github.me7aben.knack.resources.editor_value_unit
import io.github.me7aben.knack.ui.theme.BenchChip
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchSwitch
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/**
 * The kit as cards a teacher can read and change without knowing JSON: its title, its intro, then one card per
 * step with what the student does, whether it is critical, its hint and its list or numbers. Every
 * change goes out as a new [Procedure] through [onChange]; texts are edited in [language].
 */
@Composable
internal fun StepsEditor(
    procedure: Procedure,
    language: String,
    onChange: (Procedure) -> Unit,
    focused: Int,
    onFocus: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    Column(
        modifier.verticalScroll(rememberScrollState()).padding(end = 8.dp).testTag("editor-steps"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            stringResource(
                if (language ==
                    "es"
                ) {
                    Res.string.editor_language_note
                } else {
                    Res.string.editor_language_note_en
                },
            ),
            style = KnackTheme.type.small,
            color = bench.help,
        )
        TitleCard(procedure, language, onChange)
        // Working on the intro puts it in the preview.
        val introFocus = Modifier.onFocusEvent { if (it.hasFocus) onFocus(INTRO_FOCUS) }
        IntroCard(
            procedure,
            language,
            onChange,
            focused = focused == INTRO_FOCUS,
            modifier = introFocus.clickable { onFocus(INTRO_FOCUS) },
        )
        for ((index, step) in procedure.steps.withIndex()) {
            StepCard(
                step = step,
                number = index + 1,
                count = procedure.steps.size,
                language = language,
                onStepChange = { changed -> onChange(KitEdits.updateStep(procedure, index) { changed }) },
                onMove = { by ->
                    onChange(KitEdits.moveStep(procedure, index, by))
                    onFocus(index + by)
                },
                onRemove = { onChange(KitEdits.removeStep(procedure, index)) },
                focused = index == focused,
                // Typing in a card, or tapping it, puts that step in the preview.
                modifier = Modifier.onFocusEvent { if (it.hasFocus) onFocus(index) }.clickable { onFocus(index) },
            )
        }
        AddStepRow(procedure) {
            onChange(it)
            onFocus(it.steps.lastIndex)
        }
    }
}

/** The kit's title and summary. */
@Composable
private fun TitleCard(
    procedure: Procedure,
    language: String,
    onChange: (Procedure) -> Unit,
) {
    PaperCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorField(
                procedure.title.forLanguage(language),
                { onChange(KitEdits.setTitle(procedure, language, it)) },
                stringResource(Res.string.editor_kit_title),
                Modifier.fillMaxWidth().testTag("editor-kit-title"),
            )
            EditorField(
                procedure.summary.forLanguage(language),
                { onChange(KitEdits.setSummary(procedure, language, it)) },
                stringResource(Res.string.editor_kit_summary),
                Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun StepCard(
    step: Step,
    number: Int,
    count: Int,
    language: String,
    onStepChange: (Step) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    focused: Boolean,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    PaperCard(
        modifier.fillMaxWidth().testTag("editor-step-$number"),
        // The step in the preview is outlined in brass.
        outline = if (focused) bench.brass else bench.ink,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    stringResource(Res.string.editor_step_number, number),
                    style = KnackTheme.type.bodyBold,
                    color = bench.onPaper,
                )
                BenchChip(stepKindLabel(step), color = bench.onPaperMuted)
                Box(Modifier.weight(1f))
                MoveButtons(number - 1, count, onMove, onRemove)
            }
            EditorField(
                step.instruction.forLanguage(language),
                { onStepChange(StepEdits.setInstruction(step, language, it)) },
                stringResource(Res.string.editor_instruction),
                Modifier.fillMaxWidth().testTag("editor-step-$number-instruction"),
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BenchSwitch(step.critical, {
                    onStepChange(StepEdits.setCritical(step, it))
                }, Modifier.testTag("editor-step-$number-critical"))
                Text(stringResource(Res.string.editor_critical), style = KnackTheme.type.small, color = bench.onPaper)
            }
            EditorField(
                step.hint?.forLanguage(language).orEmpty(),
                { onStepChange(StepEdits.setHint(step, language, it)) },
                stringResource(Res.string.editor_hint),
                Modifier.fillMaxWidth(),
                singleLine = false,
            )
            StepDetails(step, number, language, onStepChange)
        }
    }
}

/** What is particular to each kind of step: its list, its numbers, or a note to use the JSON tab. */
@Composable
private fun StepDetails(
    step: Step,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
) {
    val items = StepEdits.items(step)
    when {
        items != null -> ItemFields(step, items, number, language, onStepChange)
        step is Step.Choose -> ChooseFields(step, number, language, onStepChange)
        step is Step.DragToTarget && step.scene == Scenes.SWIPE -> SwipeFields(step, number, language, onStepChange)
        step is Step.DragToTarget && step.scene == Scenes.MATCH -> MatchFields(step, number, language, onStepChange)
        step is Step.SetValue && step.scene == null -> ValueFields(step, onStepChange)
        step is Step.Hold && step.scene == null -> Note(stringResource(Res.string.editor_hold_note))
        else -> Note(stringResource(Res.string.editor_drawn_note))
    }
}

/** The ordered or checked items of [step], one editable row each, and a button to add one. */
@Composable
private fun ItemFields(
    step: Step,
    items: List<Choice>,
    number: Int,
    language: String,
    onStepChange: (Step) -> Unit,
) {
    val bench = KnackTheme.bench
    SectionLabel(
        stringResource(
            if (step is Step.Order) Res.string.editor_items_order else Res.string.editor_items_check,
        ),
        Modifier.padding(top = 4.dp),
    )
    for ((i, item) in items.withIndex()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                if (step is Step.Order) "${i + 1}." else "☐",
                style = KnackTheme.type.bodyBold,
                color = bench.onPaperMuted,
            )
            EditorField(
                item.label.forLanguage(language),
                { onStepChange(StepEdits.setItemLabel(step, i, language, it)) },
                stringResource(Res.string.editor_item, i + 1),
                Modifier.weight(1f).testTag("editor-step-$number-item-${i + 1}"),
            )
            MoveButtons(i, items.size, { by -> onStepChange(StepEdits.moveItem(step, i, by)) }, {
                onStepChange(StepEdits.removeItem(step, i))
            })
        }
    }
    val newItem = stringResource(Res.string.editor_new_item)
    BenchOutlinedButton(
        stringResource(Res.string.editor_add_item),
        { onStepChange(StepEdits.addItem(step, newItem)) },
        Modifier.testTag("editor-step-$number-add-item"),
        color = bench.ink,
        textColor = bench.onPaper,
    )
}

@Composable
private fun ValueFields(
    step: Step.SetValue,
    onStepChange: (Step) -> Unit,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val field = Modifier.width(ValueFieldWidth)
        NumberField(step.min, stringResource(Res.string.editor_value_min), field) {
            onStepChange(StepEdits.setValues(step, min = it))
        }
        NumberField(step.max, stringResource(Res.string.editor_value_max), field) {
            onStepChange(StepEdits.setValues(step, max = it))
        }
        NumberField(step.target, stringResource(Res.string.editor_value_target), field) {
            onStepChange(StepEdits.setValues(step, target = it))
        }
        NumberField(step.tolerance, stringResource(Res.string.editor_value_tolerance), field) {
            onStepChange(StepEdits.setValues(step, tolerance = it))
        }
        EditorField(step.unit.orEmpty(), {
            onStepChange(StepEdits.setValues(step, unit = it))
        }, stringResource(Res.string.editor_value_unit), field)
    }
}

@Composable
internal fun Note(text: String) {
    Text(text, style = KnackTheme.type.small, color = KnackTheme.bench.onPaperMuted)
}

/** Up, down and remove, as small round buttons; the ones that would do nothing are left out. */
@Composable
internal fun MoveButtons(
    index: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (index > 0) SmallButton("↑", stringResource(Res.string.editor_move_up)) { onMove(-1) }
        if (index < count - 1) SmallButton("↓", stringResource(Res.string.editor_move_down)) { onMove(1) }
        SmallButton("✕", stringResource(Res.string.editor_remove), onRemove)
    }
}

@Composable
internal fun SmallButton(
    glyph: String,
    description: String,
    onClick: () -> Unit,
) {
    val bench = KnackTheme.bench
    Box(
        Modifier
            .size(SmallButtonSize)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, style = KnackTheme.type.bodyBold, color = bench.onPaper)
    }
}

@Composable
private fun AddStepRow(
    procedure: Procedure,
    onChange: (Procedure) -> Unit,
) {
    val newStep = stringResource(Res.string.editor_new_step)
    val newItem = stringResource(Res.string.editor_new_item)
    val left = stringResource(Res.string.editor_new_pile_left)
    val right = stringResource(Res.string.editor_new_pile_right)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp)) {
        SectionLabel(stringResource(Res.string.editor_add_step))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (kind in NewStep.entries) {
                BenchOutlinedButton(
                    "+ ${newStepLabel(kind)}",
                    { onChange(KitEdits.addStep(procedure, kind, newStep, newItem, left, right)) },
                    Modifier.testTag("editor-add-${kind.name.lowercase()}"),
                )
            }
        }
    }
}

private val SmallButtonSize = 40.dp
private val ValueFieldWidth = 170.dp
