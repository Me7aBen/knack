package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.isMistake
import kotlin.math.PI
import kotlin.math.atan2
import io.github.me7aben.knack.ui.kit.BreadboardGeometry as B

// Every size below is in design units of the 390 × 600 breadboard drawing.
private const val INK = 3.5f
private const val THIN_INK = 2.5f
private const val BOARD_CORNER = 18f
private const val HOLE = 11f
private const val HOLE_CORNER = 2f
private const val RAIL_LINE = 4f
private const val RAIL_LINE_INSET = 12f
private const val RAIL_LINE_LEFT = 46f
private const val RAIL_LINE_RIGHT = 362f
private const val CHANNEL_WIDTH = 14f
private const val LABEL_TEXT = 11f
private const val LETTERS_Y = 123f
private const val NUMBERS_X = 34f
private const val SIGN_X = 42f
private const val SIGN_TEXT = 14f
private const val COLUMN_LETTERS = "abcdefghij"

private const val SUPPLY_CORNER = 6f
private const val SUPPLY_TEXT = 11f
private val SupplyLabel = Offset(30f, 13f)
private const val SWITCH_RING = 3f
private const val LEAD = 6f
private const val LEAD_OUTLINE = 9f
private val RedLeadStart = Offset(100f, 38f)
private val BlackLeadStart = Offset(44f, 38f)
private const val PLUS_LEAD_COLUMN = 2
private const val MINUS_LEAD_COLUMN = 0
private const val LEAD_PIN = 5f

private const val JUMPER = 6f
private const val JUMPER_OUTLINE = 10f
private const val JUMPER_ARC = 18f
private const val PIN = 4f
private const val RESISTOR_LENGTH = 40f
private const val RESISTOR_WIDTH = 14f
private const val RESISTOR_CORNER = 7f
private const val LEG = 2.5f
private const val BAND_WIDTH = 4f
private val BandOffsets = listOf(-12f, -5f, 2f, 12f)
private const val LED_DOME = 13f
private const val LED_RIM = 3f
private const val LED_GLOW = 92f
private const val GLOW_MID_ALPHA = 0.35f
private const val RAYS = 8
private const val FULL_TURN = 360f
private const val RAY_START = 22f
private const val RAY_END = 34f
private const val RAY_WIDTH = 3f
private const val LED_GLOW_ALPHA = 0.85f
private const val LED_SHINE = 4f
private val LedShineOffset = Offset(-4f, -5f)
private const val QUARTER_TURN = 90f
private const val HALF_TURN = 180f

private const val TRAY_PART_SCALE = 1.2f
private const val LIFT_SCALE = 1.25f
private val LiftShadow = Offset(6f, 8f)

private const val MARK_RING = 4f
private const val MARK_RADIUS = 22f
private const val HALO_ALPHA = 0.35f

private val BoardFill = Color(0xFFF7F4EC)
private val HoleInk = Color(0xFF2B3035)
private val RailRed = Color(0xFFD9534F)
private val RailBlue = Color(0xFF3B6FD9)
private val ChannelShade = Color(0xFFE6E1D6)
private val Supply = Color(0xFF2B3035)
private val SupplyText = Color(0xFFF0B03C)
private val SwitchOff = Color(0xFF8C969A)
private val SwitchOn = Color(0xFF4CC27E)
private val JumperRed = Color(0xFFD32F2F)
private val JumperBlack = Color(0xFF263238)
private val ResistorBody = Color(0xFFE8D3A6)
private val Leg = Color(0xFF9AA4A8)
private val LedRed = Color(0xFFD7262E)
private val LedLit = Color(0xFFFF5A4F)
private val GlowCore = Color(0xFFFFC2B8)

/** The 330 Ω bands: orange, orange, brown, then gold for the tolerance. */
private val ResistorBands = listOf(Color(0xFFE8711A), Color(0xFFE8711A), Color(0xFF7A4A21), Color(0xFFC9A227))

/** The supply module at the top left, its switch (green when on) and its leads into the top + and − rails. */
internal fun DrawScope.drawSupply(
    on: Boolean,
    text: TextMeasurer?,
) {
    val plus = B.position(Hole.Rail(PLUS_LEAD_COLUMN, SupplyRail.TopPlus))
    val minus = B.position(Hole.Rail(MINUS_LEAD_COLUMN, SupplyRail.TopMinus))
    supplyLead(RedLeadStart, plus, JumperRed)
    supplyLead(BlackLeadStart, minus, JumperBlack)
    val box = B.Supply
    drawRoundRect(Supply, box.topLeft, box.size, CornerRadius(SUPPLY_CORNER))
    drawRoundRect(SceneInk.Ink, box.topLeft, box.size, CornerRadius(SUPPLY_CORNER), style = Stroke(THIN_INK))
    text?.let {
        val label = it.measure("5 V DC", designText(SUPPLY_TEXT, FontWeight.Bold))
        drawText(label, SupplyText, box.topLeft + SupplyLabel - Offset(0f, label.size.height / 2f))
    }
    drawCircle(if (on) SwitchOn else SwitchOff, B.SWITCH_RADIUS, B.Switch)
    drawCircle(SceneInk.Ink, B.SWITCH_RADIUS, B.Switch, style = Stroke(SWITCH_RING))
}

/** A supply lead from the module down into a rail hole, ending in a visible pin. */
private fun DrawScope.supplyLead(
    start: Offset,
    end: Offset,
    color: Color,
) {
    val path =
        Path().apply {
            moveTo(start.x, start.y)
            quadraticTo(start.x, end.y, end.x, end.y)
        }
    drawPath(path, SceneInk.Ink, style = Stroke(LEAD_OUTLINE, cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(LEAD, cap = StrokeCap.Round))
    drawCircle(Leg, LEAD_PIN, end)
    drawCircle(SceneInk.Ink, LEAD_PIN, end, style = Stroke(THIN_INK))
}

/** The board: body, the four rails with their colored lines, the center channel and every hole. */
internal fun DrawScope.drawBoard(text: TextMeasurer?) {
    val hole: (Offset) -> Unit = { center ->
        drawRoundRect(HoleInk, center - Offset(HOLE / 2, HOLE / 2), Size(HOLE, HOLE), CornerRadius(HOLE_CORNER))
    }
    val board = B.Board
    drawRoundRect(BoardFill, board.topLeft, board.size, CornerRadius(BOARD_CORNER))
    drawRoundRect(SceneInk.Ink, board.topLeft, board.size, CornerRadius(BOARD_CORNER), style = Stroke(INK))
    val channelTop = B.rowY(B.FIRST_ROW) - RAIL_LINE_INSET
    val channelBottom = B.rowY(B.LAST_ROW) + RAIL_LINE_INSET
    drawRect(
        ChannelShade,
        Offset(B.channelX - CHANNEL_WIDTH / 2, channelTop),
        Size(
            CHANNEL_WIDTH,
            channelBottom - channelTop,
        ),
    )
    for (rail in SupplyRail.entries) {
        val y = B.railY(rail)
        val plus = rail == SupplyRail.TopPlus || rail == SupplyRail.BottomPlus
        val lineY = if (plus) y + RAIL_LINE_INSET else y - RAIL_LINE_INSET
        drawLine(
            if (plus) RailRed else RailBlue,
            Offset(RAIL_LINE_LEFT, lineY),
            Offset(RAIL_LINE_RIGHT, lineY),
            RAIL_LINE,
            StrokeCap.Round,
        )
        for (c in 0..<B.COLUMNS) hole(Offset(B.columnX(c), y))
        text?.let {
            drawCentered(
                it,
                if (plus) "+" else "−",
                if (plus) RailRed else RailBlue,
                SIGN_TEXT,
                Offset(SIGN_X, y),
            )
        }
    }
    for (row in B.FIRST_ROW..B.LAST_ROW) {
        for (c in 0..<B.COLUMNS) hole(Offset(B.columnX(c), B.rowY(row)))
        text?.let { drawCentered(it, "$row", SceneInk.EmptySlot, LABEL_TEXT, Offset(NUMBERS_X, B.rowY(row))) }
    }
    text?.let { t ->
        for ((c, letter) in COLUMN_LETTERS.withIndex()) {
            drawCentered(t, "$letter", SceneInk.EmptySlot, LABEL_TEXT, Offset(B.columnX(c), LETTERS_Y))
        }
    }
}

/** [label] centered on [center], in [color] at [size] design units. */
private fun DrawScope.drawCentered(
    text: TextMeasurer,
    label: String,
    color: Color,
    size: Float,
    center: Offset,
) {
    val measured = text.measure(label, designText(size, FontWeight.ExtraBold))
    drawText(measured, color, center - Offset(measured.size.width / 2f, measured.size.height / 2f))
}

/** How a part is drawn on the board. */
internal class PartLook(
    val mark: Mark = Mark.None,
    val lit: Boolean = false,
    val highlighted: Boolean = false,
)

/** A part with its legs in the two holes of [span]. */
internal fun DrawScope.drawPart(
    id: String,
    span: Span,
    look: PartLook = PartLook(),
) {
    val from = B.position(span.from)
    val to = B.position(span.to)
    if (look.highlighted) drawCircle(SceneInk.Brass.copy(alpha = HALO_ALPHA), MARK_RADIUS, B.middle(span))
    when (PartKind.of(id)) {
        PartKind.Jumper -> jumper(from, to, if (id.contains("black")) JumperBlack else JumperRed)
        PartKind.Resistor -> legsAndBody(from, to) { resistorBody() }
        PartKind.Led -> legsAndBody(from, to) { ledBody(look.lit) }
    }
    if (look.mark.isMistake) {
        val color = if (look.mark == Mark.Critical) SceneInk.Critical else SceneInk.Mistake
        drawCircle(color, MARK_RADIUS, B.middle(span), style = Stroke(MARK_RING))
    }
}

/** A part away from the board (in the tray or being dragged), centered on [center]. */
internal fun DrawScope.drawLoosePart(
    id: String,
    center: Offset,
    lifted: Boolean,
) {
    val half = Offset(0f, RESISTOR_LENGTH / 2)
    val zoom = if (lifted) LIFT_SCALE else TRAY_PART_SCALE
    if (lifted) translate(LiftShadow.x, LiftShadow.y) { drawCircle(SceneInk.Shadow, MARK_RADIUS, center) }
    scale(zoom, zoom, pivot = center) {
        when (PartKind.of(id)) {
            PartKind.Jumper ->
                jumper(
                    center - half,
                    center + half,
                    if (id.contains("black")) JumperBlack else JumperRed,
                )
            PartKind.Resistor -> legsAndBody(center - half, center + half) { resistorBody() }
            PartKind.Led -> legsAndBody(center - half / 2f, center + half / 2f) { ledBody(lit = false) }
        }
    }
}

private fun DrawScope.jumper(
    from: Offset,
    to: Offset,
    color: Color,
) {
    val bend = Offset(JUMPER_ARC, 0f)
    val path =
        Path().apply {
            moveTo(from.x, from.y)
            cubicTo(from.x + bend.x, from.y, to.x + bend.x, to.y, to.x, to.y)
        }
    drawPath(path, SceneInk.Ink, style = Stroke(JUMPER_OUTLINE, cap = StrokeCap.Round))
    drawPath(path, color, style = Stroke(JUMPER, cap = StrokeCap.Round))
    drawCircle(Leg, PIN, from)
    drawCircle(Leg, PIN, to)
}

/** Two legs from the holes to the middle, and the body drawn there along the legs' direction. */
private fun DrawScope.legsAndBody(
    from: Offset,
    to: Offset,
    body: DrawScope.() -> Unit,
) {
    drawLine(Leg, from, to, LEG, StrokeCap.Round)
    val middle = (from + to) / 2f
    val angle = atan2(to.y - from.y, to.x - from.x) * HALF_TURN / PI.toFloat() - QUARTER_TURN
    translate(middle.x, middle.y) { rotate(angle, Offset.Zero) { body() } }
}

private fun DrawScope.resistorBody() {
    val size = Size(RESISTOR_WIDTH, RESISTOR_LENGTH)
    val topLeft = Offset(-RESISTOR_WIDTH / 2, -RESISTOR_LENGTH / 2)
    drawRoundRect(ResistorBody, topLeft, size, CornerRadius(RESISTOR_CORNER))
    ResistorBands.zip(BandOffsets).forEach { (color, y) ->
        drawRect(color, Offset(-RESISTOR_WIDTH / 2, y), Size(RESISTOR_WIDTH, BAND_WIDTH))
    }
    drawRoundRect(SceneInk.Ink, topLeft, size, CornerRadius(RESISTOR_CORNER), style = Stroke(THIN_INK))
}

/** The LED seen from above: a red dome with its rim; lit, it glows. */
private fun DrawScope.ledBody(lit: Boolean) {
    if (lit) {
        val glow = listOf(GlowCore.copy(alpha = LED_GLOW_ALPHA), LedLit.copy(alpha = GLOW_MID_ALPHA), Color.Transparent)
        drawCircle(Brush.radialGradient(glow, Offset.Zero, LED_GLOW), LED_GLOW, Offset.Zero)
        repeat(RAYS) { i ->
            rotate(i * FULL_TURN / RAYS, Offset.Zero) {
                drawLine(GlowCore, Offset(0f, -RAY_START), Offset(0f, -RAY_END), RAY_WIDTH, StrokeCap.Round)
            }
        }
    }
    drawCircle(if (lit) LedLit else LedRed, LED_DOME, Offset.Zero)
    drawCircle(SceneInk.Ink, LED_DOME, Offset.Zero, style = Stroke(LED_RIM))
    drawCircle(SceneInk.White.copy(alpha = if (lit) 1f else HALO_ALPHA), LED_SHINE, LedShineOffset)
}

/** A circuit on the board: the supply (on when [lit]), the board and each part where [placement] puts it. */
internal fun DrawScope.drawBuiltCircuit(
    placement: Map<String, String>,
    lit: Boolean,
    text: TextMeasurer?,
    marks: Map<String, Mark> = emptyMap(),
) {
    drawBoard(text)
    drawSupply(on = lit, text = text)
    for ((piece, target) in placement) {
        B.Spans[target]?.let { drawPart(piece, it, PartLook(mark = marks[piece] ?: Mark.None, lit = lit)) }
    }
}

/** The correct build of the breadboard kit, shared by the painter and the power scene. */
internal val BuiltPlacement =
    mapOf("jumper-red" to "plus-9", "resistor" to "9-12", "led" to "12-13", "jumper-black" to "13-minus")

/** The finished breadboard as a picture, for steps that tap on it without a scene. */
class BreadboardPainter : Painter() {
    override val intrinsicSize: Size = B.DesignSize

    override fun DrawScope.onDraw() {
        scale(size.width / B.DesignSize.width, size.height / B.DesignSize.height, pivot = Offset.Zero) {
            drawBuiltCircuit(BuiltPlacement, lit = false, text = null)
        }
    }
}
