package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.isMistake
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import io.github.me7aben.knack.ui.kit.CrimperGeometry as C

// Every coordinate below is in design units of the 390 × 560 crimper drawing.
private const val INK = 3.5f
private const val THIN_INK = 2.5f

private val HeadOutline =
    listOf(
        Offset(118f, 30f),
        Offset(272f, 30f),
        Offset(300f, 140f),
        Offset(262f, 214f),
        Offset(128f, 214f),
        Offset(90f, 140f),
    )
private const val DIE_LABEL_TEXT = 10f
private const val DIE_LABEL_TOP = 40f
private val CavityRect = Rect(140f, 62f, 250f, 150f)
private const val CAVITY_CORNER = 10f
private const val CAVITY_STROKE = 3f
private val PlugInDie = Rect(152f, 74f, 238f, 132f)
private const val PLUG_CORNER = 6f
private const val PIN_LEFT = 158f
private const val PIN_PITCH = 10f
private const val PIN_WIDTH = 7f
private const val CONTACT_TOP = 80f
private const val CONTACT_HEIGHT = 14f
private const val WIRE_TOP = 96f
private const val WIRE_HEIGHT = 26f
private val PlugFootRect = Rect(180f, 132f, 210f, 150f)
private const val FOOT_CORNER = 3f
private val RamOutline = listOf(Offset(170f, 150f), Offset(220f, 150f), Offset(195f, 196f))

private val LeftHandle =
    listOf(
        Offset(140f, 206f),
        Offset(86f, 470f),
        Offset(88f, 494f),
        Offset(106f, 502f),
        Offset(124f, 502f),
        Offset(138f, 496f),
        Offset(142f, 482f),
        Offset(176f, 210f),
    )
private val LeftPivot = Offset(158f, 210f)
private val RightPivot = Offset(232f, 210f)
private const val MIRROR_X = 390f
private const val GRIP_LEFT = 96f
private const val GRIP_LENGTH = 26f
private const val GRIP_TOP = 400f
private const val GRIP_PITCH = 22f
private const val GRIP_WIDTH = 6f
private const val GRIPS = 4

private const val GAUGE_OUTLINE = 22f
private const val GAUGE_BAND = 16f
private const val CHIP_TEXT = 13f
private const val CHIP_DISTANCE = 34f
private const val CHIP_PAD_X = 8f
private const val CHIP_PAD_Y = 4f
private const val CHIP_CORNER = 6f
private const val LABEL_TEXT = 12f
private const val LABEL_RISE = 0.55f
private const val NEEDLE_REACH = 6f
private const val NEEDLE_OUTLINE = 7f
private const val NEEDLE = 4f
private const val HUB = 8f

private const val PATH_ALPHA = 0.8f
private const val PATH_WIDTH = 4f
private val PathDash = floatArrayOf(10f, 8f)
private const val ARROW_GAP = 16f
private const val ARROW_LENGTH = 14f
private const val ARROW_HALF = 9f
private const val ARROW_STROKE = 2f
private const val KNOB = 38f
private const val KNOB_PRESSED = 34f
private const val KNOB_GLOW = 8f
private const val KNOB_RING_INSET = 9f
private const val KNOB_RING = 2f
private val KnobRingDash = floatArrayOf(4f, 4f)
private const val KNOB_ARROW = 12f
private const val KNOB_ARROW_HEAD = 9f
private const val KNOB_ARROW_BACK = 3f
private const val KNOB_ARROW_WIDTH = 4f
private const val HALF_TURN = 180f

/** The words drawn on the gauge and the head, already localized. */
internal class CrimperLabels(
    val click: String,
    val tooSoft: String,
    val tooHard: String,
    val die: String,
)

private fun polygon(points: List<Offset>) =
    Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }

/** The steel head with the die cavity and a plug seated in it; its outline turns red on a mistake. */
internal fun DrawScope.drawHead(
    text: TextMeasurer,
    die: String,
    mark: Mark,
) {
    val head = polygon(HeadOutline)
    drawPath(head, SceneInk.Steel)
    drawPath(head, if (mark.isMistake) SceneInk.Critical else SceneInk.Ink, style = Stroke(INK))
    val label = text.measure(die, designText(DIE_LABEL_TEXT, FontWeight.Bold))
    drawText(label, SceneInk.White, Offset(C.GaugeCenter.x - label.size.width / 2f, DIE_LABEL_TOP))
    drawRoundRect(SceneInk.Cavity, CavityRect.topLeft, CavityRect.size, CornerRadius(CAVITY_CORNER))
    drawRoundRect(
        SceneInk.Ink,
        CavityRect.topLeft,
        CavityRect.size,
        CornerRadius(CAVITY_CORNER),
        style = Stroke(CAVITY_STROKE),
    )
    drawRoundRect(SceneInk.PlugBody, PlugInDie.topLeft, PlugInDie.size, CornerRadius(PLUG_CORNER))
    for ((i, color) in SceneInk.DiePins.withIndex()) {
        val x = PIN_LEFT + i * PIN_PITCH
        drawRect(SceneInk.Contact, Offset(x, CONTACT_TOP), Size(PIN_WIDTH, CONTACT_HEIGHT))
        drawRect(color, Offset(x, WIRE_TOP), Size(PIN_WIDTH, WIRE_HEIGHT))
    }
    drawRoundRect(SceneInk.PlugFoot, PlugFootRect.topLeft, PlugFootRect.size, CornerRadius(FOOT_CORNER))
    val ram = polygon(RamOutline)
    drawPath(ram, SceneInk.SteelDark)
    drawPath(ram, SceneInk.Ink, style = Stroke(CAVITY_STROKE))
}

/** The two red handles, opened by [C.handleTilt] around their pivots under the head. */
internal fun DrawScope.drawHandles(fraction: Float) {
    val tilt = C.handleTilt(fraction)
    val right = LeftHandle.map { Offset(MIRROR_X - it.x, it.y) }
    rotate(tilt, LeftPivot) { drawHandle(polygon(LeftHandle), GRIP_LEFT) }
    rotate(-tilt, RightPivot) { drawHandle(polygon(right), MIRROR_X - GRIP_LEFT - GRIP_LENGTH) }
}

private fun DrawScope.drawHandle(
    path: Path,
    gripLeft: Float,
) {
    drawPath(path, SceneInk.HandleRed)
    drawPath(path, SceneInk.Ink, style = Stroke(INK))
    for (i in 0..<GRIPS) {
        val y = GRIP_TOP + i * GRIP_PITCH
        drawLine(
            SceneInk.HandleShade,
            Offset(gripLeft, y),
            Offset(gripLeft + GRIP_LENGTH, y),
            GRIP_WIDTH,
            StrokeCap.Round,
        )
    }
}

/** The squeeze gauge: soft range, the green CLICK window, the too-hard range and the needle. */
internal fun DrawScope.drawGauge(
    fraction: Float,
    window: ClosedFloatingPointRange<Float>,
    text: TextMeasurer,
    labels: CrimperLabels,
) {
    val c = C.GaugeCenter
    val r = C.GAUGE_RADIUS
    gaugeArc(0f, 1f, SceneInk.Ink, GAUGE_OUTLINE)
    gaugeArc(0f, window.start, SceneInk.GaugeTrack, GAUGE_BAND)
    gaugeArc(window.start, window.endInclusive, SceneInk.Window, GAUGE_BAND)
    gaugeArc(window.endInclusive, 1f, SceneInk.Critical, GAUGE_BAND)
    drawClickChip(C.angleAt((window.start + window.endInclusive) / 2), text, labels.click)
    val soft = text.measure(labels.tooSoft, designText(LABEL_TEXT, FontWeight.Bold))
    drawText(soft, SceneInk.Help, c + Offset(-r - soft.size.width / 2f, -r * LABEL_RISE - soft.size.height))
    if (window.endInclusive < 1f) {
        val hard = text.measure(labels.tooHard, designText(LABEL_TEXT, FontWeight.Bold))
        drawText(hard, SceneInk.TooHardText, c + Offset(r - hard.size.width / 2f, -r * LABEL_RISE - hard.size.height))
    }
    val angle = C.angleAt(fraction)
    val tip = c + Offset(cos(angle), sin(angle)) * (r + NEEDLE_REACH)
    drawLine(SceneInk.Ink, c, tip, NEEDLE_OUTLINE, StrokeCap.Round)
    drawLine(SceneInk.BrassButton, c, tip, NEEDLE, StrokeCap.Round)
    drawCircle(SceneInk.BrassButton, HUB, c)
    drawCircle(SceneInk.Ink, HUB, c, style = Stroke(THIN_INK))
}

private fun DrawScope.gaugeArc(
    from: Float,
    to: Float,
    color: Color,
    width: Float,
) {
    if (to <= from) return
    val r = C.GAUGE_RADIUS
    val topLeft = C.GaugeCenter - Offset(r, r)
    val start = C.angleAt(from).degrees()
    val sweep = C.angleAt(to).degrees() - start
    drawArc(
        color,
        start,
        sweep,
        useCenter = false,
        topLeft,
        Size(2 * r, 2 * r),
        style = Stroke(width, cap = StrokeCap.Butt),
    )
}

/** The green "CLICK" chip over the middle of the window. */
private fun DrawScope.drawClickChip(
    angle: Float,
    text: TextMeasurer,
    click: String,
) {
    val chip = text.measure(click, designText(CHIP_TEXT, FontWeight.ExtraBold))
    val center = C.GaugeCenter + Offset(cos(angle), sin(angle)) * (C.GAUGE_RADIUS + CHIP_DISTANCE)
    val size = Size(chip.size.width + 2 * CHIP_PAD_X, chip.size.height + 2 * CHIP_PAD_Y)
    val topLeft = center - Offset(size.width / 2, size.height / 2)
    drawRoundRect(SceneInk.Window, topLeft, size, CornerRadius(CHIP_CORNER))
    drawRoundRect(SceneInk.Ink, topLeft, size, CornerRadius(CHIP_CORNER), style = Stroke(THIN_INK))
    drawText(chip, SceneInk.White, topLeft + Offset(CHIP_PAD_X, CHIP_PAD_Y))
}

/** The brass knob to drag, with a dotted path and an arrow toward the closed position. */
internal fun DrawScope.drawKnob(
    fraction: Float,
    squeezing: Boolean,
) {
    val knob = C.knobAt(fraction)
    val closed = C.knobAt(1f)
    val dashes = PathEffect.dashPathEffect(PathDash)
    drawLine(SceneInk.BrassButton.copy(alpha = PATH_ALPHA), knob, closed, PATH_WIDTH, StrokeCap.Round, dashes)
    val tip = closed - Offset(ARROW_GAP, 0f)
    val head = polygon(listOf(tip, tip + Offset(ARROW_LENGTH, -ARROW_HALF), tip + Offset(ARROW_LENGTH, ARROW_HALF)))
    drawPath(head, SceneInk.BrassButton)
    drawPath(head, SceneInk.Ink, style = Stroke(ARROW_STROKE))
    val radius = if (squeezing) KNOB_PRESSED else KNOB
    drawCircle(SceneInk.BrassGlow, radius + KNOB_GLOW, knob)
    drawCircle(SceneInk.BrassButton, radius, knob)
    drawCircle(SceneInk.Ink, radius, knob, style = Stroke(INK))
    val ring = Stroke(KNOB_RING, pathEffect = PathEffect.dashPathEffect(KnobRingDash))
    drawCircle(SceneInk.BrassDeep, radius - KNOB_RING_INSET, knob, style = ring)
    translate(knob.x, knob.y) {
        val arrow = Offset(-KNOB_ARROW, 0f)
        drawLine(SceneInk.Ink, Offset(KNOB_ARROW, 0f), arrow, KNOB_ARROW_WIDTH, StrokeCap.Round)
        drawLine(SceneInk.Ink, arrow, Offset(-KNOB_ARROW_BACK, -KNOB_ARROW_HEAD), KNOB_ARROW_WIDTH, StrokeCap.Round)
        drawLine(SceneInk.Ink, arrow, Offset(-KNOB_ARROW_BACK, KNOB_ARROW_HEAD), KNOB_ARROW_WIDTH, StrokeCap.Round)
    }
}

private fun Float.degrees(): Float = this * HALF_TURN / PI.toFloat()
