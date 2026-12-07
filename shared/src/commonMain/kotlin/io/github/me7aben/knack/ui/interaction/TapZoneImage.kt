package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.FeedbackColors
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme

private const val DEFAULT_ASPECT_RATIO = 4f / 3f
private const val PULSE_MILLIS = 450
private const val SEGMENT_MILLIS = 250
private const val MARK_FILL_ALPHA = 0.35f
private const val ZONE_OUTLINE_ALPHA = 0.7f
private val ZoneDash = floatArrayOf(12f, 8f)

private data class Pulse(
    val center: Offset,
    val hit: Boolean,
    val serial: Int,
)

/**
 * An image with tappable [zones]. Generic: it knows nothing about procedures. Each tap on a zone is
 * reported through [onZoneTapped]; taps outside every zone go to [onMiss] with normalized coordinates.
 *
 * The caller owns the answer: it passes [marks] to color zones as correct or critical and, in
 * [TapMode.Sequence], the [path] of zone ids tapped so far, which is drawn as numbered stops joined by
 * a line (the newest segment grows in).
 */
@Composable
fun TapZoneImage(
    painter: Painter,
    zones: List<TapZone>,
    onZoneTapped: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    mode: TapMode = TapMode.Single,
    path: List<String> = emptyList(),
    marks: Map<String, Mark> = emptyMap(),
    showZones: Boolean = false,
    enabled: Boolean = true,
    onMiss: (Offset) -> Unit = {},
) {
    var pulse by remember { mutableStateOf<Pulse?>(null) }
    val pulseProgress = remember { Animatable(1f) }
    val segmentProgress = remember { Animatable(1f) }
    val textMeasurer = rememberTextMeasurer()
    val colors = zoneColors()
    val labelStyle = KnackTheme.type.label

    VerdictFeedback(marks)
    LaunchedEffect(pulse) {
        if (pulse == null) return@LaunchedEffect
        pulseProgress.snapTo(0f)
        pulseProgress.animateTo(1f, tween(PULSE_MILLIS))
    }
    LaunchedEffect(path.size) {
        if (mode != TapMode.Sequence || path.size < 2) return@LaunchedEffect
        segmentProgress.snapTo(0f)
        segmentProgress.animateTo(1f, tween(SEGMENT_MILLIS))
    }

    Box(modifier.aspectRatio(painter.aspectRatio())) {
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize(),
        )
        Canvas(
            Modifier.matchParentSize().zoneTaps(enabled, zones, onZoneTapped, onMiss) { point, hit ->
                pulse = Pulse(point, hit, serial = (pulse?.serial ?: 0) + 1)
            },
        ) {
            for (zone in zones) drawZone(zone, marks[zone.id] ?: Mark.None, showZones, colors)
            if (mode == TapMode.Sequence) {
                drawPath(zones, path, segmentProgress.value, colors, textMeasurer, labelStyle)
            }
            pulse?.let { drawPulse(it, pulseProgress.value, colors) }
        }
    }
}

private fun Painter.aspectRatio(): Float =
    intrinsicSize
        .takeIf { it.isSpecified && it.width > 0f && it.height > 0f }
        ?.let { it.width / it.height } ?: DEFAULT_ASPECT_RATIO

@Composable
private fun zoneColors() =
    ZoneColors(
        accent = KnackTheme.bench.brass,
        onAccent = KnackTheme.bench.onBrass,
        miss = KnackTheme.bench.help,
        feedback = KnackTheme.feedback,
        bench = KnackTheme.bench,
    )

/** Turns taps into zone hits or normalized misses; [onPulse] gets every tap for the ripple. */
@Composable
private fun Modifier.zoneTaps(
    enabled: Boolean,
    zones: List<TapZone>,
    onZoneTapped: (String) -> Unit,
    onMiss: (Offset) -> Unit,
    onPulse: (point: Offset, hit: Boolean) -> Unit,
): Modifier {
    val feedback = rememberFeedback()
    val currentOnZoneTapped by rememberUpdatedState(onZoneTapped)
    val currentOnMiss by rememberUpdatedState(onMiss)
    val currentOnPulse by rememberUpdatedState(onPulse)
    return pointerInput(enabled, zones) {
        if (!enabled) return@pointerInput
        detectTapGestures { point ->
            val area = size.toSize()
            if (area.width <= 0f || area.height <= 0f) return@detectTapGestures
            val zone = hitTest(zones, point, area, minTouch = 40.dp.toPx())
            currentOnPulse(point, zone != null)
            if (zone != null) {
                feedback.play(FeedbackEvent.Tick)
                currentOnZoneTapped(zone.id)
            } else {
                currentOnMiss(Offset(point.x / area.width, point.y / area.height))
            }
        }
    }
}

private class ZoneColors(
    val accent: Color,
    val onAccent: Color,
    val miss: Color,
    val feedback: FeedbackColors,
    val bench: BenchColors,
)

private const val BADGE_SIDE = 26

private fun DrawScope.drawZone(
    zone: TapZone,
    mark: Mark,
    showOutline: Boolean,
    colors: ZoneColors,
) {
    val rect = zone.toRect(size)
    if (mark != Mark.None) {
        val markColor = colors.feedback.colorFor(mark, colors.accent)
        // A common mistake is only outlined (never filled); a correct or critical zone is tinted too.
        if (mark != Mark.Wrong) drawRect(markColor.copy(alpha = MARK_FILL_ALPHA), rect.topLeft, rect.size)
        drawRect(markColor, rect.topLeft, rect.size, style = Stroke(MarkWidth.toPx()))
        val side = BADGE_SIDE.dp.toPx()
        translate(rect.right - side * BADGE_OVERHANG_X, rect.top - side * BADGE_OVERHANG_Y) {
            drawMarkBadge(mark, side, colors.feedback, colors.bench)
        }
    } else if (showOutline) {
        drawRect(
            color = colors.accent.copy(alpha = ZONE_OUTLINE_ALPHA),
            topLeft = rect.topLeft,
            size = rect.size,
            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(ZoneDash)),
        )
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawPath(
    zones: List<TapZone>,
    path: List<String>,
    lastSegmentProgress: Float,
    colors: ZoneColors,
    textMeasurer: TextMeasurer,
    labelStyle: TextStyle,
) {
    val byId = zones.associateBy { it.id }
    val stops = path.mapNotNull { byId[it]?.toRect(size)?.center }
    val stroke = 4.dp.toPx()
    stops.zipWithNext().forEachIndexed { i, (from, to) ->
        val end = if (i == stops.lastIndex - 1) from + (to - from) * lastSegmentProgress else to
        drawLine(colors.accent, from, end, strokeWidth = stroke, cap = StrokeCap.Round)
    }
    val radius = 13.dp.toPx()
    for ((i, center) in stops.withIndex()) {
        drawCircle(colors.bench.ink, radius + InkWidth.toPx(), center)
        drawCircle(colors.accent, radius, center)
        val label = textMeasurer.measure((i + 1).toString(), labelStyle.copy(color = colors.onAccent))
        drawText(label, topLeft = center - Offset(label.size.width / 2f, label.size.height / 2f))
    }
}

private fun DrawScope.drawPulse(
    pulse: Pulse,
    progress: Float,
    colors: ZoneColors,
) {
    if (progress >= 1f) return
    val color = if (pulse.hit) colors.accent else colors.miss
    drawCircle(
        color = color.copy(alpha = 1f - progress),
        radius = 8.dp.toPx() + (36.dp.toPx() - 8.dp.toPx()) * progress,
        center = pulse.center,
        style = Stroke(3.dp.toPx()),
    )
}
