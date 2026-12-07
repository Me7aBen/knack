package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderItem
import io.github.me7aben.knack.ui.interaction.isMistake
import io.github.me7aben.knack.ui.kit.PlugGeometry as G

// Every size below is in design units of the 390 × 600 plug drawing.
private const val INK = 3.5f
private const val THIN_INK = 2.5f

private const val WIRE = 10f
private const val WIRE_LIFTED = 12f
private const val WIRE_OUTLINE = 5f
private const val SHADOW_EXTRA = 2f
private const val SEATED_RISE = 120f
private const val SEATED_DROP = 150f
private const val LOOSE_RISE = 90f
private const val LOOSE_DROP = 120f
private const val TIP = 10f
private const val TIP_LIFTED = 13f
private const val SELECTED_GAP = 5f
private const val GHOST_ALPHA = 0.5f
private val LiftShadow = Offset(8f, 10f)
private const val STRIPE = 9f
private const val STRIPE_ANGLE = 40f

private val Latch = Rect(150f, 6f, 240f, 24f)
private const val LATCH_CORNER = 8f
private const val LATCH_STROKE = 3f
private const val BODY_CORNER = 18f
private const val SHINE_INSET = 10f
private const val SHINE_WIDTH = 8f
private const val SHINE_CORNER = 4f

private const val CONTACT_HALF = 14f
private const val CONTACT_ABOVE = 14f
private const val CONTACT_BELOW = 4f
private const val CONTACT_CORNER = 4f
private const val CHANNEL_GAP = 8f
private const val CHANNEL_CORNER = 6f
private const val MARK_STROKE = 4f
private const val HALO = 6f
private const val HALO_ALPHA = 0.35f
private val EmptyDash = floatArrayOf(5f, 4f)

private const val NUMBER_BELOW = 18f
private const val NUMBER_RADIUS = 12f
private const val NUMBER_TEXT = 14f

private const val WARNING_ABOVE = 41f
private const val WARNING_HALF = 10f
private const val WARNING_HEIGHT = 16f
private const val WARNING_BAR_TOP = 5f
private const val WARNING_BAR_BOTTOM = 10f
private const val WARNING_DOT_Y = 13f
private const val WARNING_DOT = 1.4f

private val TickOffset = Offset(11f, 26f)
private const val TICK_RADIUS = 7f
private const val TICK_RING = 1.5f
private const val TICK_LINE = 1.8f
private val TickPoints = listOf(Offset(-3.5f, 0f), Offset(-1f, 2.5f), Offset(3.5f, -2.5f))

private const val JACKET_HALF = 42f
private const val JACKET_ABOVE = 8f
private const val JACKET_BELOW = 60f
private const val JACKET_CORNER = 10f
private const val RIM_HEIGHT = 14f
private const val RIM_RAISE = 6f
private const val PRINT_TEXT = 9f
private const val PRINT_BELOW = 22f
private const val SHADE_SHIFT = 0.28f
private const val GOLD_LIGHT_STOP = 0.45f
private const val CONTACT_TEETH = 3
private const val SHADE_WIDTH = 0.3f
private const val SHADE_ALPHA = 0.28f
private const val SHINE_SHIFT = 0.22f
private const val WIRE_SHINE_WIDTH = 0.18f
private const val SHINE_ALPHA = 0.45f

/** A wire from the jacket to [tip]: ink outline, its color (striped wires get dashes) and, loose, its copper tip. */
internal fun DrawScope.drawWire(
    tip: Offset,
    wire: OrderItem,
    lifted: Boolean,
    seated: Boolean,
    selected: Boolean = false,
) {
    val jacket = G.Jacket
    val rise = if (seated) SEATED_RISE else LOOSE_RISE
    val drop = if (seated) SEATED_DROP else LOOSE_DROP
    val path =
        Path().apply {
            moveTo(jacket.x, jacket.y)
            cubicTo(jacket.x, jacket.y - rise, tip.x, tip.y + drop, tip.x, tip.y)
        }
    val width = if (lifted) WIRE_LIFTED else WIRE
    if (lifted) {
        translate(LiftShadow.x, LiftShadow.y) {
            drawPath(
                path,
                SceneInk.Shadow,
                style =
                    round(
                        width + SHADOW_EXTRA,
                    ),
            )
        }
    }
    drawPath(path, SceneInk.Ink, style = round(width + WIRE_OUTLINE))
    val swatch = wire.swatch
    drawPath(path, swatch?.color ?: SceneInk.White, style = round(width))
    swatch?.stripe?.let {
        val dashes = PathEffect.dashPathEffect(floatArrayOf(STRIPE, STRIPE))
        drawPath(path, it, style = Stroke(width, cap = StrokeCap.Butt, pathEffect = dashes))
    }
    // Round insulation: a shade along one side and a highlight along the other.
    translate(width * SHADE_SHIFT, 0f) {
        drawPath(
            path,
            SceneInk.Ink.copy(alpha = SHADE_ALPHA),
            style = Stroke(width * SHADE_WIDTH, cap = StrokeCap.Butt),
        )
    }
    translate(-width * SHINE_SHIFT, 0f) {
        drawPath(
            path,
            Color.White.copy(alpha = SHINE_ALPHA),
            style = Stroke(width * WIRE_SHINE_WIDTH, cap = StrokeCap.Butt),
        )
    }
    if (!seated) {
        val r = if (lifted) TIP_LIFTED else TIP
        drawCircle(SceneInk.Copper, r, tip)
        drawCircle(SceneInk.Ink, r, tip, style = Stroke(THIN_INK))
        if (selected) drawCircle(SceneInk.BrassButton, r + SELECTED_GAP, tip, style = Stroke(MARK_STROKE))
    }
}

private fun round(width: Float) = Stroke(width, cap = StrokeCap.Round)

/** How the plug is drawn this frame. */
internal class PlugLook(
    val slots: List<String?>,
    val byId: Map<String, OrderItem>,
    val dragged: String?,
    val marks: Map<Int, Mark>,
    val checked: Boolean,
    val highlight: Int?,
    val shake: Float,
    val correct: Color,
)

/**
 * The plug body, its eight contacts and channels, the pin numbers and the marks. With [glowEmpty]
 * (a wire is picked up or selected) every empty slot glows; [selectedWire]'s slot glows too.
 */
internal fun DrawScope.drawPlug(
    look: PlugLook,
    text: TextMeasurer,
    glowEmpty: Boolean = false,
    selectedWire: String? = null,
) {
    val body = G.Body
    drawRoundRect(SceneInk.PlugLatch, Latch.topLeft, Latch.size, CornerRadius(LATCH_CORNER))
    drawRoundRect(SceneInk.Ink, Latch.topLeft, Latch.size, CornerRadius(LATCH_CORNER), style = Stroke(LATCH_STROKE))
    drawRoundRect(SceneInk.PlugBody, body.topLeft, body.size, CornerRadius(BODY_CORNER))
    val shine = Size(SHINE_WIDTH, body.height - 2 * SHINE_INSET)
    drawRoundRect(
        SceneInk.PlugShine,
        body.topLeft + Offset(SHINE_INSET, SHINE_INSET),
        shine,
        CornerRadius(SHINE_CORNER),
    )
    drawRoundRect(SceneInk.Ink, body.topLeft, body.size, CornerRadius(BODY_CORNER), style = Stroke(INK))
    for (i in 0..<G.SLOTS) {
        val mark = look.marks[i] ?: Mark.None
        translate(if (mark.isMistake) look.shake else 0f, 0f) {
            val wire = look.slots[i]?.takeIf { it != look.dragged }?.let(look.byId::get)
            drawSlot(
                i,
                wire,
                mark,
                look.highlight == i || (glowEmpty && wire == null) || (wire != null && wire.id == selectedWire),
            )
            drawPinNumber(i, mark, text)
            when {
                mark.isMistake -> drawWarning(i, mark)
                look.checked && wire != null -> drawTick(i, look.correct)
            }
        }
    }
}

private fun DrawScope.drawSlot(
    index: Int,
    wire: OrderItem?,
    mark: Mark,
    highlighted: Boolean,
) {
    val x = G.slotX(index)
    val contact = Rect(x - CONTACT_HALF, G.SLOT_TOP - CONTACT_ABOVE, x + CONTACT_HALF, G.SLOT_TOP + CONTACT_BELOW)
    // A gold blade: metal shading across it and the teeth that will bite into the wire.
    val gold =
        Brush.horizontalGradient(
            0f to SceneInk.BrassDeep,
            GOLD_LIGHT_STOP to SceneInk.Contact,
            1f to SceneInk.BrassDeep,
            startX = contact.left,
            endX = contact.right,
        )
    drawRoundRect(gold, contact.topLeft, contact.size, CornerRadius(CONTACT_CORNER))
    for (t in 1..CONTACT_TEETH) {
        val toothX = contact.left + contact.width * t / (CONTACT_TEETH + 1)
        drawLine(SceneInk.BrassDeep, Offset(toothX, contact.top), Offset(toothX, contact.bottom), THIN_INK)
    }
    drawRoundRect(SceneInk.Ink, contact.topLeft, contact.size, CornerRadius(CONTACT_CORNER), style = Stroke(THIN_INK))
    val channel = Rect(x - G.SLOT_HALF_WIDTH, G.SLOT_TOP + CHANNEL_GAP, x + G.SLOT_HALF_WIDTH, G.SLOT_BOTTOM)
    val corner = CornerRadius(CHANNEL_CORNER)
    if (wire !=
        null
    ) {
        drawStriped(channel, wire)
    } else {
        drawRoundRect(SceneInk.White, channel.topLeft, channel.size, corner)
    }
    if (highlighted) {
        val halo = Size(channel.width + 2 * HALO, channel.height + 2 * HALO)
        drawRoundRect(SceneInk.Brass.copy(alpha = HALO_ALPHA), channel.topLeft - Offset(HALO, HALO), halo, corner)
    }
    val (color, width) =
        when {
            mark == Mark.Critical -> SceneInk.Critical to MARK_STROKE
            mark == Mark.Wrong -> SceneInk.Mistake to MARK_STROKE
            highlighted -> SceneInk.Brass to MARK_STROKE
            wire != null -> SceneInk.Ink to THIN_INK
            else -> SceneInk.EmptySlot to THIN_INK
        }
    val dashed = wire == null && mark == Mark.None
    val effect = if (dashed) PathEffect.dashPathEffect(EmptyDash) else null
    drawRoundRect(color, channel.topLeft, channel.size, corner, style = Stroke(width, pathEffect = effect))
}

/** Where a carried or tapped wire would land: the wire, faded, in slot [index], with a dashed brass outline. */
internal fun DrawScope.drawSlotGhost(
    index: Int,
    wire: OrderItem,
) {
    val x = G.slotX(index)
    val channel = Rect(x - G.SLOT_HALF_WIDTH, G.SLOT_TOP + CHANNEL_GAP, x + G.SLOT_HALF_WIDTH, G.SLOT_BOTTOM)
    translucent(GHOST_ALPHA) { drawStriped(channel, wire) }
    val outline = Stroke(MARK_STROKE, pathEffect = PathEffect.dashPathEffect(EmptyDash))
    drawRoundRect(SceneInk.BrassButton, channel.topLeft, channel.size, CornerRadius(CHANNEL_CORNER), style = outline)
}

/** A channel filled with the wire's color, with diagonal stripes for the striped wires. */
private fun DrawScope.drawStriped(
    rect: Rect,
    wire: OrderItem,
) {
    val swatch = wire.swatch
    drawRoundRect(swatch?.color ?: SceneInk.White, rect.topLeft, rect.size, CornerRadius(CHANNEL_CORNER))
    val stripe = swatch?.stripe ?: return
    clipRect(rect.left, rect.top, rect.right, rect.bottom) {
        rotate(STRIPE_ANGLE, rect.center) {
            var y = rect.center.y - rect.height
            while (y < rect.center.y + rect.height) {
                drawRect(stripe, Offset(rect.center.x - rect.height, y), Size(rect.height * 2, STRIPE / 2))
                y += STRIPE
            }
        }
    }
}

private fun DrawScope.drawPinNumber(
    index: Int,
    mark: Mark,
    text: TextMeasurer,
) {
    val center = Offset(G.slotX(index), G.SLOT_BOTTOM + NUMBER_BELOW)
    drawCircle(if (mark.isMistake) SceneInk.MistakeNumber else SceneInk.White, NUMBER_RADIUS, center)
    drawCircle(SceneInk.Ink, NUMBER_RADIUS, center, style = Stroke(2f))
    val label = text.measure("${index + 1}", designText(NUMBER_TEXT, FontWeight.ExtraBold))
    drawText(label, SceneInk.Ink, center - Offset(label.size.width / 2f, label.size.height / 2f))
}

/** The "!" triangle above a slot with a mistake. */
private fun DrawScope.drawWarning(
    index: Int,
    mark: Mark,
) {
    val x = G.slotX(index)
    val top = G.SLOT_TOP - WARNING_ABOVE
    val triangle =
        Path().apply {
            moveTo(x, top)
            lineTo(x + WARNING_HALF, top + WARNING_HEIGHT)
            lineTo(x - WARNING_HALF, top + WARNING_HEIGHT)
            close()
        }
    drawPath(triangle, SceneInk.MistakeFill)
    drawPath(triangle, if (mark == Mark.Critical) SceneInk.Critical else SceneInk.Mistake, style = Stroke(THIN_INK))
    drawLine(
        SceneInk.MistakeMark,
        Offset(x, top + WARNING_BAR_TOP),
        Offset(x, top + WARNING_BAR_BOTTOM),
        THIN_INK,
        StrokeCap.Round,
    )
    drawCircle(SceneInk.MistakeMark, WARNING_DOT, Offset(x, top + WARNING_DOT_Y))
}

/** A small tick next to the pin number of a slot that was right. */
private fun DrawScope.drawTick(
    index: Int,
    color: Color,
) {
    val center = Offset(G.slotX(index), G.SLOT_BOTTOM) + TickOffset
    drawCircle(color, TICK_RADIUS, center)
    drawCircle(SceneInk.Ink, TICK_RADIUS, center, style = Stroke(TICK_RING))
    val tick =
        Path().apply {
            val (first, second, third) = TickPoints.map { center + it }
            moveTo(first.x, first.y)
            lineTo(second.x, second.y)
            lineTo(third.x, third.y)
        }
    drawPath(tick, SceneInk.White, style = Stroke(TICK_LINE, cap = StrokeCap.Round))
}

/** The cable jacket the wires come out of, with its print. */
internal fun DrawScope.drawJacket(
    text: TextMeasurer,
    print: String,
) {
    val c = G.Jacket
    val jacket = Rect(c.x - JACKET_HALF, c.y - JACKET_ABOVE, c.x + JACKET_HALF, c.y + JACKET_BELOW)
    drawRoundRect(SceneInk.Jacket, jacket.topLeft, jacket.size, CornerRadius(JACKET_CORNER))
    drawRoundRect(SceneInk.Ink, jacket.topLeft, jacket.size, CornerRadius(JACKET_CORNER), style = Stroke(INK))
    val rimTopLeft = jacket.topLeft - Offset(0f, RIM_RAISE)
    drawOval(SceneInk.JacketRim, rimTopLeft, Size(jacket.width, RIM_HEIGHT))
    drawOval(SceneInk.Ink, rimTopLeft, Size(jacket.width, RIM_HEIGHT), style = Stroke(THIN_INK))
    val label = text.measure(print, designText(PRINT_TEXT, FontWeight.Bold))
    drawText(label, SceneInk.JacketPrint, Offset(c.x - label.size.width / 2f, c.y + PRINT_BELOW))
}

/** Text sized in design units: the canvas is scaled, so the size is given in pixels before scaling. */
internal fun DrawScope.designText(
    size: Float,
    weight: FontWeight,
) = TextStyle(fontSize = size.toSp(), fontWeight = weight)
