package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.match_joined
import io.github.me7aben.knack.resources.match_open
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/** An item of the left column: a line starts here, by dragging or by tapping it. */
@Composable
internal fun LeftItem(
    item: DragPiece,
    board: MatchBoard,
    pairedWith: String?,
    right: List<DropTarget>,
    selected: Boolean,
    mark: Mark,
    enabled: Boolean,
    onTap: () -> Unit,
    onDragTo: (String) -> Unit,
    snap: Float,
) {
    val haptic = rememberHaptics()
    val feedback = rememberFeedback()
    val currentOnDragTo by rememberUpdatedState(onDragTo)
    val partner = right.firstOrNull { it.id == pairedWith }?.label
    val state = partner?.let { stringResource(Res.string.match_joined, it) } ?: stringResource(Res.string.match_open)
    MatchChip(
        item.label,
        outline = if (selected) KnackTheme.bench.brass else KnackTheme.bench.ink,
        thick = selected,
        mark = mark,
        modifier =
            Modifier
                .testTag("match-left-${item.id}")
                .onGloballyPositioned { board.lefts[item.id] = it.boundsInRoot() }
                .semantics {
                    stateDescription = state
                    this.selected = selected
                }.pointerInput(item.id, enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = { at ->
                            haptic.perform(Haptic.Selection)
                            val origin = board.lefts[item.id]?.topLeft ?: Offset.Zero
                            board.drag = LineDrag(item.id, origin - board.origin + at, null)
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            val drag = board.drag ?: return@detectDragGestures
                            val pointer = drag.pointer + amount
                            val hovered = board.rightAt(pointer, snap)
                            if (hovered != null && hovered != drag.hovered) feedback.play(FeedbackEvent.Tick)
                            board.drag = drag.copy(pointer = pointer, hovered = hovered)
                        },
                        onDragEnd = {
                            board.drag?.hovered?.let(currentOnDragTo)
                            board.drag = null
                        },
                        onDragCancel = { board.drag = null },
                    )
                }.clickable(enabled = enabled, role = Role.Button) {
                    haptic.perform(Haptic.Selection)
                    onTap()
                },
    )
}

/** An item of the right column: a line ends here. Tapping it joins the selected left item. */
@Composable
internal fun RightItem(
    item: DropTarget,
    board: MatchBoard,
    hovered: Boolean,
    armed: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
) {
    val bench = KnackTheme.bench
    MatchChip(
        item.label,
        outline = if (hovered || armed) bench.brass else bench.ink,
        thick = hovered,
        mark = Mark.None,
        modifier =
            Modifier
                .testTag("match-right-${item.id}")
                .onGloballyPositioned { board.rights[item.id] = it.boundsInRoot() }
                .semantics { role = Role.Button }
                .clickable(enabled = enabled, role = Role.Button, onClick = onTap),
    )
}

@Composable
private fun MatchChip(
    label: String,
    outline: Color,
    thick: Boolean,
    mark: Mark,
    modifier: Modifier,
) {
    val bench = KnackTheme.bench
    val border by animateColorAsState(markColor(mark, outline))
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    val shape = MaterialTheme.shapes.small
    Box(
        modifier
            .fillMaxSize()
            .graphicsLayer { translationX = shakeX.value }
            .markBadge(mark)
            .drawBehind {
                val lift = 3.dp.toPx()
                translate(lift, lift) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), bench.ink.copy(alpha = SHADOW_ALPHA))
                }
            }.background(bench.paper, shape)
            .border(if (thick || mark != Mark.None) MarkWidth else InkWidth, border, shape)
            .heightIn(min = ItemHeight)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, style = KnackTheme.type.captionBold, color = bench.onPaper)
    }
}

/**
 * The lines between the columns, as brass wire over an ink shadow, ending in brass pegs on the
 * items' edges; an open item has an empty peg. A marked pair's wire takes its mark's color, and a
 * line being drawn is a dashed wire to the finger.
 */
internal fun DrawScope.drawMatchLines(
    board: MatchBoard,
    pairs: Map<String, String>,
    marks: Map<String, Mark>,
    colors: MatchColors,
) {
    val o = board.origin
    val starts = board.lefts.mapValues { (_, r) -> Offset(r.right, r.center.y) - o }
    val ends = board.rights.mapValues { (_, r) -> Offset(r.left, r.center.y) - o }
    pairs.forEach { (l, r) ->
        val from = starts[l] ?: return@forEach
        val to = ends[r] ?: return@forEach
        val wire = colors.feedback.colorFor(marks[l] ?: Mark.None, colors.bench.brass)
        drawWire(from, to, wire, colors.bench.ink, dashed = false)
    }
    board.drag?.let { drag ->
        val from = starts[drag.from] ?: return@let
        drawWire(from, drag.pointer, colors.bench.brass, colors.bench.ink, dashed = true)
    }
    val linked = pairs.keys + pairs.values + listOfNotNull(board.drag?.from)
    (starts + ends).forEach { (id, at) -> drawPeg(at, id in linked, colors) }
}

private fun DrawScope.drawWire(
    from: Offset,
    to: Offset,
    wire: Color,
    ink: Color,
    dashed: Boolean,
) {
    val bend = (to.x - from.x) * BEND
    val path =
        Path().apply {
            moveTo(from.x, from.y)
            cubicTo(from.x + bend, from.y, to.x - bend, to.y, to.x, to.y)
        }
    val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 7.dp.toPx())) else null
    drawPath(path, ink, style = Stroke(WireInk.toPx(), cap = StrokeCap.Round, pathEffect = effect))
    drawPath(path, wire, style = Stroke(Wire.toPx(), cap = StrokeCap.Round, pathEffect = effect))
}

private fun DrawScope.drawPeg(
    at: Offset,
    filled: Boolean,
    colors: MatchColors,
) {
    val r = PegRadius.toPx()
    drawCircle(colors.bench.ink, r, at)
    drawCircle(if (filled) colors.bench.brassButton else colors.bench.paper, r - InkWidth.toPx() / 2, at)
}

private val ItemHeight = 56.dp
private val Wire = 4.dp
private val WireInk = 8.dp
private val PegRadius = 7.dp
private const val BEND = 0.5f
private const val SHADOW_ALPHA = 0.4f
