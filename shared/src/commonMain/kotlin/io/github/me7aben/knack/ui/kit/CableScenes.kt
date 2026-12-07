package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import io.github.me7aben.knack.ui.interaction.RulerGeometry

private const val JACKET_HEIGHT = 0.62f
private const val STRIP_ALPHA = 0.55f
private const val CUT_ALPHA = 0.3f
private const val TRIM_JACKET = 0.38f
private const val WIRE_GAP = 1.06f
private const val JACKET_LIGHT = 0.25f
private const val MARK_DIVISOR = 18
private const val INK_DIVISOR = 20
private const val DASH_DIVISOR = 6
private const val GAP_DIVISOR = 8
private const val JACKET_MID = 0.4f

/** Extra length of each untrimmed wire past the longest value, in units: uneven, as after untwisting. */
private val UntrimmedExtra = listOf(4.5f, 7f, 5.5f, 8f, 6f, 9f, 5f, 7.5f)

/**
 * The cable for "strip the outer jacket": a grey jacket that ends at the ruler's zero (its right
 * end), with the part to strip, from the cutter to the end, washed out and outlined.
 */
internal fun DrawScope.drawStripScene(g: RulerGeometry) {
    val height = (g.subjectBottom - g.subjectTop) * JACKET_HEIGHT
    val top = g.subjectCenterY - height / 2
    val corner = CornerRadius(height / 2)
    drawJacket(0f, g.zeroX, top, height, corner)
    val from = g.cutX.coerceAtMost(g.zeroX)
    if (from < g.zeroX) {
        drawRect(Color.White.copy(alpha = STRIP_ALPHA), Offset(from, top), Size(g.zeroX - from, height))
        val dash = PathEffect.dashPathEffect(floatArrayOf(height / DASH_DIVISOR, height / GAP_DIVISOR))
        drawRect(
            SceneInk.MistakeMark,
            Offset(from, top),
            Size(g.zeroX - from, height),
            style = Stroke(height / MARK_DIVISOR, pathEffect = dash),
        )
    }
}

/**
 * The untwisted wires for "cut the wires straight": the jacket on the left ends at the ruler's zero,
 * the eight T568B wires lie flat side by side out of it, and what is past the cutter (to be cut
 * off) is faded.
 */
internal fun DrawScope.drawTrimScene(
    g: RulerGeometry,
    maxValue: Float,
) {
    val band = g.subjectBottom - g.subjectTop
    val thickness = band / (T568B.colors.size * WIRE_GAP)
    val jacketHeight = band * (1 + TRIM_JACKET)
    drawJacket(
        -thickness,
        g.zeroX + thickness,
        g.subjectCenterY - jacketHeight / 2,
        jacketHeight,
        CornerRadius(thickness),
    )
    for ((i, color) in T568B.colors.withIndex()) {
        val y = g.subjectTop + thickness * WIRE_GAP * (i + 0.5f)
        val end = g.xOf(maxValue + UntrimmedExtra[i])
        val cut = g.cutX.coerceIn(g.zeroX, end)
        drawInsulatedWire(g.zeroX, cut, y, thickness, color, copperEnd = false)
        drawInsulatedWire(cut, end, y, thickness, color, alpha = CUT_ALPHA)
    }
}

/** A grey PVC jacket with a soft highlight on top and the cable's print. */
private fun DrawScope.drawJacket(
    left: Float,
    right: Float,
    top: Float,
    height: Float,
    corner: CornerRadius,
) {
    val body =
        Brush.verticalGradient(
            0f to lerp(SceneInk.JacketRim, Color.White, JACKET_LIGHT),
            JACKET_MID to SceneInk.JacketRim,
            1f to SceneInk.Jacket,
            startY = top,
            endY = top + height,
        )
    drawRoundRect(body, Offset(left - corner.x, top), Size(right - left + corner.x, height), corner)
    drawRoundRect(
        SceneInk.Ink,
        Offset(left - corner.x, top),
        Size(right - left + corner.x, height),
        corner,
        style =
            Stroke(
                height / INK_DIVISOR,
            ),
    )
}
