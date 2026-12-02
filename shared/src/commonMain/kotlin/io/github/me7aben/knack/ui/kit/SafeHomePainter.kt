@file:Suppress("MagicNumber") // The room is laid out in design units; the numbers are the drawing.

package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter

// Design units: a living room seen from the front.
private val Design = Size(440f, 330f)
private const val FLOOR_Y = 280f
private const val INK = 4f
private const val THIN = 2.5f

private val Wall = Color(0xFFEFE3C8)
private val WallLow = Color(0xFFE2D2AE)
private val Floor = Color(0xFFB98A5E)
private val Glass = Color(0xFFA9D4EA)
private val Frame = Color(0xFFF7F7F2)
private val Wood = Color(0xFF9B6B3D)
private val WoodDark = Color(0xFF7A522C)
private val Concrete = Color(0xFFB9BDBF)
private val ConcreteDark = Color(0xFF9CA1A4)
private val Door = Color(0xFF6E4A2B)
private val Exit = Color(0xFF2E9B57)
private val Books = listOf(Color(0xFFD64541), Color(0xFF3F8FC4), Color(0xFFE0A93A), Color(0xFF3E8E4A))

private val WindowBox = Rect(22f, 64f, 104f, 176f)
private val TableBox = Rect(120f, 206f, 250f, FLOOR_Y)
private val ColumnBox = Rect(266f, 0f, 304f, FLOOR_Y)
private val ShelfBox = Rect(318f, 104f, 372f, FLOOR_Y)
private val DoorBox = Rect(384f, 120f, 432f, FLOOR_Y)

/** Where each point of the earthquake kit's safe-zones step is, 0..1 of the drawing. */
val SafeHomePoints: Map<String, Offset> =
    mapOf(
        "column" to Offset(285f, 36f),
        "table" to Offset(185f, 252f),
        "window" to Offset(63f, 120f),
        "shelf" to Offset(345f, 58f),
        "exit" to Offset(408f, 58f),
    ).mapValues { (_, p) -> Offset(p.x / Design.width, p.y / Design.height) }

/**
 * A room to read with earthquake eyes: a concrete column (a safe zone beside it), a sturdy table to
 * get under, a window to keep away from, a tall shelf that can fall, and the way out.
 */
class SafeHomePainter : Painter() {
    override val intrinsicSize: Size = Design

    override fun DrawScope.onDraw() {
        scale(size.width / Design.width, size.height / Design.height, pivot = Offset.Zero) {
            drawRect(
                Brush.verticalGradient(listOf(Wall, WallLow), endY = FLOOR_Y),
                Offset.Zero,
                Size(Design.width, FLOOR_Y),
            )
            drawRect(Floor, Offset(0f, FLOOR_Y), Size(Design.width, Design.height - FLOOR_Y))
            drawLine(SceneInk.Ink, Offset(0f, FLOOR_Y), Offset(Design.width, FLOOR_Y), INK)
            drawWindow()
            drawTable()
            drawColumn()
            drawShelf()
            drawDoor()
        }
    }

    private fun DrawScope.outlined(
        color: Color,
        box: Rect,
        width: Float = INK,
    ) {
        drawRect(color, box.topLeft, box.size)
        drawRect(SceneInk.Ink, box.topLeft, box.size, style = Stroke(width))
    }

    /** A window with two panes and a glint on the glass. */
    private fun DrawScope.drawWindow() {
        outlined(Frame, WindowBox)
        val pane = WindowBox.width / 2 - 9f
        for (i in 0..1) {
            val left = WindowBox.left + 6f + i * (pane + 6f)
            val glass = Rect(left, WindowBox.top + 6f, left + pane, WindowBox.bottom - 6f)
            outlined(Glass, glass, THIN)
            drawLine(
                Color.White,
                Offset(glass.left + 8f, glass.top + 30f),
                Offset(glass.left + 24f, glass.top + 12f),
                THIN,
            )
        }
    }

    /** A solid wooden table on thick legs. */
    private fun DrawScope.drawTable() {
        val top = Rect(TableBox.left, TableBox.top, TableBox.right, TableBox.top + 14f)
        for (x in listOf(TableBox.left + 10f, TableBox.right - 24f)) {
            outlined(WoodDark, Rect(x, top.bottom, x + 14f, FLOOR_Y), THIN)
        }
        drawRoundRect(Wood, top.topLeft, top.size, CornerRadius(4f))
        drawRoundRect(SceneInk.Ink, top.topLeft, top.size, CornerRadius(4f), style = Stroke(INK))
    }

    /** A concrete column from floor to ceiling, with its formwork marks. */
    private fun DrawScope.drawColumn() {
        drawRect(
            Brush.horizontalGradient(listOf(ConcreteDark, Concrete, ConcreteDark), ColumnBox.left, ColumnBox.right),
            ColumnBox.topLeft,
            ColumnBox.size,
        )
        var y = 30f
        while (y < FLOOR_Y) {
            drawLine(ConcreteDark, Offset(ColumnBox.left, y), Offset(ColumnBox.right, y), 1.5f)
            y += 40f
        }
        drawRect(SceneInk.Ink, ColumnBox.topLeft, ColumnBox.size, style = Stroke(INK))
    }

    /** A tall shelf full of books, not fixed to the wall. */
    private fun DrawScope.drawShelf() {
        outlined(Wood, ShelfBox)
        val boards = 4
        val step = ShelfBox.height / boards
        for (b in 0 until boards) {
            val floor = ShelfBox.top + step * (b + 1)
            drawLine(SceneInk.Ink, Offset(ShelfBox.left, floor), Offset(ShelfBox.right, floor), THIN)
            for (k in 0 until 4) {
                val x = ShelfBox.left + 6f + k * 11f
                val tall = step - 10f - (k % 2) * 6f
                drawRect(Books[(b + k) % Books.size], Offset(x, floor - tall), Size(9f, tall))
            }
        }
        drawVase(Offset(ShelfBox.center.x, ShelfBox.top))
    }

    private fun DrawScope.drawVase(base: Offset) {
        val vase =
            Path().apply {
                moveTo(base.x - 8f, base.y)
                quadraticTo(base.x - 16f, base.y - 16f, base.x - 5f, base.y - 26f)
                lineTo(base.x + 5f, base.y - 26f)
                quadraticTo(base.x + 16f, base.y - 16f, base.x + 8f, base.y)
                close()
            }
        drawPath(vase, Books[1])
        drawPath(vase, SceneInk.Ink, style = Stroke(THIN))
    }

    /** The door out, kept clear, with a green exit sign above it. */
    private fun DrawScope.drawDoor() {
        outlined(Door, DoorBox)
        drawCircle(Color(0xFFE0A93A), 3.5f, Offset(DoorBox.left + 9f, DoorBox.center.y))
        val sign = Rect(DoorBox.left - 2f, DoorBox.top - 36f, DoorBox.right + 2f, DoorBox.top - 12f)
        drawRoundRect(Exit, sign.topLeft, sign.size, CornerRadius(4f))
        drawRoundRect(SceneInk.Ink, sign.topLeft, sign.size, CornerRadius(4f), style = Stroke(THIN))
        val mid = sign.center
        drawLine(Color.White, mid - Offset(14f, 0f), mid + Offset(12f, 0f), 3f, StrokeCap.Round)
        drawLine(Color.White, mid + Offset(12f, 0f), mid + Offset(4f, -6f), 3f, StrokeCap.Round)
        drawLine(Color.White, mid + Offset(12f, 0f), mid + Offset(4f, 6f), 3f, StrokeCap.Round)
    }
}
