package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import io.github.me7aben.knack.ui.interaction.Swatch
import io.github.me7aben.knack.ui.interaction.TapZone

/** A wire color; [stripe] is set for the white wires striped with a color. */
data class WireColor(
    val base: Color,
    val stripe: Color? = null,
) {
    val swatch: Swatch get() = Swatch(base, stripe)
}

// Geometry of the drawing, in design units (the painter scales it to the real size).
private val DesignSize = Size(800f, 420f)
private val HousingTopLeft = Offset(100f, 40f)
private val HousingSize = Size(600f, 350f)
private val HousingCorner = CornerRadius(28f)
private const val HOUSING_STROKE = 4f
private val LatchTopLeft = Offset(330f, 360f)
private val LatchSize = Size(140f, 40f)
private val LatchCorner = CornerRadius(10f)

private const val PIN_COUNT = 8
private const val FIRST_PIN_X = 158f
private const val PIN_PITCH = 68f
private const val PIN_WIDTH = 30f
private const val PIN_TOP = 70f
private const val PIN_BOTTOM = 230f
private val PinCorner = CornerRadius(5f)
private val ShineInset = Offset(4f, 6f)
private const val SHINE_WIDTH = 6f
private const val BENT_ANGLE = 14f

private const val WIRE_TOP = 250f
private const val WIRE_WIDTH = 40f
private const val WIRE_LENGTH = 120f
private val WireCorner = CornerRadius(10f)
private const val STRIPE_INSET = 10f
private const val STRIPE_WIDTH = 20f

private const val ZONE_MARGIN = 10f

private val HousingFill = Color(0xFFE3EAEE)
private val HousingEdge = Color(0xFF8D9CA6)
private val LatchFill = Color(0xFFC9D4DA)
private val Gold = Color(0xFFD4A537)
private val TarnishedGold = Color(0xFF8C6A1F)
private val Shine = Color(0x33FFFFFF)

/** 0-based index of the contact drawn bent in the "find the fault" step (pin 6). */
const val BENT_PIN_INDEX = 5

private fun pinLeft(index: Int): Float = FIRST_PIN_X + index * PIN_PITCH

/** One tap zone per contact, ids "1".."8", slightly larger than the contact itself. */
val PinZones: List<TapZone> =
    (0..<PIN_COUNT).map { i ->
        TapZone(
            id = (i + 1).toString(),
            left = (pinLeft(i) - ZONE_MARGIN) / DesignSize.width,
            top = (PIN_TOP - ZONE_MARGIN) / DesignSize.height,
            right = (pinLeft(i) + PIN_WIDTH + ZONE_MARGIN) / DesignSize.width,
            bottom = (PIN_BOTTOM + ZONE_MARGIN) / DesignSize.height,
        )
    }

/**
 * A flat drawing of an RJ45 plug seen from the front: eight gold contacts above eight wires.
 * [bentPin] (0-based) is drawn tilted and tarnished, as a defect to find.
 */
class ConnectorPainter(
    private val wires: List<WireColor>,
    private val bentPin: Int? = null,
) : Painter() {
    override val intrinsicSize: Size = DesignSize

    override fun DrawScope.onDraw() {
        scale(size.width / DesignSize.width, size.height / DesignSize.height, pivot = Offset.Zero) {
            drawRoundRect(HousingFill, HousingTopLeft, HousingSize, HousingCorner)
            drawRoundRect(HousingEdge, HousingTopLeft, HousingSize, HousingCorner, style = Stroke(HOUSING_STROKE))
            drawRoundRect(LatchFill, LatchTopLeft, LatchSize, LatchCorner)
            for ((i, wire) in wires.withIndex()) drawWire(i, wire)
            for (i in 0..<PIN_COUNT) drawPin(i, bent = i == bentPin)
        }
    }

    private fun DrawScope.drawWire(
        index: Int,
        wire: WireColor,
    ) {
        val left = pinLeft(index) + PIN_WIDTH / 2 - WIRE_WIDTH / 2
        drawRoundRect(wire.base, Offset(left, WIRE_TOP), Size(WIRE_WIDTH, WIRE_LENGTH), WireCorner)
        wire.stripe?.let { drawRect(it, Offset(left + STRIPE_INSET, WIRE_TOP), Size(STRIPE_WIDTH, WIRE_LENGTH)) }
    }

    private fun DrawScope.drawPin(
        index: Int,
        bent: Boolean,
    ) {
        val topLeft = Offset(pinLeft(index), PIN_TOP)
        val pinSize = Size(PIN_WIDTH, PIN_BOTTOM - PIN_TOP)
        rotate(if (bent) BENT_ANGLE else 0f, pivot = Offset(topLeft.x + PIN_WIDTH / 2, PIN_BOTTOM)) {
            drawRoundRect(if (bent) TarnishedGold else Gold, topLeft, pinSize, PinCorner)
            drawRect(Shine, topLeft + ShineInset, Size(SHINE_WIDTH, pinSize.height - ShineInset.y * 2))
        }
    }
}
