package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.FeedbackSink
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.NumericStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TICKS = 10
private const val CONTINUOUS_HAPTIC_STEPS = 20
private const val BAND_ALPHA = 0.45f
private const val KNOB_FRACTION = 0.22f
private const val NEEDLE_REACH = 0.8f
private const val TICK_INNER = 0.82f
private const val DEGREES_TO_RADIANS = (PI / 180).toFloat()
private const val VERDICT_KEY = "value"

/** Index of the haptic "notch" [value] falls in, so each notch passed gives one tick. */
private fun notchOf(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
): Int {
    val notch = if (step > 0f) step else (range.endInclusive - range.start) / CONTINUOUS_HAPTIC_STEPS
    return ((value - range.start) / notch).roundToInt()
}

internal fun FeedbackSink.tickIfNotchChanged(
    old: Float,
    new: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
) {
    if (notchOf(old, range, step) != notchOf(new, range, step)) onEvent(FeedbackEvent.Tick)
}

/**
 * A rotary dial the learner turns by dragging around it (mouse, finger or hand). Generic: the
 * caller owns [value] and decides if it is right, then passes [mark]. [band] highlights a range on the
 * dial, e.g. the tolerance after checking. Screen readers can set the value directly.
 */
@Composable
fun Dial(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    onValueChangeFinished: () -> Unit = {},
    band: ClosedFloatingPointRange<Float>? = null,
    mark: Mark = Mark.None,
    format: (Float) -> String = { formatValue(it, step) },
    enabled: Boolean = true,
) {
    val feedback = rememberFeedback()
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    VerdictFeedback(mapOf(VERDICT_KEY to mark))

    fun update(new: Float) {
        if (new == currentValue) return
        feedback.tickIfNotchChanged(currentValue, new, valueRange, step)
        currentOnChange(new)
    }

    val bench = KnackTheme.bench
    val colors =
        DialColors(
            track = bench.panel,
            ink = bench.ink,
            ticks = bench.help,
            value = markColor(mark, bench.brassButton),
            band = KnackTheme.feedback.correct.copy(alpha = BAND_ALPHA),
            knob = bench.brassButton,
            knobRing = bench.brassShadow,
        )
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(200.dp)
                .graphicsLayer { translationX = shakeX.value }
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(value, valueRange)
                    if (enabled) {
                        setProgress { target ->
                            update(snapToStep(target, valueRange, step))
                            currentOnFinished()
                            true
                        }
                    }
                }.pointerInput(enabled, valueRange, step) {
                    if (!enabled) return@pointerInput
                    val center = Offset(size.width / 2f, size.height / 2f)
                    detectDragGestures(
                        onDragStart = { update(dialValueAt(it, center, valueRange, step)) },
                        onDragEnd = { currentOnFinished() },
                        onDragCancel = { currentOnFinished() },
                    ) { change, _ ->
                        change.consume()
                        update(dialValueAt(change.position, center, valueRange, step))
                    }
                },
    ) {
        Canvas(Modifier.matchParentSize()) { drawDial(value, valueRange, band, colors) }
        // The value sits in the open gap at the bottom of the arc, clear of the needle.
        Text(
            format(value),
            style = KnackTheme.type.bodyBold,
            color = bench.title,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp).testTag("dial-value"),
        )
    }
}

private class DialColors(
    val track: Color,
    val ink: Color,
    val ticks: Color,
    val value: Color,
    val band: Color,
    val knob: Color,
    val knobRing: Color,
)

private fun DrawScope.drawDial(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    band: ClosedFloatingPointRange<Float>?,
    colors: DialColors,
) {
    val stroke = 12.dp.toPx()
    val radius = min(size.width, size.height) / 2 - stroke
    val topLeft = center - Offset(radius, radius)
    val arcSize = Size(radius * 2, radius * 2)
    val style = Stroke(stroke, cap = StrokeCap.Round)
    val outline = Stroke(stroke + InkWidth.toPx() * 2, cap = StrokeCap.Round)
    drawArc(colors.ink, DIAL_START_DEGREES, DIAL_SWEEP_DEGREES, useCenter = false, topLeft, arcSize, style = outline)
    drawArc(colors.track, DIAL_START_DEGREES, DIAL_SWEEP_DEGREES, useCenter = false, topLeft, arcSize, style = style)
    val angle = dialAngleFor(value, range)
    drawArc(
        colors.value,
        DIAL_START_DEGREES,
        angle - DIAL_START_DEGREES,
        useCenter = false,
        topLeft,
        arcSize,
        style = style,
    )
    // The band goes on top, so the target stays visible when the value passes it.
    band?.let {
        val from = dialAngleFor(it.start, range)
        drawArc(
            colors.band,
            from,
            dialAngleFor(it.endInclusive, range) - from,
            useCenter = false,
            topLeft,
            arcSize,
            style = style,
        )
    }
    for (i in 0..TICKS) {
        val a = (DIAL_START_DEGREES + DIAL_SWEEP_DEGREES * i / TICKS) * DEGREES_TO_RADIANS
        val dir = Offset(cos(a), sin(a))
        drawLine(colors.ticks, center + dir * (radius * TICK_INNER), center + dir * (radius - stroke), 2.dp.toPx())
    }
    // The needle starts at the knob's center and points at the value on the arc.
    val dir = Offset(cos(angle * DEGREES_TO_RADIANS), sin(angle * DEGREES_TO_RADIANS))
    val tip = center + dir * (radius * NEEDLE_REACH)
    drawLine(colors.ink, center, tip, 7.dp.toPx(), StrokeCap.Round)
    drawLine(colors.knob, center, tip, 3.dp.toPx(), StrokeCap.Round)
    // The knob is a brass hub with an ink rim, over the needle's root.
    val knob = radius * KNOB_FRACTION
    drawCircle(colors.ink, knob + InkWidth.toPx())
    drawCircle(colors.knob, knob)
    drawCircle(colors.knobRing, knob - InkWidth.toPx() * 2, style = Stroke(2.dp.toPx()))
}

/**
 * A slider with a readout, for values set along a line. Generic, like [Dial]: the caller owns
 * [value], passes [mark], and can show [band] (e.g. the tolerance) inside the track.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ValueSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    onValueChangeFinished: () -> Unit = {},
    band: ClosedFloatingPointRange<Float>? = null,
    mark: Mark = Mark.None,
    format: (Float) -> String = { formatValue(it, step) },
    enabled: Boolean = true,
) {
    val feedback = rememberFeedback()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    VerdictFeedback(mapOf(VERDICT_KEY to mark))
    val active = markColor(mark, KnackTheme.bench.brassButton)
    val bandColor = KnackTheme.feedback.correct.copy(alpha = BAND_ALPHA)
    val colors =
        SliderDefaults.colors(
            thumbColor = active,
            activeTrackColor = active,
            inactiveTrackColor = KnackTheme.bench.panel,
        )
    val steps = if (step > 0f) ((valueRange.endInclusive - valueRange.start) / step).roundToInt() - 1 else 0

    Column(modifier.graphicsLayer { translationX = shakeX.value }, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(format(value), style = NumericStyle)
        Slider(
            value = value,
            onValueChange = { raw ->
                // Material's stepped slider reports values like 11.999999; hand the caller exact steps.
                val new = snapToStep(raw, valueRange, step)
                if (new != value) {
                    feedback.tickIfNotchChanged(value, new, valueRange, step)
                    onValueChange(new)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            onValueChangeFinished = onValueChangeFinished,
            colors = colors,
            steps = steps.coerceAtLeast(0),
            valueRange = valueRange,
            track = { state ->
                Box {
                    SliderDefaults.Track(sliderState = state, colors = colors, enabled = enabled)
                    if (band != null) {
                        Canvas(Modifier.matchParentSize()) { drawBand(band, valueRange, bandColor) }
                    }
                }
            },
        )
    }
}

private fun DrawScope.drawBand(
    band: ClosedFloatingPointRange<Float>,
    range: ClosedFloatingPointRange<Float>,
    color: Color,
) {
    val span = range.endInclusive - range.start
    val from = (band.start - range.start) / span * size.width
    val to = (band.endInclusive - range.start) / span * size.width
    drawRect(color, Offset(from, 0f), Size(to - from, size.height))
}
