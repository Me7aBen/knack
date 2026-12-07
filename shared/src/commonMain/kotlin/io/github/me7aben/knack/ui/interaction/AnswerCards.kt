package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme

/**
 * Answer cards for a short question: the learner picks one, then checks it. Generic: the caller
 * owns [selected] and hears every pick through [onSelect]; [marks] (by option id) show the verdict.
 * The picked card is pressed flat on the mat with a brass outline and a filled letter.
 */
@Composable
fun AnswerCards(
    options: List<AnswerOption>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    VerdictFeedback(marks)
    Column(
        modifier.verticalScroll(rememberScrollState()).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        for ((index, option) in options.withIndex()) {
            AnswerCard(
                option,
                letter = ('A' + index).toString(),
                picked = option.id == selected,
                mark = marks[option.id] ?: Mark.None,
                enabled = enabled,
            ) { onSelect(option.id) }
        }
    }
}

@Composable
private fun AnswerCard(
    option: AnswerOption,
    letter: String,
    picked: Boolean,
    mark: Mark,
    enabled: Boolean,
    onPick: () -> Unit,
) {
    val haptic = rememberHaptics()
    val bench = KnackTheme.bench
    val neutral = if (picked) bench.brass else bench.ink
    val border by animateColorAsState(markColor(mark, neutral))
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .testTag("answer-${option.id}")
            .graphicsLayer { translationX = shakeX.value }
            .markBadge(mark)
            .drawBehind {
                // A picked card is pressed flat on the mat: no shadow.
                if (!picked) {
                    val offset = 3.dp.toPx()
                    translate(offset, offset) {
                        drawOutline(
                            shape.createOutline(size, layoutDirection, this),
                            bench.ink.copy(alpha = SHADOW_ALPHA),
                        )
                    }
                }
            }.background(bench.paper, shape)
            .border(if (mark == Mark.None && !picked) InkWidth else MarkWidth, border, shape)
            .selectable(selected = picked, enabled = enabled, role = Role.RadioButton) {
                haptic.perform(Haptic.Selection)
                onPick()
            }.heightIn(min = Bench.RowHeight)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LetterCoin(letter, picked)
        Text(option.label, style = KnackTheme.type.bodyBold, color = bench.onPaper, modifier = Modifier.weight(1f))
    }
}

/** The answer's letter in a coin: brass when picked, paper otherwise. */
@Composable
private fun LetterCoin(
    letter: String,
    picked: Boolean,
) {
    val bench = KnackTheme.bench
    Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(36.dp)) {
            drawCircle(if (picked) bench.brassButton else bench.paper)
            drawCircle(bench.ink, style = Stroke(InkWidth.toPx()), radius = size.minDimension / 2 - InkWidth.toPx() / 2)
        }
        Text(letter, style = KnackTheme.type.bodyBold, color = if (picked) bench.onBrass else bench.onPaper)
    }
}

private const val SHADOW_ALPHA = 0.4f
