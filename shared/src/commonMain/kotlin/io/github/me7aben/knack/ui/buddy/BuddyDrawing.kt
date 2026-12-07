@file:Suppress("MagicNumber") // Coordinates in the 240 x 230 design box of the character model.

package io.github.me7aben.knack.ui.buddy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** The design box every [BuddyShape] number lives in. */
internal val BuddyDesignSize = Size(240f, 230f)

internal val BuddyOrange = Color(0xFFDC6F19)
private val BuddyEdge = Color(0xFFC4561F)
private val LeftRing = Color(0xFF7E4A9C)
private val RightRing = Color(0xFF83C00C)
private val Pupil = Color(0xFF111111)
private val Sclera = Color.White
internal val BellyInk = Color(0xFF7A3410)
private val Shadow = Color(0x38000000)

private const val CENTER_X = 120f

// A fixed bump per point keeps the body irregular, and always the same individual.
private val Lumps =
    floatArrayOf(0.015f, -0.01f, 0.012f, -0.008f, 0.01f, -0.015f, 0.008f, 0.01f, -0.012f, 0.005f, 0.015f, -0.01f)

private const val EDGE_GROW = 5f
private const val LOBE_RX = 24f
private const val LOBE_RY = 18f
private const val EYE_POINTS = 44
private const val LEFT_EYE_X = 96f
private const val RIGHT_EYE_X = 144f
private const val LEFT_EYE_R = 21f
private const val RIGHT_EYE_R = 27f
private const val RING_FRACTION = 0.3f
private const val PUPIL_TILT = -16f
private const val DEG = (PI / 180).toFloat()

/** What moves on top of the shape every frame. */
internal class BuddyFrame(
    val blink: Float,
    val belly: BellyGlyph?,
    val bellyText: TextLayoutResult?,
    val sparkles: Boolean,
    val sweat: Boolean,
)

/** Draws the buddy scaled to fit, bottom-centered. */
internal fun DrawScope.drawBuddy(
    shape: BuddyShape,
    frame: BuddyFrame,
) {
    val scale = min(size.width / BuddyDesignSize.width, size.height / BuddyDesignSize.height)
    val left = (size.width - BuddyDesignSize.width * scale) / 2
    val top = size.height - BuddyDesignSize.height * scale
    translate(left, top) {
        scale(scale, pivot = Offset.Zero) { drawBuddyInDesignBox(shape, frame) }
    }
}

private fun DrawScope.drawBuddyInDesignBox(
    p: BuddyShape,
    frame: BuddyFrame,
) {
    val lowest =
        max(
            p.cy + p.ry * p.bottom,
            max(lobeCenter(p, p.leftAngle).y, lobeCenter(p, p.rightAngle).y) + LOBE_RY * p.lobeSize,
        )
    val shadowRx = p.rx * (1 + p.spread) * 1.08f
    drawOval(Shadow, Offset(CENTER_X - shadowRx, lowest + 4f - 7f), Size(shadowRx * 2, 14f))

    drawPath(mass(p, EDGE_GROW), BuddyEdge)
    drawPath(mass(p, 0f), BuddyOrange)

    val eyeY = p.cy - p.ry * 0.14f * p.top + p.dent * 0.35f
    drawEye(Offset(LEFT_EYE_X, eyeY + 5f), LEFT_EYE_R, LeftRing, p, outerSign = -1f, blink = frame.blink)
    drawEye(Offset(RIGHT_EYE_X, eyeY - 1f), RIGHT_EYE_R, RightRing, p, outerSign = 1f, blink = frame.blink)

    val bellyCenter = Offset(CENTER_X, p.cy + p.ry * 0.62f * p.bottom)
    when (frame.belly) {
        BellyGlyph.Check -> drawBellyCheck(bellyCenter)
        is BellyGlyph.Sign ->
            frame.bellyText?.let {
                drawText(it, topLeft = bellyCenter - Offset(it.size.width / 2f, it.size.height / 2f))
            }
        null -> Unit
    }
    if (frame.sparkles || p.happy > 0.5f) {
        drawSparkle(Offset(42f, 66f), 14f)
        drawSparkle(Offset(200f, 47f), 10f)
    }
    if (frame.sweat) drawSweat(Offset(CENTER_X + p.rx * 0.95f, p.cy - p.ry * 0.75f))
}

/** Body and both lobes as one silhouette, grown by [grow] for the painted edge. */
private fun mass(
    p: BuddyShape,
    grow: Float,
): Path {
    val body = bodyPath(p.copy(rx = p.rx + grow, ry = p.ry + grow))
    val withLeft = Path().apply { op(body, lobe(p, p.leftAngle, grow), PathOperation.Union) }
    return Path().apply { op(withLeft, lobe(p, p.rightAngle, grow), PathOperation.Union) }
}

/** A closed Catmull-Rom curve through 12 bumped points around the body. */
private fun bodyPath(p: BuddyShape): Path {
    val n = Lumps.size
    val points =
        List(n) { i ->
            val t = i.toFloat() / n * 2 * PI.toFloat() - PI.toFloat() / 2
            val s = sin(t)
            val c = cos(t)
            val k = 1 + Lumps[i]
            var x = CENTER_X + c * p.rx * k * (1 + if (s > 0) p.spread * s else 0f) + if (s < 0) p.lean * -s else 0f
            var y = p.cy + s * p.ry * k * if (s > 0) p.bottom else p.top
            if (i == 0) y += p.dent
            if (i == 1 || i == n - 1) y += p.dent * 0.35f
            x = x.coerceIn(0f, BuddyDesignSize.width)
            Offset(x, y)
        }
    return Path().apply {
        moveTo(points[0].x, points[0].y)
        for (i in 0..<n) {
            val a = points[(i - 1 + n) % n]
            val b = points[i]
            val c = points[(i + 1) % n]
            val e = points[(i + 2) % n]
            cubicTo(
                b.x + (c.x - a.x) / 6,
                b.y + (c.y - a.y) / 6,
                c.x - (e.x - b.x) / 6,
                c.y - (e.y - b.y) / 6,
                c.x,
                c.y,
            )
        }
        close()
    }
}

private fun lobeCenter(
    p: BuddyShape,
    degrees: Float,
) = Offset(
    CENTER_X + cos(degrees * DEG) * p.rx * p.lobeDistance,
    p.cy + sin(degrees * DEG) * p.ry * p.lobeDistance,
)

/** A flipper: an ellipse sitting on the body at [degrees], turned to follow the outline. */
private fun lobe(
    p: BuddyShape,
    degrees: Float,
    grow: Float,
): Path {
    val rx = LOBE_RX * p.lobeSize + grow
    val ry = LOBE_RY * p.lobeSize + grow
    return Path().apply {
        addOval(Rect(-rx, -ry, rx, ry))
        transform(Matrix().apply { rotateZ(degrees) })
        translate(lobeCenter(p, degrees))
    }
}

/**
 * The eye outline: a circle whose top is cut by a slanted line, so the ring follows the cut.
 * [outerSign] says which side is the outer one (-1 left eye, 1 right eye).
 */
private fun eyePath(
    center: Offset,
    r: Float,
    cut: Float,
    slope: Float,
    outerSign: Float,
): Path =
    Path().apply {
        for (i in 0..<EYE_POINTS) {
            val t = i.toFloat() / EYE_POINTS * 2 * PI.toFloat()
            val x = center.x + cos(t) * r
            var y = center.y + sin(t) * r
            val outer = (x - center.x) / r * outerSign
            val line = center.y - r + cut * 2 * r + slope * r * 0.55f * outer
            if (y < line) y = line
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

private fun DrawScope.drawEye(
    center: Offset,
    r: Float,
    ring: Color,
    p: BuddyShape,
    outerSign: Float,
    blink: Float,
) {
    val blinking = blink > p.cut
    val cut = max(p.cut, blink)
    val outline = eyePath(center, r, cut, if (blinking) 0f else p.slope, outerSign)
    drawPath(outline, Sclera)
    if (p.happy > 0.5f) {
        val arc =
            Path().apply {
                moveTo(center.x - r * 0.45f, center.y + r * 0.22f)
                quadraticTo(center.x, center.y - r * 0.6f, center.x + r * 0.45f, center.y + r * 0.22f)
            }
        drawPath(arc, Pupil, style = Stroke(r * 0.24f, cap = StrokeCap.Round))
    } else {
        val gx = p.gazeX * r * 0.3f
        val gy = p.gazeY * r * 0.3f + cut * r * 0.55f
        val pupilCenter = Offset(center.x + gx, center.y + gy + r * 0.1f)
        clipPath(outline) {
            rotate(PUPIL_TILT, pupilCenter) {
                val prx = r * 0.6f * p.pupil
                val pry = r * 0.46f * p.pupil
                drawOval(Pupil, pupilCenter - Offset(prx, pry), Size(prx * 2, pry * 2))
            }
        }
    }
    drawPath(outline, ring, style = Stroke(r * RING_FRACTION, join = StrokeJoin.Round))
}
