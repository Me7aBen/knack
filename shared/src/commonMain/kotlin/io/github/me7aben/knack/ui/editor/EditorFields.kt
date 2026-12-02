package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.NewStep
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_type_checklist
import io.github.me7aben.knack.resources.editor_type_choose
import io.github.me7aben.knack.resources.editor_type_drag
import io.github.me7aben.knack.resources.editor_type_explore
import io.github.me7aben.knack.resources.editor_type_hold
import io.github.me7aben.knack.resources.editor_type_match
import io.github.me7aben.knack.resources.editor_type_order
import io.github.me7aben.knack.resources.editor_type_swipe
import io.github.me7aben.knack.resources.editor_type_tap_sequence
import io.github.me7aben.knack.resources.editor_type_tap_zone
import io.github.me7aben.knack.resources.editor_type_value
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/** A text field on paper: ink outline, brass when focused, its label above the text. */
@Composable
internal fun EditorField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val bench = KnackTheme.bench
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = KnackTheme.type.smallBold) },
        singleLine = singleLine,
        minLines = minLines,
        textStyle = KnackTheme.type.body,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = bench.onPaper,
                unfocusedTextColor = bench.onPaper,
                focusedBorderColor = bench.brass,
                unfocusedBorderColor = bench.ink,
                focusedLabelColor = bench.onPaper,
                unfocusedLabelColor = bench.onPaperMuted,
                cursorColor = bench.ink,
                focusedContainerColor = bench.paper,
                unfocusedContainerColor = bench.paper,
            ),
        modifier = modifier,
    )
}

/**
 * A number field. What is typed is kept as text, so "1." or "-" can be on the way to a number;
 * [onNumber] only hears whole numbers.
 */
@Composable
internal fun NumberField(
    value: Double,
    label: String,
    modifier: Modifier = Modifier,
    onNumber: (Double) -> Unit,
) {
    var text by remember { mutableStateOf(value.plain()) }
    // A change from elsewhere (another kit, the JSON tab) replaces the text; "1." on the way to 1.5 stays.
    LaunchedEffect(value) { if (text.toNumber() != value) text = value.plain() }
    EditorField(
        text,
        { typed ->
            text = typed
            typed.toNumber()?.let(onNumber)
        },
        label,
        modifier,
        keyboardType = KeyboardType.Decimal,
    )
}

private fun String.toNumber(): Double? = replace(',', '.').toDoubleOrNull()

/** 12.0 as "12", 0.5 as "0.5". */
private fun Double.plain(): String = if (this % 1.0 == 0.0) toLong().toString() else toString()

/** What a teacher calls this kind of step. */
@Composable
internal fun stepKindLabel(step: Step): String =
    stringResource(
        when (step) {
            is Step.Checklist -> Res.string.editor_type_checklist
            is Step.Order -> Res.string.editor_type_order
            is Step.SetValue -> Res.string.editor_type_value
            is Step.Hold -> Res.string.editor_type_hold
            is Step.TapZone -> Res.string.editor_type_tap_zone
            is Step.TapSequence -> Res.string.editor_type_tap_sequence
            is Step.DragToTarget ->
                when (step.scene) {
                    Scenes.SWIPE -> Res.string.editor_type_swipe
                    Scenes.MATCH -> Res.string.editor_type_match
                    else -> Res.string.editor_type_drag
                }
            is Step.Choose -> Res.string.editor_type_choose
            is Step.Explore -> Res.string.editor_type_explore
        },
    )

@Composable
internal fun newStepLabel(kind: NewStep): String =
    stringResource(
        when (kind) {
            NewStep.Checklist -> Res.string.editor_type_checklist
            NewStep.Order -> Res.string.editor_type_order
            NewStep.Value -> Res.string.editor_type_value
            NewStep.Hold -> Res.string.editor_type_hold
            NewStep.Swipe -> Res.string.editor_type_swipe
            NewStep.Match -> Res.string.editor_type_match
            NewStep.Choose -> Res.string.editor_type_choose
        },
    )
