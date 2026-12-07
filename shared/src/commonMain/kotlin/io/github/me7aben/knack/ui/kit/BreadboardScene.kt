package io.github.me7aben.knack.ui.kit

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.breadboard_in_tray
import io.github.me7aben.knack.resources.breadboard_move
import io.github.me7aben.knack.resources.breadboard_place
import io.github.me7aben.knack.resources.breadboard_return
import io.github.me7aben.knack.resources.breadboard_state
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.interaction.DragPiece
import io.github.me7aben.knack.ui.interaction.DropTarget
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.VerdictFeedback
import org.jetbrains.compose.resources.stringResource
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B
import io.github.me7aben.knack.ui.kit.BreadboardMoves as M

private const val PULSE_MILLIS = 700
private const val PULSE_LOW = 0.3f

/**
 * A breadboard seen from above, with the parts still to place in a tray under it. Two ways to
 * place a part, both landing on a span of holes the part's legs reach:
 * - drag it: the part rides above the finger, and a ghost shows the span it will land on;
 * - tap it in the tray, then tap a hole: the ghost shows while the finger is down, and the part
 *   lands there on release.
 * Tapping a placed part moves it to its next valid span; a long press puts it back in the tray.
 * While a part is picked up or selected, every hole it can reach glows, never just the right one.
 *
 * [placement] maps piece ids to span ids (see [BreadboardGeometry.Spans]) and every change goes
 * to [onPlacementChange]; the caller decides when the build is checked. [targets] are the spans
 * this step offers, with their labels; [marks] rings misplaced parts; [pulse] makes the given
 * spans pulse with their label (the caller shows the right targets there, in practice mode only);
 * [next] outlines the next part of the guided order in the tray.
 */
@Composable
fun BreadboardScene(
    pieces: List<DragPiece>,
    targets: List<DropTarget>,
    placement: Map<String, String>,
    onPlacementChange: (Map<String, String>) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    pulse: List<String> = emptyList(),
    next: String? = null,
    enabled: Boolean = true,
) {
    val board = remember { BoardTouch() }
    var selected by remember { mutableStateOf<String?>(null) }
    val feedback = rememberFeedback()
    VerdictFeedback(marks)
    val spans = targets.mapNotNull { B.Spans[it.id] }
    val labels = targets.associate { it.id to it.label }
    val waiting =
        pieces
            .mapIndexed { i, piece -> piece.id to i }
            .filter { (id, _) -> id !in placement && id != board.drag?.piece }
            .toMap()
    val place: (Map<String, String>) -> Unit = {
        onPlacementChange(it)
        feedback.play(FeedbackEvent.Tick)
    }
    val text = rememberTextMeasurer(SceneText.CACHE)
    val description = buildDescription(pieces, labels, placement)
    val actions = accessibilityActions(pieces, targets, placement, next, place)
    val phase by rememberPulse(pulse.isNotEmpty())

    Canvas(
        modifier
            // Its own layer: the board redraws while pulsing or dragging without repainting the mat under it.
            .graphicsLayer()
            .semantics {
                contentDescription = description
                customActions = actions
            }.boardInput(
                enabled = enabled,
                board = board,
                state = BoardInputState(placement, waiting, spans, selected),
                onSelect = { selected = it },
                onPlace = {
                    selected = null
                    place(it)
                },
                onTakeOff = onPlacementChange,
            ),
    ) {
        val (scale, offset) = B.fit(size)
        val look =
            BuildLook(
                placement = placement,
                waiting = waiting,
                marks = marks,
                pulse = pulse.mapNotNull { id -> B.Spans[id]?.let { it to (labels[id] ?: id) } },
                phase = phase,
                active = board.drag?.piece ?: board.preview?.first ?: selected,
                ghost = board.ghost(scale, spans),
                drag = board.drag?.let { it to SceneTouch.lifted(it.touch, board.liftPx, scale) },
                trayCount = pieces.size,
                selectedSlot = pieces.indexOfFirst { it.id == selected }.takeIf { it >= 0 },
                nextSlot = pieces.indexOfFirst { it.id == next }.takeIf { it >= 0 },
            )
        withTransform({
            translate(offset.x, offset.y)
            scale(scale, scale, pivot = Offset.Zero)
        }) { drawBuild(look, spans, text) }
    }
}

/**
 * The pulse of the rows to look at, between [PULSE_LOW] and 1. It only runs while [active]: a board
 * with nothing to pulse asks for no frames at all.
 */
@Composable
private fun rememberPulse(active: Boolean): State<Float> =
    if (active) {
        rememberInfiniteTransition()
            .animateFloat(PULSE_LOW, 1f, infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Reverse))
    } else {
        remember { mutableFloatStateOf(1f) }
    }

@Composable
private fun buildDescription(
    pieces: List<DragPiece>,
    labels: Map<String, String>,
    placement: Map<String, String>,
): String {
    val inTray = stringResource(Res.string.breadboard_in_tray)
    return pieces
        .map { piece ->
            stringResource(
                Res.string.breadboard_state,
                piece.label,
                placement[piece.id]?.let(labels::get) ?: inTray,
            )
        }.joinToString(". ")
}

/**
 * Screen-reader actions, the same moves as the gestures: place the next part (the guided one, or
 * the first still in the tray) on any span it fits, move a placed part to its next valid span,
 * and put a placed part back in the tray.
 */
@Composable
private fun accessibilityActions(
    pieces: List<DragPiece>,
    targets: List<DropTarget>,
    placement: Map<String, String>,
    next: String?,
    onChange: (Map<String, String>) -> Unit,
): List<CustomAccessibilityAction> {
    val spans = targets.mapNotNull { B.Spans[it.id] }
    val toPlace =
        pieces.firstOrNull { it.id == next && it.id !in placement } ?: pieces.firstOrNull { it.id !in placement }
    val placeActions =
        toPlace
            ?.let { piece ->
                targets
                    .filter { target -> B.Spans[target.id]?.let { PartKind.of(piece.id).fits(it) } == true }
                    .map { target ->
                        CustomAccessibilityAction(
                            stringResource(Res.string.breadboard_place, piece.label, target.label),
                        ) {
                            onChange(M.place(placement, piece.id, target.id))
                            true
                        }
                    }
            }.orEmpty()
    val placedActions =
        pieces.filter { it.id in placement }.flatMap { piece ->
            val nextSpan = M.nextSpan(piece.id, placement.getValue(piece.id), spans)
            listOfNotNull(
                nextSpan?.let {
                    CustomAccessibilityAction(stringResource(Res.string.breadboard_move, piece.label)) {
                        onChange(M.place(placement, piece.id, it.id))
                        true
                    }
                },
                CustomAccessibilityAction(stringResource(Res.string.breadboard_return, piece.label)) {
                    onChange(placement - piece.id)
                    true
                },
            )
        }
    return placeActions + placedActions
}

/** Everything the build scene draws in one frame. */
private class BuildLook(
    val placement: Map<String, String>,
    val waiting: Map<String, Int>,
    val marks: Map<String, Mark>,
    val pulse: List<Pair<Span, String>>,
    val phase: Float,
    val active: String?,
    val ghost: Pair<String, Span>?,
    val drag: Pair<PartDrag, Offset>?,
    val trayCount: Int,
    val selectedSlot: Int?,
    val nextSlot: Int?,
)

/** The board, the glow of valid holes, the placed parts, the pulse, the ghost, the tray and the carried part. */
private fun DrawScope.drawBuild(
    look: BuildLook,
    spans: List<Span>,
    text: TextMeasurer,
) {
    drawBoard(text)
    drawSupply(on = false, text = text)
    look.active?.let { drawValidHoles(M.validHoles(PartKind.of(it), spans)) }
    val carried = look.drag?.first?.piece
    for ((piece, target) in look.placement) {
        val span = B.Spans[target]
        if (span != null && piece != carried) drawPart(piece, span, PartLook(mark = look.marks[piece] ?: Mark.None))
    }
    for ((span, label) in look.pulse) drawPulse(span, label, look.phase, text)
    look.ghost?.let { (piece, span) -> drawGhost(piece, span) }
    drawTray(look.trayCount, look.selectedSlot, look.nextSlot)
    for ((piece, index) in look.waiting) drawLoosePart(piece, B.traySlot(index), lifted = false)
    look.drag?.let { (d, lifted) -> drawLifted(d.piece, d.touch, lifted) }
}
