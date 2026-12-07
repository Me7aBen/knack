@file:Suppress("MagicNumber") // The phone is laid out in design units; the numbers are the drawing.

package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Design units: a phone showing one text message, with room on both sides for the markers.
private val Design = Size(440f, 380f)
private const val INK = 4f
private const val THIN = 2.5f

private val Desk = Color(0xFFE4E9EB)
private val Phone = Color(0xFF26292C)
private val Screen = Color(0xFFF1F3F5)
private val TopBar = Color(0xFFDDE2E6)
private val Avatar = Color(0xFFB7C0C7)
private val Bubble = Color(0xFFFFFFFF)
private val Line = Color(0xFFC4CBD1)
private val Urgent = Color(0xFFD64541)
private val Link = Color(0xFF2B6CD6)
private val Secret = Color(0xFFF2C14E)
private val Leader = Color(0xFF8A6A2E)

private val PhoneBox = Rect(130f, 10f, 310f, 372f)
private val ScreenBox = Rect(142f, 30f, 298f, 352f)
private val BubbleBox = Rect(152f, 96f, 290f, 300f)

// What each marker points at, and where the marker sits beside the phone.
private val SenderAt = Offset(200f, 62f)
private val UrgentAt = Offset(240f, 140f)
private val LinkAt = Offset(200f, 200f)
private val SecretAt = Offset(232f, 262f)
private val Markers =
    mapOf(
        "sender" to (Offset(80f, 62f) to SenderAt),
        "urgency" to (Offset(366f, 140f) to UrgentAt),
        "link" to (Offset(80f, 200f) to LinkAt),
        "asks" to (Offset(366f, 262f) to SecretAt),
    )

/** Where each point of the scam kit's fake-message step is, 0..1 of the drawing. */
val ScamSmsPoints: Map<String, Offset> =
    Markers.mapValues { (_, pair) -> Offset(pair.first.x / Design.width, pair.first.y / Design.height) }

/**
 * A fake text message, drawn without words so it reads in any language: an unknown sender, a red
 * clock (the hurry), a blue link and a field asking for a secret code. Dashed leaders run from each
 * part to the side, where the step puts its numbered markers.
 */
class ScamSmsPainter : Painter() {
    override val intrinsicSize: Size = Design

    override fun DrawScope.onDraw() {
        scale(size.width / Design.width, size.height / Design.height, pivot = Offset.Zero) {
            drawRect(Desk, Offset.Zero, Design)
            drawPhone()
            drawSender()
            drawBubble()
            drawLeaders()
        }
    }

    private fun DrawScope.drawPhone() {
        drawRoundRect(Phone, PhoneBox.topLeft, PhoneBox.size, CornerRadius(28f))
        drawRoundRect(SceneInk.Ink, PhoneBox.topLeft, PhoneBox.size, CornerRadius(28f), style = Stroke(INK))
        drawRoundRect(Screen, ScreenBox.topLeft, ScreenBox.size, CornerRadius(14f))
        drawRoundRect(Phone, Offset(PhoneBox.center.x - 26f, 16f), Size(52f, 10f), CornerRadius(5f))
    }

    /** The top bar: a grey avatar with a question mark, and a bare number instead of a name. */
    private fun DrawScope.drawSender() {
        drawRect(TopBar, Offset(ScreenBox.left, 40f), Size(ScreenBox.width, 46f))
        val avatar = Offset(ScreenBox.left + 24f, SenderAt.y)
        drawCircle(Avatar, 14f, avatar)
        drawArc(
            Color.White,
            200f,
            230f,
            useCenter = false,
            avatar - Offset(5f, 9f),
            Size(10f, 10f),
            style = Stroke(2.5f),
        )
        drawLine(Color.White, avatar + Offset(0f, 1f), avatar + Offset(0f, 4f), 2.5f)
        drawCircle(Color.White, 1.6f, avatar + Offset(0f, 8f))
        for (i in 0..<9) drawCircle(SceneInk.Ink, 2.6f, Offset(ScreenBox.left + 48f + i * 9f, SenderAt.y))
    }

    private fun DrawScope.drawBubble() {
        drawRoundRect(Bubble, BubbleBox.topLeft, BubbleBox.size, CornerRadius(14f))
        drawRoundRect(SceneInk.Ink, BubbleBox.topLeft, BubbleBox.size, CornerRadius(14f), style = Stroke(THIN))

        fun text(
            y: Float,
            width: Float,
            color: Color = Line,
        ) = drawLine(
            color,
            Offset(BubbleBox.left + 14f, y),
            Offset(BubbleBox.left + 14f + width, y),
            7f,
            StrokeCap.Round,
        )
        text(116f, 100f)
        drawClock(Offset(BubbleBox.left + 22f, UrgentAt.y))
        text(UrgentAt.y, 78f, Urgent)
        drawLine(
            Urgent,
            Offset(BubbleBox.left + 40f, UrgentAt.y + 6f),
            Offset(BubbleBox.left + 118f, UrgentAt.y + 6f),
            2f,
        )
        text(166f, 108f)
        text(LinkAt.y, 104f, Link)
        drawLine(Link, Offset(BubbleBox.left + 14f, LinkAt.y + 7f), Offset(BubbleBox.left + 118f, LinkAt.y + 7f), 2f)
        text(232f, 92f)
        drawSecretField()
    }

    /** A red alarm clock: the message says there is no time to think. */
    private fun DrawScope.drawClock(at: Offset) {
        drawCircle(Urgent, 10f, at)
        drawCircle(Color.White, 7f, at)
        drawLine(Urgent, at, at + Offset(0f, -5f), 2f)
        drawLine(Urgent, at, at + Offset(4f, 0f), 2f)
        drawLine(Urgent, at + Offset(-8f, -9f), at + Offset(-4f, -11f), 3f, StrokeCap.Round)
        drawLine(Urgent, at + Offset(8f, -9f), at + Offset(4f, -11f), 3f, StrokeCap.Round)
    }

    /** A box with a key and hidden digits: the message asks for a code or a password. */
    private fun DrawScope.drawSecretField() {
        val box = Rect(BubbleBox.left + 12f, SecretAt.y - 15f, BubbleBox.right - 12f, SecretAt.y + 15f)
        drawRoundRect(Secret, box.topLeft, box.size, CornerRadius(8f))
        drawRoundRect(SceneInk.Ink, box.topLeft, box.size, CornerRadius(8f), style = Stroke(THIN))
        val key = Offset(box.left + 16f, SecretAt.y)
        drawCircle(SceneInk.Ink, 6f, key, style = Stroke(2.5f))
        drawLine(SceneInk.Ink, key + Offset(6f, 0f), key + Offset(20f, 0f), 2.5f)
        drawLine(SceneInk.Ink, key + Offset(16f, 0f), key + Offset(16f, 5f), 2.5f)
        for (i in 0..<4) {
            val c = Offset(box.left + 54f + i * 16f, SecretAt.y)
            for (k in 0..<3) {
                val a = k * PI / 3
                drawLine(
                    SceneInk.Ink,
                    c + Offset((cos(a) * 5).toFloat(), (sin(a) * 5).toFloat()),
                    c - Offset((cos(a) * 5).toFloat(), (sin(a) * 5).toFloat()),
                    2f,
                )
            }
        }
    }

    private fun DrawScope.drawLeaders() {
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
        for ((marker, target) in Markers.values) {
            val start = marker + Offset(if (marker.x < target.x) 22f else -22f, 0f)
            drawLine(Leader, start, target, THIN, StrokeCap.Round, pathEffect = dash)
            drawCircle(Leader, 4f, target)
        }
    }
}
