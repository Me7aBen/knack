package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawCheck

/**
 * A real-world checklist: the learner ticks each item after checking it on the bench. Generic: the
 * caller owns [checked] and gets every change through [onCheckedChange]; [marks] (by item id) show
 * the verdict, e.g. a critical item left unchecked.
 */
@Composable
fun Checklist(
    items: List<ChecklistItem>,
    checked: Set<String>,
    onCheckedChange: (id: String, checked: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    VerdictFeedback(marks)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (item in items) {
            ChecklistRow(
                item,
                item.id in checked,
                marks[item.id] ?: Mark.None,
                enabled,
            ) { onCheckedChange(item.id, it) }
        }
    }
}

@Composable
private fun ChecklistRow(
    item: ChecklistItem,
    checked: Boolean,
    mark: Mark,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val haptic = rememberHaptics()
    val bench = KnackTheme.bench
    val feedback = KnackTheme.feedback
    val border by animateColorAsState(markColor(mark, bench.ink))
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeX.value }
            .markBadge(mark)
            .drawBehind {
                // A ticked row is pressed flat on the mat: no shadow.
                if (!checked) {
                    val offset = 3.dp.toPx()
                    translate(offset, offset) {
                        drawOutline(
                            shape.createOutline(size, layoutDirection, this),
                            bench.ink.copy(alpha = SHADOW_ALPHA),
                        )
                    }
                }
            }.background(bench.paper, shape)
            .border(if (mark == Mark.None) InkWidth else MarkWidth, border, shape)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox) { now ->
                haptic.perform(Haptic.Selection)
                onChange(now)
            }.heightIn(min = Bench.RowHeight)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val tick = if (mark == Mark.Critical) feedback.critical else feedback.correct
        Canvas(Modifier.size(36.dp)) {
            val corner = CornerRadius(9.dp.toPx())
            drawRoundRect(if (checked) tick else Color.White, cornerRadius = corner)
            drawRoundRect(bench.ink, cornerRadius = corner, style = Stroke(InkWidth.toPx()))
            if (checked) drawCheck(Color.White, 3.5.dp.toPx())
        }
        Text(item.label, style = KnackTheme.type.bodyBold, color = bench.onPaper)
    }
}

private const val SHADOW_ALPHA = 0.4f
