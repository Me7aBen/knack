package io.github.me7aben.knack.ui.kit

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.TapZone
import io.github.me7aben.knack.ui.interaction.hitTest
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.prefersReducedMotion
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B

private const val FLOW_MILLIS = 900
private const val DASH = 10f
private const val FLOW_WIDTH = 5f
private const val BADGE_RADIUS = 13f
private const val BADGE_TEXT = 13f
private const val BADGE_OUTLINE = 2.5f
private const val NEXT_RING = 30f
private const val NEXT_RING_WIDTH = 4f
private const val ZONE_OUTLINE_ALPHA = 0.35f
private val FlowColor = Color(0xFFF0B03C)

/**
 * Following the current on the finished breadboard: tap the stops in order. A legend under the
 * board names the stops with their numbers and colors; in practice mode [next] is the stop to tap
 * now, ringed on the board and outlined in the legend. Each tap gets its number next to the stop,
 * and the current flows as animated dashes along the taps that are in the right order so far.
 *
 * [zones] are in normalized coordinates of the board drawing ([art]); [path] holds the taps so far.
 */
@Composable
fun TraceScene(
    art: Painter,
    zones: List<TapZone>,
    stops: List<TraceStop>,
    path: List<String>,
    onZoneTapped: (String) -> Unit,
    modifier: Modifier = Modifier,
    next: String? = null,
    marks: Map<String, Mark> = emptyMap(),
) {
    val correctPrefix = path.zip(stops).takeWhile { (tap, stop) -> tap == stop.zoneId }.map { it.first }
    // The current only flows once two stops are joined, and never with reduced motion.
    val phase = rememberFlow(correctPrefix.size > 1 && !prefersReducedMotion())
    val text = rememberTextMeasurer(SceneText.CACHE)
    val currentZones by rememberUpdatedState(zones)
    val currentOnZone by rememberUpdatedState(onZoneTapped)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .graphicsLayer()
                .testTag("trace-board")
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val (scale, offset) = B.fit(size.toSize())
                        val point = (tap - offset) / scale
                        hitTest(
                            currentZones,
                            point,
                            B.DesignSize,
                            TOUCH.dp.toPx() / scale,
                        )?.let { currentOnZone(it.id) }
                    }
                },
        ) {
            val (scale, offset) = B.fit(size)
            withTransform({
                translate(offset.x, offset.y)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                with(art) { draw(B.DesignSize) }
                drawTrace(TraceLook(zones, stops, path, correctPrefix, next, marks), phase, text)
            }
        }
        TraceLegend(stops, path, next)
    }
}

private const val TOUCH = 48f

@Composable
private fun rememberFlow(active: Boolean): State<Float> =
    if (active) {
        rememberInfiniteTransition().animateFloat(
            0f,
            DASH * 2,
            infiniteRepeatable(tween(FLOW_MILLIS, easing = LinearEasing), RepeatMode.Restart),
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

private class TraceLook(
    val zones: List<TapZone>,
    val stops: List<TraceStop>,
    val path: List<String>,
    val correctPrefix: List<String>,
    val next: String?,
    val marks: Map<String, Mark>,
)

/** The zone outlines, the next stop's ring, the flowing current and the tap numbers. */
private fun DrawScope.drawTrace(
    look: TraceLook,
    phase: State<Float>,
    text: TextMeasurer,
) {
    val rects = look.zones.associate { it.id to it.toRect(B.DesignSize) }
    for (rect in rects.values) {
        drawRect(SceneInk.EmptySlot.copy(alpha = ZONE_OUTLINE_ALPHA), rect.topLeft, rect.size, style = Stroke(2f))
    }
    look.next?.let { id ->
        rects[id]?.let { drawCircle(SceneInk.BrassButton, NEXT_RING, it.center, style = Stroke(NEXT_RING_WIDTH)) }
    }
    val flow = look.correctPrefix.mapNotNull { rects[it]?.center }
    if (flow.size > 1) {
        val line =
            Path().apply {
                moveTo(flow.first().x, flow.first().y)
                flow.drop(1).forEach { lineTo(it.x, it.y) }
            }
        // The dash phase is read here, while drawing, so the flow animates without recomposing.
        drawPath(
            line,
            FlowColor,
            style =
                Stroke(
                    FLOW_WIDTH,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(DASH, DASH), -phase.value),
                ),
        )
    }
    val offsets = look.stops.associate { it.zoneId to it.badgeOffset }
    for ((i, id) in look.path.withIndex()) {
        val rect = rects[id] ?: continue
        val wrong = look.marks[id]?.let { it != Mark.None } == true || i >= look.correctPrefix.size
        drawBadge(
            rect.center + (offsets[id] ?: Offset.Zero),
            i + 1,
            if (wrong) SceneInk.Mistake else SceneInk.BrassButton,
            text,
        )
    }
}

private fun DrawScope.drawBadge(
    center: Offset,
    number: Int,
    fill: Color,
    text: TextMeasurer,
) {
    drawCircle(fill, BADGE_RADIUS, center)
    drawCircle(SceneInk.Ink, BADGE_RADIUS, center, style = Stroke(BADGE_OUTLINE))
    val label = text.measure("$number", designText(BADGE_TEXT, FontWeight.ExtraBold))
    drawText(label, SceneInk.Ink, center - Offset(label.size.width / 2f, label.size.height / 2f))
}

/** Where a stop's number badge sits on the board, in design units: its zone's center plus its offset. */
fun badgeCenter(
    zone: TapZone,
    stop: TraceStop,
): Offset = zone.toRect(B.DesignSize).center + stop.badgeOffset

/** The badge's footprint, in design units, for overlap checks. */
fun badgeRect(center: Offset): Rect =
    Rect(
        center - Offset(BADGE_RADIUS, BADGE_RADIUS),
        Size(
            BADGE_RADIUS * 2,
            BADGE_RADIUS * 2,
        ),
    )

/**
 * The numbered stops under the board, two per row so each name fits whole on a small phone; the
 * next one is outlined, the ones already tapped right are filled.
 */
@Composable
private fun TraceLegend(
    stops: List<TraceStop>,
    path: List<String>,
    next: String?,
) {
    Column(Modifier.fillMaxWidth().testTag("trace-legend"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        stops.withIndex().chunked(LEGEND_COLUMNS).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((i, stop) in row) {
                    LegendStop(i, stop, done = path.getOrNull(i) == stop.zoneId, isNext = stop.zoneId == next)
                }
                repeat(LEGEND_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

private const val LEGEND_COLUMNS = 2

@Composable
private fun RowScope.LegendStop(
    index: Int,
    stop: TraceStop,
    done: Boolean,
    isNext: Boolean,
) {
    val bench = KnackTheme.bench
    Row(
        Modifier
            .weight(1f)
            .background(if (done) bench.paper else bench.paper.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            .border(
                if (isNext) 3.dp else 1.5.dp,
                if (isNext) bench.brassButton else bench.ink,
                RoundedCornerShape(10.dp),
            ).padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("trace-stop-${index + 1}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            Modifier.size(22.dp).background(stop.color, CircleShape).border(1.5.dp, bench.ink, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("${index + 1}", style = KnackTheme.type.help, color = Color.White)
        }
        Text(stringResource(stop.label), style = KnackTheme.type.help, color = bench.onPaper, maxLines = 1)
    }
}
