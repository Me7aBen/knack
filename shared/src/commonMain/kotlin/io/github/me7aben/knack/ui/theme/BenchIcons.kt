@file:Suppress("MagicNumber") // Each icon is drawn in fractions of its own box; the numbers are the drawing.

package io.github.me7aben.knack.ui.theme

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

// Drawn icons. No icon font: everything on the bench is drawn with the same ink.

/** A shield with an exclamation mark, the sign of a critical step. */
internal fun DrawScope.drawShield(
    color: Color,
    mark: Color,
) {
    val w = size.width
    val h = size.height
    val shield =
        Path().apply {
            moveTo(w * 0.5f, 0f)
            lineTo(w * 0.95f, h * 0.18f)
            cubicTo(w * 0.95f, h * 0.6f, w * 0.75f, h * 0.85f, w * 0.5f, h)
            cubicTo(w * 0.25f, h * 0.85f, w * 0.05f, h * 0.6f, w * 0.05f, h * 0.18f)
            close()
        }
    drawPath(shield, color)
    drawLine(mark, Offset(w * 0.5f, h * 0.25f), Offset(w * 0.5f, h * 0.58f), w * 0.14f, StrokeCap.Round)
    drawCircle(mark, w * 0.08f, Offset(w * 0.5f, h * 0.76f))
}

/** A warning triangle with an exclamation mark, drawn centered at [center]. */
internal fun DrawScope.drawWarningTriangle(
    center: Offset,
    side: Float,
    fill: Color,
    ink: Color,
) {
    val h = side * 0.87f
    val path =
        Path().apply {
            moveTo(center.x, center.y - h / 2)
            lineTo(center.x + side / 2, center.y + h / 2)
            lineTo(center.x - side / 2, center.y + h / 2)
            close()
        }
    drawPath(path, fill)
    drawPath(path, ink, style = Stroke(side * 0.09f, join = StrokeJoin.Round))
    drawLine(
        ink,
        Offset(center.x, center.y - h * 0.15f),
        Offset(center.x, center.y + h * 0.17f),
        side * 0.1f,
        StrokeCap.Round,
    )
    drawCircle(ink, side * 0.06f, Offset(center.x, center.y + h * 0.33f))
}

/** A light bulb of height [height] centered at [center]. */
internal fun DrawScope.drawBulb(
    center: Offset,
    height: Float,
    glass: Color,
    ink: Color,
) {
    val r = height * 0.34f
    val bulbCenter = Offset(center.x, center.y - height * 0.12f)
    drawCircle(glass, r, bulbCenter)
    drawCircle(ink, r, bulbCenter, style = Stroke(height * 0.07f))
    val base = Size(r * 1.1f, height * 0.22f)
    val baseTop = Offset(center.x - base.width / 2, bulbCenter.y + r * 0.9f)
    drawRoundRect(ink, baseTop, base, CornerRadius(height * 0.04f))
}

/** A check mark in a box of [size]. */
internal fun DrawScope.drawCheck(
    color: Color,
    width: Float = size.minDimension * 0.14f,
) {
    val path =
        Path().apply {
            moveTo(size.width * 0.18f, size.height * 0.52f)
            lineTo(size.width * 0.42f, size.height * 0.75f)
            lineTo(size.width * 0.84f, size.height * 0.28f)
        }
    drawPath(path, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** A cross (close). */
internal fun DrawScope.drawCross(color: Color) {
    val s = size.minDimension
    val w = s * 0.13f
    drawLine(color, Offset(s * 0.15f, s * 0.15f), Offset(s * 0.85f, s * 0.85f), w, StrokeCap.Round)
    drawLine(color, Offset(s * 0.85f, s * 0.15f), Offset(s * 0.15f, s * 0.85f), w, StrokeCap.Round)
}

/** A dashed outline with a soft halo: where something goes. */
internal fun DrawScope.drawBrassTarget(
    color: Color,
    corner: Float,
    halo: Boolean,
    width: Float = 2.5.dp.toPx(),
) {
    if (halo) {
        drawRoundRect(color.copy(alpha = 0.22f), cornerRadius = CornerRadius(corner))
        drawRoundRect(
            color.copy(alpha = 0.35f),
            topLeft = Offset(-width * 2, -width * 2),
            size = Size(size.width + width * 4, size.height + width * 4),
            cornerRadius = CornerRadius(corner + width * 2),
            style = Stroke(width * 2),
        )
    }
    drawRoundRect(
        color,
        cornerRadius = CornerRadius(corner),
        style = Stroke(width, pathEffect = PathEffect.dashPathEffect(floatArrayOf(width * 3, width * 2))),
    )
}

/** A speaker, with sound waves or, when [muted], a cross. */
internal fun DrawScope.drawSpeaker(
    color: Color,
    muted: Boolean,
) {
    val w = size.width
    val h = size.height
    val body =
        Path().apply {
            moveTo(w * 0.08f, h * 0.36f)
            lineTo(w * 0.28f, h * 0.36f)
            lineTo(w * 0.52f, h * 0.14f)
            lineTo(w * 0.52f, h * 0.86f)
            lineTo(w * 0.28f, h * 0.64f)
            lineTo(w * 0.08f, h * 0.64f)
            close()
        }
    drawPath(body, color, style = Stroke(w * 0.08f, join = StrokeJoin.Round))
    val stroke = w * 0.08f
    if (muted) {
        drawLine(color, Offset(w * 0.66f, h * 0.36f), Offset(w * 0.94f, h * 0.64f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.94f, h * 0.36f), Offset(w * 0.66f, h * 0.64f), stroke, StrokeCap.Round)
    } else {
        for (r in listOf(0.18f, 0.32f)) {
            drawArc(
                color,
                startAngle = -50f,
                sweepAngle = 100f,
                useCenter = false,
                topLeft = Offset(w * 0.52f - w * r, h * 0.5f - h * r),
                size = Size(w * r * 2, h * r * 2),
                style = Stroke(stroke, cap = StrokeCap.Round),
            )
        }
    }
}
