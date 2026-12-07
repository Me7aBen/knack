package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B

// Sizes in design units of the 390 × 600 breadboard drawing.
private const val GHOST_ALPHA = 0.5f
private const val GHOST_RING = 14f
private const val GHOST_RING_WIDTH = 2.5f
private val GhostDash = floatArrayOf(5f, 4f)
private const val VALID_HOLE = 13f
private const val VALID_ALPHA = 0.45f
private const val PULSE_RADIUS = 18f
private const val PULSE_RING = 3f
private const val CHIP_TEXT = 11f
private const val CHIP_PAD_X = 7f
private const val CHIP_PAD_Y = 3f
private const val CHIP_CORNER = 6f
private const val CHIP_GAP = 26f
private const val LEADER_WIDTH = 2f
private val LeaderDash = floatArrayOf(4f, 4f)
private const val TOUCH_DOT = 6f
private const val TRAY_CORNER = 16f
private const val TRAY_SLOT = 34f
private const val TRAY_RING = 4f
private const val THIN_INK = 2.5f
private val LayerBounds = Rect(-1000f, -1000f, 2000f, 2000f)

private val TrayFill = Color(0xFF2E373B)
private val TraySlot = Color(0xFF3A4448)
private val ChipFill = Color(0xFF263238)

/** Runs [block] on a layer drawn at [alpha], so overlapping strokes fade together. */
internal fun DrawScope.translucent(
    alpha: Float,
    block: DrawScope.() -> Unit,
) {
    drawIntoCanvas { canvas ->
        canvas.saveLayer(LayerBounds, Paint().apply { this.alpha = alpha })
        block()
        canvas.restore()
    }
}

/** Where a dragged or tapped part would land: the part itself, faded, with rings on its two holes. */
internal fun DrawScope.drawGhost(
    piece: String,
    span: Span,
) {
    translucent(GHOST_ALPHA) { drawPart(piece, span) }
    val ring = Stroke(GHOST_RING_WIDTH, pathEffect = PathEffect.dashPathEffect(GhostDash))
    for (hole in listOf(span.from, span.to)) drawCircle(SceneInk.Brass, GHOST_RING, B.position(hole), style = ring)
}

/** A soft glow on every hole a picked-up part can reach; it never says which one is right. */
internal fun DrawScope.drawValidHoles(holes: Set<Hole>) {
    for (hole in holes) drawCircle(SceneInk.Brass.copy(alpha = VALID_ALPHA), VALID_HOLE, B.position(hole))
}

/**
 * The correct target of a span, pulsing (practice mode, after a mistake or a hint): rings on its
 * two holes and its [label] (for example "Row 12 to row 13") next to them. [phase] goes 0..1.
 */
internal fun DrawScope.drawPulse(
    span: Span,
    label: String,
    phase: Float,
    text: TextMeasurer,
) {
    val color = SceneInk.BrassButton.copy(alpha = phase)
    for (hole in listOf(span.from, span.to)) {
        drawCircle(color.copy(alpha = phase * VALID_ALPHA), PULSE_RADIUS, B.position(hole))
        drawCircle(color, PULSE_RADIUS, B.position(hole), style = Stroke(PULSE_RING))
    }
    val chip = text.measure(label, designText(CHIP_TEXT, FontWeight.Bold))
    val size = Size(chip.size.width + 2 * CHIP_PAD_X, chip.size.height + 2 * CHIP_PAD_Y)
    val anchor = B.middle(span) + Offset(CHIP_GAP, -size.height / 2)
    val topLeft = Offset(anchor.x.coerceAtMost(B.Board.right - size.width), anchor.y)
    drawRoundRect(ChipFill, topLeft, size, CornerRadius(CHIP_CORNER))
    drawRoundRect(SceneInk.BrassButton, topLeft, size, CornerRadius(CHIP_CORNER), style = Stroke(THIN_INK))
    drawText(chip, SceneInk.White, topLeft + Offset(CHIP_PAD_X, CHIP_PAD_Y))
}

/** A dragged part, drawn above the finger with a thin leader line down to the touch point. */
internal fun DrawScope.drawLifted(
    piece: String,
    touch: Offset,
    lifted: Offset,
) {
    drawLeader(touch, lifted)
    drawLoosePart(piece, lifted, lifted = true)
}

/** The thin dashed line from the finger up to the object it carries, and a dot under the finger. */
internal fun DrawScope.drawLeader(
    touch: Offset,
    lifted: Offset,
) {
    drawLine(SceneInk.White, touch, lifted, LEADER_WIDTH, StrokeCap.Round, PathEffect.dashPathEffect(LeaderDash))
    drawCircle(SceneInk.White, TOUCH_DOT, touch)
}

/**
 * The tray under the board with a slot per part. The [selected] slot (tap-to-place) gets a solid
 * brass ring, and the [next] one in the guided order a dashed ring.
 */
internal fun DrawScope.drawTray(
    slots: Int,
    selected: Int?,
    next: Int?,
) {
    val tray = B.Tray
    drawRoundRect(TrayFill, tray.topLeft, tray.size, CornerRadius(TRAY_CORNER))
    drawRoundRect(SceneInk.Ink, tray.topLeft, tray.size, CornerRadius(TRAY_CORNER), style = Stroke(THIN_INK))
    for (i in 0..<slots) {
        val center = B.traySlot(i)
        drawCircle(TraySlot, TRAY_SLOT, center)
        when (i) {
            selected -> drawCircle(SceneInk.BrassButton, TRAY_SLOT, center, style = Stroke(TRAY_RING))
            next ->
                drawCircle(
                    SceneInk.Brass,
                    TRAY_SLOT,
                    center,
                    style = Stroke(TRAY_RING, pathEffect = PathEffect.dashPathEffect(GhostDash)),
                )
        }
    }
}
