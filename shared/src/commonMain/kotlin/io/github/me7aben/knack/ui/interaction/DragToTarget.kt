package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawBrassTarget
import kotlin.math.roundToInt

/** A piece the learner drags onto a target. */
@Immutable
data class DragPiece(
    val id: String,
    val label: String,
    val swatch: Swatch? = null,
)

/**
 * Where a piece can be dropped. With an image (placing), [zone] says where the target is on it;
 * without one (classifying), targets are labeled bins and [zone] is ignored.
 */
@Immutable
data class DropTarget(
    val id: String,
    val label: String,
    val zone: TapZone? = null,
)

/** Inline: one line, in the tray. Wrapped: up to two lines, in bins. Compact: swatch only, on an image. */
private enum class ChipStyle { Inline, Wrapped, Compact }

private const val DRAGGED_SCALE = 1.06f
private const val GHOST_ALPHA = 0.35f
private const val EMPTY_LABEL_ALPHA = 0.7f

/**
 * Pieces start in a tray and are dragged onto [targets]. Generic: it knows nothing about procedures.
 * The caller owns [placement] (piece id to target id; missing means in the tray) and updates it from
 * [onDrop], which gets the target id, or null when a placed piece is dropped back on the tray.
 * Dropping elsewhere does nothing. Targets attract a piece that is released close to them.
 *
 * Without [image] the targets are bins, for classifying. With it, each target is a zone of the image,
 * for placing parts. [marks] are by piece id.
 */
@Composable
fun DragToTarget(
    pieces: List<DragPiece>,
    targets: List<DropTarget>,
    placement: Map<String, String>,
    onDrop: (pieceId: String, targetId: String?) -> Unit,
    modifier: Modifier = Modifier,
    image: Painter? = null,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    val state = remember { DragBoardState() }
    VerdictFeedback(marks)
    val chip: @Composable (DragPiece, ChipStyle) -> Unit = { piece, style ->
        DraggablePiece(piece, marks[piece.id] ?: Mark.None, state, enabled, placement[piece.id], style, onDrop)
    }
    Box(modifier.onGloballyPositioned { state.board = it }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Tray(pieces.filter { it.id !in placement }, state, chip)
            val byTarget = pieces.filter { it.id in placement }.groupBy { placement.getValue(it.id) }
            if (image == null) {
                Bins(targets, byTarget, state, chip)
            } else {
                ImageTargets(image, targets, byTarget, state, chip)
            }
        }
        state.drag?.let { DraggedPiece(it, marks[it.piece.id] ?: Mark.None) }
    }
}

@Composable
private fun Tray(
    pieces: List<DragPiece>,
    state: DragBoardState,
    chip: @Composable (DragPiece, ChipStyle) -> Unit,
) {
    DropArea(TRAY_ID, state, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
        FlowRow(
            modifier = Modifier.padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (piece in pieces) chip(piece, ChipStyle.Inline)
        }
    }
}

@Composable
private fun Bins(
    targets: List<DropTarget>,
    byTarget: Map<String, List<DragPiece>>,
    state: DragBoardState,
    chip: @Composable (DragPiece, ChipStyle) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (target in targets) {
            DropArea(target.id, state, Modifier.weight(1f).heightIn(min = 140.dp)) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(target.label, style = KnackTheme.type.bodyBold, maxLines = 1)
                    for (piece in byTarget[target.id].orEmpty()) chip(piece, ChipStyle.Wrapped)
                }
            }
        }
    }
}

@Composable
private fun ImageTargets(
    image: Painter,
    targets: List<DropTarget>,
    byTarget: Map<String, List<DragPiece>>,
    state: DragBoardState,
    chip: @Composable (DragPiece, ChipStyle) -> Unit,
) {
    val ratio = image.intrinsicSize.let { if (it.width > 0f && it.height > 0f) it.width / it.height else 4f / 3f }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(ratio)) {
        Image(
            image,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize(),
        )
        val density = LocalDensity.current
        for (target in targets) {
            val zone = target.zone ?: continue
            val rect = zone.toRect(with(density) { Size(maxWidth.toPx(), maxHeight.toPx()) })
            val placed = byTarget[target.id].orEmpty()
            DropArea(
                target.id,
                state,
                Modifier
                    .offset { IntOffset(rect.left.roundToInt(), rect.top.roundToInt()) }
                    .size(with(density) { rect.width.toDp() }, with(density) { rect.height.toDp() }),
                translucent = true,
            ) {
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.Center) {
                    if (placed.isEmpty()) {
                        Text(
                            target.label,
                            style = KnackTheme.type.smallBold,
                            color = KnackTheme.bench.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.alpha(EMPTY_LABEL_ALPHA),
                        )
                    } else {
                        for (piece in placed) chip(piece, ChipStyle.Compact)
                    }
                }
            }
        }
    }
}

/**
 * A region that accepts pieces. Bins and the tray are drawers on the mat; zones on an image are
 * brass dashed holes. While a piece hovers, the target glows brass.
 */
@Composable
private fun DropArea(
    id: String,
    state: DragBoardState,
    modifier: Modifier = Modifier,
    translucent: Boolean = false,
    content: @Composable () -> Unit,
) {
    val hovered = state.drag?.hovered == id
    val dragging = state.drag != null
    val bench = KnackTheme.bench
    val idle = if (translucent) Color.Transparent else bench.panel
    val container by animateColorAsState(
        if (hovered &&
            !translucent
        ) {
            bench.brass.copy(alpha = HOVER_FILL_ALPHA)
        } else {
            idle
        },
    )
    val outline by animateColorAsState(
        when {
            hovered -> bench.brass
            translucent || dragging -> bench.brass.copy(alpha = TARGET_ALPHA)
            else -> bench.help.copy(alpha = TARGET_ALPHA)
        },
    )
    val corner = 14.dp
    Box(
        modifier
            .onGloballyPositioned { state.areas[id] = it }
            .background(container, RoundedCornerShape(corner))
            .drawWithContent {
                drawContent()
                drawBrassTarget(outline, corner.toPx(), halo = hovered)
            },
    ) {
        CompositionLocalProvider(LocalContentColor provides bench.title) { content() }
    }
}

private const val HOVER_FILL_ALPHA = 0.18f
private const val TARGET_ALPHA = 0.7f

@Composable
private fun DraggablePiece(
    piece: DragPiece,
    mark: Mark,
    state: DragBoardState,
    enabled: Boolean,
    placedOn: String?,
    style: ChipStyle,
    onDrop: (String, String?) -> Unit,
) {
    val haptic = rememberHaptics()
    val feedback = rememberFeedback()
    val currentOnDrop by rememberUpdatedState(onDrop)
    val currentPlacedOn by rememberUpdatedState(placedOn)
    val snap = with(LocalDensity.current) { 24.dp.toPx() }
    val ghost = state.drag?.piece?.id == piece.id
    PieceChip(
        piece = piece,
        mark = mark,
        style = style,
        modifier =
            Modifier
                .alpha(if (ghost) GHOST_ALPHA else 1f)
                .onGloballyPositioned { state.chips[piece.id] = it }
                .pointerInput(piece.id, enabled) {
                    if (!enabled) return@pointerInput
                    detectDragGestures(
                        onDragStart = {
                            if (state.start(
                                    piece,
                                    it,
                                )
                            ) {
                                haptic.perform(Haptic.Selection)
                            }
                        },
                        onDrag = { change, amount ->
                            change.consume()
                            if (state.move(amount, snap)) feedback.play(FeedbackEvent.Tick)
                        },
                        onDragEnd = {
                            when (val target = state.end()) {
                                null -> Unit
                                TRAY_ID -> if (currentPlacedOn != null) currentOnDrop(piece.id, null)
                                else -> if (target != currentPlacedOn) currentOnDrop(piece.id, target)
                            }
                        },
                        onDragCancel = { state.cancel() },
                    )
                },
    )
}

@Composable
private fun DraggedPiece(
    drag: ActiveDrag,
    mark: Mark,
) {
    PieceChip(
        piece = drag.piece,
        mark = mark,
        elevated = true,
        modifier =
            Modifier
                .zIndex(1f)
                .offset { (drag.pointer - drag.grab).round() }
                .graphicsLayer {
                    scaleX = DRAGGED_SCALE
                    scaleY = DRAGGED_SCALE
                },
    )
}

private fun Offset.round() = IntOffset(x.roundToInt(), y.roundToInt())

@Composable
private fun PieceChip(
    piece: DragPiece,
    mark: Mark,
    modifier: Modifier = Modifier,
    style: ChipStyle = ChipStyle.Inline,
    elevated: Boolean = false,
) {
    val bench = KnackTheme.bench
    val border = markColor(mark, bench.ink)
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    val shape = MaterialTheme.shapes.small
    // A lifted piece casts a bigger, offset shadow; never a blur.
    val lift = if (elevated) 8.dp else 2.dp
    Row(
        modifier
            .graphicsLayer { translationX = shakeX.value }
            .semantics { contentDescription = piece.label }
            .markBadge(mark)
            .drawBehind {
                val offset = lift.toPx()
                translate(offset, offset) {
                    drawOutline(shape.createOutline(size, layoutDirection, this), bench.ink.copy(alpha = SHADOW_ALPHA))
                }
            }.background(bench.paper, shape)
            .border(if (mark == Mark.None) InkWidth else MarkWidth, border, shape)
            .heightIn(min = 44.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        piece.swatch?.let { SwatchChip(it) }
        if (style != ChipStyle.Compact || piece.swatch == null) {
            Text(
                piece.label,
                style = KnackTheme.type.captionBold,
                color = bench.onPaper,
                maxLines = if (style == ChipStyle.Wrapped) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val SHADOW_ALPHA = 0.4f
