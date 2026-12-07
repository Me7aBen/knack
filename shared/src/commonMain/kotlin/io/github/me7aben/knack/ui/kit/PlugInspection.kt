package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.painter.Painter
import io.github.me7aben.knack.ui.interaction.TapZone

// Design units: the plug lies along x (cable on the left, front on the right) and is shown turned a
// quarter to the left, so on a phone the front is at the top and the eight channels share the width.
private val Design = Size(560f, 440f)
private const val HOUSING_LEFT = 20f
private const val HOUSING_RIGHT = 550f
private const val HOUSING_TOP = 10f
private const val HOUSING_BOTTOM = 430f
private const val CHANNEL_TOP = 40f
private const val CHANNEL = 45f
private const val WIRES = 8
private const val JACKET_END = 250f
private const val JACKET_TOP = 110f
private const val JACKET_BOTTOM = 330f
private const val WEDGE_LEFT = 200f
private const val WEDGE_RIGHT = 240f
private const val WIRE_FRONT = 532f
private const val SHORT_WIRE_END = 410f
private const val CONTACT_LEFT = 442f
private const val CONTACT_WIDTH = 24f
private const val CONTACT_INSET = 6f
private const val TEETH = 3
private const val QUARTER_TURN = 90f
private const val TOOTH_RISE = 3f
private const val WIRE_THICKNESS = 0.78f
private const val JACKET_OVERHANG = 20f
private const val JACKET_CORNER = 14f
private const val INK = 4f
private const val THIN_INK = 2f
private const val HOUSING_CORNER = 26f
private const val HOUSING_INK = 5f
private const val WEDGE_INK = 3f
private const val WEDGE_INSET = 14f
private const val RIDGE_ALPHA = 0.5f
private const val SHINE_ALPHA = 0.5f
private const val SHINE_INSET_X = 30f
private const val SHINE_INSET_RIGHT = 40f
private const val SHINE_Y = 12f
private const val SHINE_WIDTH = 6f
private const val JACKET_MID = 0.45f
private const val GOLD_LOW = 0.35f
private const val GOLD_HIGH = 0.6f

private const val END_ZONE_LEFT = 482f
private const val CONTACT_ZONE_LEFT = 430f
private const val CONTACT_ZONE_RIGHT = 480f
private const val JACKET_ZONE_LEFT = 120f
private const val JACKET_ZONE_RIGHT = 262f
private const val GUIDE_INSET = 3f
private const val GUIDE_CORNER = 12f
private const val GUIDE_DASH = 10f
private const val GUIDE_ALPHA = 0.85f

private val ClearPlastic = Color(0x66DDEBF2)
private val PlasticEdge = Color(0xFF8FA6B2)
private val WedgeFill = Color(0x99B9CBD4)
private val Gold = Color(0xFFD9AE3F)
private val GoldLight = Color(0xFFF3D27A)
private val JacketTop = Color(0xFF6A747A)
private val GoldDark = Color(0xFF9C7A22)

/** 0-based wire that stops short of the front in the inspection drawing (wire 6, green). */
const val SHORT_WIRE_INDEX = 5

private fun channelTop(i: Int) = CHANNEL_TOP + CHANNEL * i

/** A rectangle of the design as a zone of the turned drawing: design y goes across, design x goes up. */
private fun zone(
    id: String,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
) = TapZone(
    id,
    left = top / Design.height,
    top = 1 - right / Design.width,
    right = bottom / Design.height,
    bottom = 1 - left / Design.width,
)

/**
 * The tap zones of [PlugTopPainter], ids as in the kit: `end1`…`end8` (where each wire meets the
 * front), `contact1`…`contact8` and `jacket` (the jacket under the wedge).
 */
val InspectionZones: List<TapZone> =
    (0..<WIRES).map { i ->
        zone("end${i + 1}", END_ZONE_LEFT, channelTop(i), HOUSING_RIGHT, channelTop(i) + CHANNEL)
    } +
        (0..<WIRES).map { i ->
            zone("contact${i + 1}", CONTACT_ZONE_LEFT, channelTop(i), CONTACT_ZONE_RIGHT, channelTop(i) + CHANNEL)
        } +
        zone("jacket", JACKET_ZONE_LEFT, JACKET_TOP, JACKET_ZONE_RIGHT, JACKET_BOTTOM)

/**
 * A clear RJ45 plug seen from above, ready to crimp: the jacket goes in past the wedge, the eight
 * T568B wires run in their channels under the raised gold contacts to the front. The wire at
 * [shortWire] (0-based) stops short of the front, the defect to find; the rest is right.
 */
class PlugTopPainter(
    private val wires: List<WireColor>,
    private val shortWire: Int? = null,
) : Painter() {
    // Shown upright: the design's height becomes the width.
    override val intrinsicSize: Size = Size(Design.height, Design.width)

    override fun DrawScope.onDraw() {
        // Design (x, y) lands at (y, height - x): the front at the top, wire 1 on the left.
        withTransform({
            translate(0f, size.height)
            rotate(-QUARTER_TURN, pivot = Offset.Zero)
            scale(size.height / Design.width, size.width / Design.height, pivot = Offset.Zero)
        }) {
            drawJacket()
            for ((i, color) in wires.withIndex()) {
                val y = channelTop(i) + CHANNEL / 2
                val end = if (i == shortWire) SHORT_WIRE_END else WIRE_FRONT
                drawInsulatedWire(JACKET_END - CHANNEL, end, y, CHANNEL * WIRE_THICKNESS, color)
            }
            drawHousing()
            for (i in 0..<WIRES) drawContact(i)
            drawGuides()
        }
    }

    /** Dashed outlines around the three things to check: the wire ends, the contacts, the jacket. */
    private fun DrawScope.drawGuides() {
        val dash = PathEffect.dashPathEffect(floatArrayOf(GUIDE_DASH, GUIDE_DASH))
        val color = SceneInk.BrassButton.copy(alpha = GUIDE_ALPHA)
        val across = Size(0f, CHANNEL * WIRES)
        val guides =
            listOf(
                Offset(END_ZONE_LEFT, CHANNEL_TOP) to Size(HOUSING_RIGHT - END_ZONE_LEFT, across.height),
                Offset(CONTACT_ZONE_LEFT, CHANNEL_TOP) to Size(CONTACT_ZONE_RIGHT - CONTACT_ZONE_LEFT, across.height),
                Offset(JACKET_ZONE_LEFT, JACKET_TOP) to
                    Size(JACKET_ZONE_RIGHT - JACKET_ZONE_LEFT, JACKET_BOTTOM - JACKET_TOP),
            )
        for ((topLeft, guide) in guides) {
            drawRoundRect(
                color,
                topLeft + Offset(GUIDE_INSET, GUIDE_INSET),
                Size(guide.width - GUIDE_INSET * 2, guide.height - GUIDE_INSET * 2),
                CornerRadius(GUIDE_CORNER),
                style = Stroke(THIN_INK * 2, pathEffect = dash),
            )
        }
    }

    private fun DrawScope.drawJacket() {
        val top = JACKET_TOP
        val height = JACKET_BOTTOM - JACKET_TOP
        val body =
            Brush.verticalGradient(
                0f to JacketTop,
                JACKET_MID to SceneInk.JacketRim,
                1f to SceneInk.Jacket,
                startY = top,
                endY = top + height,
            )
        drawRoundRect(
            body,
            Offset(-JACKET_OVERHANG, top),
            Size(JACKET_END + JACKET_OVERHANG, height),
            CornerRadius(JACKET_CORNER),
        )
        drawRoundRect(
            SceneInk.Ink,
            Offset(-JACKET_OVERHANG, top),
            Size(JACKET_END + JACKET_OVERHANG, height),
            CornerRadius(JACKET_CORNER),
            style = Stroke(INK),
        )
    }

    private fun DrawScope.drawHousing() {
        val housing = Size(HOUSING_RIGHT - HOUSING_LEFT, HOUSING_BOTTOM - HOUSING_TOP)
        drawRoundRect(ClearPlastic, Offset(HOUSING_LEFT, HOUSING_TOP), housing, CornerRadius(HOUSING_CORNER))
        // Channel ridges and the wedge that will press on the jacket.
        for (i in 1..<WIRES) {
            val y = channelTop(i)
            drawLine(
                PlasticEdge.copy(alpha = RIDGE_ALPHA),
                Offset(JACKET_END + JACKET_OVERHANG, y),
                Offset(
                    HOUSING_RIGHT - WEDGE_INSET,
                    y,
                ),
                THIN_INK,
            )
        }
        drawRect(
            WedgeFill,
            Offset(WEDGE_LEFT, HOUSING_TOP + WEDGE_INSET),
            Size(
                WEDGE_RIGHT - WEDGE_LEFT,
                housing.height - WEDGE_INSET * 2,
            ),
        )
        drawRect(
            PlasticEdge,
            Offset(WEDGE_LEFT, HOUSING_TOP + WEDGE_INSET),
            Size(WEDGE_RIGHT - WEDGE_LEFT, housing.height - WEDGE_INSET * 2),
            style = Stroke(WEDGE_INK),
        )
        drawRoundRect(
            PlasticEdge,
            Offset(HOUSING_LEFT, HOUSING_TOP),
            housing,
            CornerRadius(HOUSING_CORNER),
            style = Stroke(HOUSING_INK),
        )
        // A soft reflection along the top of the clear plastic.
        drawLine(
            Color.White.copy(alpha = SHINE_ALPHA),
            Offset(HOUSING_LEFT + SHINE_INSET_X, HOUSING_TOP + SHINE_Y),
            Offset(
                HOUSING_RIGHT - SHINE_INSET_RIGHT,
                HOUSING_TOP + SHINE_Y,
            ),
            SHINE_WIDTH,
        )
    }

    /** A gold blade, still raised: its teeth will cut into the wire when crimped. */
    private fun DrawScope.drawContact(i: Int) {
        val top = channelTop(i) + CONTACT_INSET
        val height = CHANNEL - CONTACT_INSET * 2
        val body =
            Brush.horizontalGradient(
                0f to GoldDark,
                GOLD_LOW to Gold,
                GOLD_HIGH to GoldLight,
                1f to GoldDark,
                startX = CONTACT_LEFT,
                endX = CONTACT_LEFT + CONTACT_WIDTH,
            )
        drawRect(body, Offset(CONTACT_LEFT, top), Size(CONTACT_WIDTH, height))
        drawRect(SceneInk.Ink, Offset(CONTACT_LEFT, top), Size(CONTACT_WIDTH, height), style = Stroke(THIN_INK))
        val step = height / (TEETH + 1)
        for (t in 1..TEETH) {
            val y = top + step * t
            val tooth =
                Path().apply {
                    moveTo(CONTACT_LEFT, y - TOOTH_RISE)
                    lineTo(CONTACT_LEFT + CONTACT_WIDTH, y)
                    lineTo(CONTACT_LEFT, y + TOOTH_RISE)
                }
            drawPath(tooth, GoldDark, style = Stroke(THIN_INK))
        }
    }
}
