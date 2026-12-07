@file:Suppress("MagicNumber") // The cycle is laid out in design units; the numbers are the drawing.

package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter

// Design units: a bucket cut open so its inside shows, and the air above it.
private val Design = Size(440f, 360f)
private const val INK = 4f
private const val THIN = 2.5f
private const val WATER_TOP = 214f

private val Sky = Color(0xFFE6EEF0)
private val SkyLow = Color(0xFFD3E0E3)
private val BucketOut = Color(0xFF3F8FC4)
private val BucketIn = Color(0xFFBFDDEE)
private val BucketRim = Color(0xFF2E6F9C)
private val Water = Color(0xFF79B9DD)
private val WaterDeep = Color(0xFF4E95C2)
private val WaterLine = Color(0xCCFFFFFF)
private val Chitin = Color(0xFF202326)
private val Larva = Color(0xFF4A4232)
private val Arrow = Color(0xFF8A6A2E)

// The bucket, cut down the middle: the outside on the left and right, the inside wall between.
private const val RIM_Y = 128f
private const val BOTTOM_Y = 336f
private const val LEFT_TOP = 52f
private const val RIGHT_TOP = 318f
private const val LEFT_BOTTOM = 76f
private const val RIGHT_BOTTOM = 294f

private val Eggs = Offset(112f, 200f)
private val Larvae = listOf(Offset(168f, WATER_TOP), Offset(204f, WATER_TOP), Offset(236f, WATER_TOP))
private val Pupa = Offset(274f, WATER_TOP + 8f)
private val Adult = Offset(366f, 86f)

/**
 * Where each point of the dengue kit's life-cycle step is, 0..1 of the drawing: each marker sits next
 * to what it names, not on it, so the thing stays visible.
 */
val MosquitoCyclePoints: Map<String, Offset> =
    mapOf(
        "eggs" to Offset(28f, 196f),
        "larvae" to Offset(204f, 278f),
        "pupa" to Offset(282f, 286f),
        "adult" to Offset(372f, 140f),
        "water" to Offset(140f, 312f),
    ).mapValues { (_, p) -> Offset(p.x / Design.width, p.y / Design.height) }

/**
 * The life cycle of Aedes aegypti in a bucket left outside: eggs stuck to the inside wall just above
 * the water, larvae hanging from the surface, a pupa, and the adult flying off. Arrows close the
 * circle: the adult comes back to lay eggs on the wall.
 */
class MosquitoCyclePainter : Painter() {
    override val intrinsicSize: Size = Design

    override fun DrawScope.onDraw() {
        scale(size.width / Design.width, size.height / Design.height, pivot = Offset.Zero) {
            drawRect(Brush.verticalGradient(listOf(Sky, SkyLow)), Offset.Zero, Design)
            drawBucket()
            drawEggs()
            for (larva in Larvae) drawLarva(larva)
            drawPupa()
            drawAdult()
            drawCycleArrows()
        }
    }

    private fun bucketPath(
        topLeft: Float,
        topRight: Float,
        bottomLeft: Float,
        bottomRight: Float,
        top: Float,
    ) = Path().apply {
        moveTo(topLeft, top)
        lineTo(topRight, top)
        lineTo(bottomRight, BOTTOM_Y)
        lineTo(bottomLeft, BOTTOM_Y)
        close()
    }

    /** The cut bucket: plastic outside, its pale inside wall, and the still water with its line. */
    private fun DrawScope.drawBucket() {
        val outside = bucketPath(LEFT_TOP, RIGHT_TOP, LEFT_BOTTOM, RIGHT_BOTTOM, RIM_Y)
        drawPath(outside, BucketOut)
        val inside = bucketPath(LEFT_TOP + 12f, RIGHT_TOP - 12f, LEFT_BOTTOM + 10f, RIGHT_BOTTOM - 10f, RIM_Y + 6f)
        drawPath(inside, BucketIn)
        val t = (WATER_TOP - RIM_Y) / (BOTTOM_Y - RIM_Y)
        val waterLeft = LEFT_TOP + 12f + (LEFT_BOTTOM - LEFT_TOP - 2f) * t
        val waterRight = RIGHT_TOP - 12f - (RIGHT_TOP - RIGHT_BOTTOM - 2f) * t
        val water = bucketPath(waterLeft, waterRight, LEFT_BOTTOM + 10f, RIGHT_BOTTOM - 10f, WATER_TOP)
        drawPath(water, Brush.verticalGradient(listOf(Water, WaterDeep), startY = WATER_TOP, endY = BOTTOM_Y))
        drawLine(WaterLine, Offset(waterLeft, WATER_TOP), Offset(waterRight, WATER_TOP), THIN)
        drawPath(inside, SceneInk.Ink, style = Stroke(THIN))
        drawPath(outside, SceneInk.Ink, style = Stroke(INK))
        drawRoundRectRim()
    }

    private fun DrawScope.drawRoundRectRim() {
        drawLine(SceneInk.Ink, Offset(LEFT_TOP - 8f, RIM_Y), Offset(RIGHT_TOP + 8f, RIM_Y), INK + 8f, StrokeCap.Round)
        drawLine(BucketRim, Offset(LEFT_TOP - 8f, RIM_Y), Offset(RIGHT_TOP + 8f, RIM_Y), INK + 3f, StrokeCap.Round)
    }

    /** A strip of tiny black eggs glued to the wall, just above the water line. */
    private fun DrawScope.drawEggs() {
        for (row in 0..1) {
            for (i in 0..<9) {
                val at = Eggs + Offset(i * 9f - 40f + row * 4f, row * 8f)
                rotate(-20f, at) { drawOval(Chitin, at - Offset(3.5f, 2f), Size(7f, 4f)) }
            }
        }
    }

    /** A wriggler hanging head down, breathing through its tube at the surface. */
    private fun DrawScope.drawLarva(surface: Offset) {
        val body =
            Path().apply {
                moveTo(surface.x, surface.y)
                quadraticTo(surface.x + 7f, surface.y + 12f, surface.x + 2f, surface.y + 22f)
                quadraticTo(surface.x - 5f, surface.y + 32f, surface.x + 1f, surface.y + 42f)
            }
        drawPath(body, Larva, style = Stroke(5f, cap = StrokeCap.Round))
        drawCircle(Larva, 5f, surface + Offset(1f, 46f))
        for (k in 1..3) {
            val y = surface.y + k * 10f
            drawLine(Larva, Offset(surface.x - 5f, y), Offset(surface.x + 9f, y + 2f), 1.2f)
        }
    }

    /** The pupa: a dark comma floating just under the surface. */
    private fun DrawScope.drawPupa() {
        drawCircle(Chitin, 11f, Pupa)
        val tail =
            Path().apply {
                moveTo(Pupa.x + 4f, Pupa.y + 8f)
                quadraticTo(Pupa.x + 4f, Pupa.y + 30f, Pupa.x - 10f, Pupa.y + 30f)
            }
        drawPath(tail, Chitin, style = Stroke(6f, cap = StrokeCap.Round))
        drawLine(Chitin, Pupa + Offset(-4f, -10f), Pupa + Offset(-8f, -16f), 2f)
        drawLine(Chitin, Pupa + Offset(4f, -10f), Pupa + Offset(8f, -16f), 2f)
    }

    /** The adult flying off: black with white bands and rings, wings spread. */
    private fun DrawScope.drawAdult() {
        val wing = Color(0x88FFFFFF)
        for (angle in listOf(-35f, -60f)) {
            rotate(angle, Adult) {
                drawOval(wing, Adult - Offset(4f, 10f), Size(52f, 18f))
                drawOval(SceneInk.Ink, Adult - Offset(4f, 10f), Size(52f, 18f), style = Stroke(1.5f))
            }
        }
        for ((dx, dy) in listOf(-26f to 40f, 0f to 46f, 24f to 40f)) {
            val foot = Adult + Offset(dx, dy)
            drawLine(Chitin, Adult + Offset(0f, 6f), foot, 2f)
            drawCircle(Color.White, 1.8f, Adult + (foot - Adult) * 0.6f)
        }
        rotate(-12f, Adult) {
            drawOval(Chitin, Adult - Offset(44f, 7f), Size(42f, 14f))
            for (k in 1..3) {
                val x = Adult.x - 44f + k * 10f
                drawLine(Color.White, Offset(x, Adult.y - 5f), Offset(x, Adult.y + 5f), 2f)
            }
            drawCircle(Chitin, 10f, Adult)
            drawArc(
                Color.White,
                200f,
                140f,
                useCenter = false,
                Adult - Offset(6f, 6f),
                Size(12f, 12f),
                style = Stroke(1.8f),
            )
            drawCircle(Chitin, 6f, Adult + Offset(13f, 2f))
            drawLine(Chitin, Adult + Offset(17f, 3f), Adult + Offset(34f, 10f), 2f)
        }
    }

    /** Dashed arrows: pupa up to the adult, and the adult back down to the wall to lay eggs. */
    private fun DrawScope.drawCycleArrows() {
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
        val up =
            Path().apply {
                moveTo(Pupa.x + 14f, Pupa.y - 18f)
                quadraticTo(Pupa.x + 50f, Pupa.y - 60f, Adult.x - 12f, Adult.y + 46f)
            }
        val down =
            Path().apply {
                moveTo(Adult.x - 40f, Adult.y - 22f)
                quadraticTo(200f, 20f, Eggs.x - 24f, Eggs.y - 14f)
            }
        for ((path, tip) in listOf(up to Adult + Offset(-12f, 46f), down to Offset(Eggs.x - 24f, Eggs.y - 14f))) {
            drawPath(path, Arrow, style = Stroke(THIN + 0.5f, cap = StrokeCap.Round, pathEffect = dash))
            drawCircle(Arrow, 5f, tip)
        }
    }
}
