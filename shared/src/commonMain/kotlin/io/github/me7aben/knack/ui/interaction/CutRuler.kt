package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.KnackTheme

/** Which end of the ruler is zero: the subject is measured from there. */
enum class RulerOrigin { Left, Right }

/**
 * Where things are on a [CutRuler], in pixels, for the caller's drawing of the subject (a cable, a
 * board…). The subject lies in the band from [subjectTop] to [subjectBottom].
 */
class RulerGeometry internal constructor(
    val zeroX: Float,
    val pxPerUnit: Float,
    val origin: RulerOrigin,
    val cutX: Float,
    val subjectTop: Float,
    val subjectBottom: Float,
    val width: Float,
) {
    private val direction = if (origin == RulerOrigin.Left) 1 else -1

    /** The x of [value] units from zero. */
    fun xOf(value: Float): Float = zeroX + direction * value * pxPerUnit

    val subjectCenterY: Float get() = (subjectTop + subjectBottom) / 2
}

private const val VISIBLE_MARGIN = 1.2f
private const val SIDE_PADDING_DP = 20
private const val CUTTER_TOP_DP = 8
private const val SUBJECT_TOP_DP = 50
private const val SUBJECT_BOTTOM_DP = 126
private const val RULER_TOP_DP = 136
private const val RULER_HEIGHT_DP = 46
private const val HEIGHT_DP = 192
private const val LABEL_EVERY = 10
private const val MID_EVERY = 5
private const val MIN_PX_PER_TICK = 4f

/**
 * A ruler with a cutter the learner slides along it to a length: how much jacket to strip, where to
 * cut the wires. Generic like [Dial]: the caller owns [value], decides if it is right and passes
 * [mark]; [subject] draws what is being measured over the ruler, given its [RulerGeometry]. Values
 * are measured from the [origin] end; the ruler shows a little more than [valueRange] so the cut
 * never sits at the very edge, and [leadIn] (a fraction of the width) is kept before zero for what
 * the subject has there, e.g. the jacket the wires come out of. Screen readers set the value directly.
 */
@Composable
fun CutRuler(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    onValueChangeFinished: () -> Unit = {},
    mark: Mark = Mark.None,
    format: (Float) -> String = { formatValue(it, step) },
    origin: RulerOrigin = RulerOrigin.Left,
    leadIn: Float = 0f,
    enabled: Boolean = true,
    subject: DrawScope.(RulerGeometry) -> Unit = {},
) {
    val feedback = rememberFeedback()
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    VerdictFeedback(mapOf("value" to mark))
    val measurer = rememberTextMeasurer()
    val bench = KnackTheme.bench
    val colors =
        RulerColors(
            ruler = Color(0xFFF2E6C9),
            ink = bench.ink,
            cut = markColor(mark, bench.brassButton),
            blade = Color(0xFFB8C2C7),
            label = KnackTheme.type.smallBold.copy(color = bench.ink),
            value = KnackTheme.type.bodyBold.copy(color = bench.ink),
        )
    val visible = valueRange.endInclusive * VISIBLE_MARGIN

    fun update(new: Float) {
        if (new == currentValue) return
        feedback.tickIfNotchChanged(currentValue, new, valueRange, step)
        currentOnChange(new)
    }

    Box(
        modifier
            .fillMaxWidth()
            .height(HEIGHT_DP.dp)
            .graphicsLayer { translationX = shakeX.value }
            .semantics {
                stateDescription = format(value)
                progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                if (enabled) {
                    setProgress { target ->
                        update(snapToStep(target, valueRange, step))
                        currentOnFinished()
                        true
                    }
                }
            }.pointerInput(enabled, valueRange, step, origin, leadIn) {
                if (!enabled) return@pointerInput

                fun valueAt(
                    x: Float,
                    width: Float,
                ): Float {
                    val geometry = geometry(width, visible, origin, 0f, leadIn)
                    val raw = (x - geometry.zeroX) / geometry.pxPerUnit * if (origin == RulerOrigin.Left) 1 else -1
                    return snapToStep(raw, valueRange, step)
                }
                detectDragGestures(
                    onDragStart = { update(valueAt(it.x, size.width.toFloat())) },
                    onDragEnd = { currentOnFinished() },
                    onDragCancel = { currentOnFinished() },
                ) { change, _ ->
                    change.consume()
                    update(valueAt(change.position.x, size.width.toFloat()))
                }
            },
    ) {
        Canvas(Modifier.fillMaxWidth().height(HEIGHT_DP.dp)) {
            val geometry = geometry(size.width, visible, origin, value, leadIn)
            subject(geometry)
            drawRuler(geometry, visible, colors, measurer)
            drawCutter(geometry, format(value), colors, measurer)
        }
    }
}

private class RulerColors(
    val ruler: Color,
    val ink: Color,
    val cut: Color,
    val blade: Color,
    val label: TextStyle,
    val value: TextStyle,
)

private fun Density.geometry(
    width: Float,
    visible: Float,
    origin: RulerOrigin,
    value: Float,
    leadIn: Float,
): RulerGeometry {
    val side = SIDE_PADDING_DP.dp.toPx()
    val lead = width * leadIn
    val pxPerUnit = (width - side * 2 - lead) / visible
    val zeroX = if (origin == RulerOrigin.Left) side + lead else width - side - lead
    val top = SUBJECT_TOP_DP.dp.toPx()
    val bottom = SUBJECT_BOTTOM_DP.dp.toPx()
    val direction = if (origin == RulerOrigin.Left) 1 else -1
    return RulerGeometry(zeroX, pxPerUnit, origin, zeroX + direction * value * pxPerUnit, top, bottom, width)
}

/** A wooden-yellow ruler: a tick per unit (when they fit), longer every 5, numbered every 10. */
private fun DrawScope.drawRuler(
    g: RulerGeometry,
    visible: Float,
    colors: RulerColors,
    measurer: TextMeasurer,
) {
    val top = RULER_TOP_DP.dp.toPx()
    val height = RULER_HEIGHT_DP.dp.toPx()
    val corner = CornerRadius(6.dp.toPx())
    drawRoundRect(colors.ruler, Offset(0f, top), Size(size.width, height), corner)
    drawRoundRect(colors.ink, Offset(0f, top), Size(size.width, height), corner, style = Stroke(2.dp.toPx()))
    val every = if (g.pxPerUnit >= MIN_PX_PER_TICK) 1 else MID_EVERY
    var unit = 0
    while (unit <= visible) {
        val x = g.xOf(unit.toFloat())
        val long =
            when {
                unit % LABEL_EVERY == 0 -> 0.5f
                unit % MID_EVERY == 0 -> 0.34f
                else -> 0.2f
            }
        drawLine(colors.ink, Offset(x, top), Offset(x, top + height * long), 1.5.dp.toPx())
        if (unit % LABEL_EVERY == 0) {
            val text = measurer.measure(unit.toString(), colors.label)
            drawText(text, topLeft = Offset(x - text.size.width / 2f, top + height - text.size.height - 3.dp.toPx()))
        }
        unit += every
    }
}

/** The cutter: a steel blade across the subject at the cut, its brass handle and the value above. */
private fun DrawScope.drawCutter(
    g: RulerGeometry,
    label: String,
    colors: RulerColors,
    measurer: TextMeasurer,
) {
    val x = g.cutX
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    drawLine(
        colors.ink,
        Offset(x, g.subjectTop - 6.dp.toPx()),
        Offset(x, RULER_TOP_DP.dp.toPx()),
        2.dp.toPx(),
        pathEffect = dash,
    )
    // The blade: a steel wedge pointing down onto the subject.
    val bladeTop = g.subjectTop - 26.dp.toPx()
    val half = 9.dp.toPx()
    val blade =
        Path().apply {
            moveTo(x - half, bladeTop)
            lineTo(x + half, bladeTop)
            lineTo(x, g.subjectTop - 2.dp.toPx())
            close()
        }
    drawPath(blade, colors.blade)
    drawPath(blade, colors.ink, style = Stroke(2.dp.toPx()))
    // The value on a brass tag that is also the handle.
    val text = measurer.measure(label, colors.value)
    val pad = 8.dp.toPx()
    val tag = Size(text.size.width + pad * 2, text.size.height + 4.dp.toPx())
    val left = (x - tag.width / 2).coerceIn(0f, size.width - tag.width)
    val tagTop = CUTTER_TOP_DP.dp.toPx()
    val corner = CornerRadius(tag.height / 2)
    // The stem goes under the tag: with a large font the tag reaches below the blade's top.
    drawLine(colors.ink, Offset(x, tagTop + tag.height / 2), Offset(x, bladeTop), 3.dp.toPx())
    drawRoundRect(colors.cut, Offset(left, tagTop), tag, corner)
    drawRoundRect(colors.ink, Offset(left, tagTop), tag, corner, style = Stroke(2.dp.toPx()))
    drawText(text, topLeft = Offset(left + pad, tagTop + 2.dp.toPx()))
}
