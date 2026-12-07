@file:Suppress("MagicNumber") // Each drawing is laid out in fractions of its card; the numbers are the drawing.

package io.github.me7aben.knack.ui.catalog

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.InkWidth

// --- Kit drawings: thick ink outline over flat fills, like every object on the bench. ---

internal fun DrawScope.drawConnectorArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.1f
    val h = size.height * 0.62f
    val left = center.x - w / 2
    val top = size.height * 0.12f
    val corner = CornerRadius(10.dp.toPx())
    drawRoundRect(bench.plastic, Offset(left, top), Size(w, h), corner)
    val pin = w / 11
    val wires =
        listOf(
            Color(0xFFF2A65A),
            Color(0xFFE8711A),
            Color(0xFF7FC48A),
            Color(0xFF1F5FBF),
            Color(0xFF8DB3E8),
            Color(0xFF2E8B4A),
            Color(0xFFC99A6B),
            Color(0xFF7A4A21),
        )
    for ((i, color) in wires.withIndex()) {
        val x = left + pin * (1.5f + i)
        drawRect(bench.contact, Offset(x - pin * 0.35f, top + h * 0.08f), Size(pin * 0.7f, h * 0.22f))
        drawRect(color, Offset(x - pin * 0.3f, top + h * 0.34f), Size(pin * 0.6f, h * 0.6f))
    }
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
    val cable = Size(w * 0.36f, size.height * 0.24f)
    val cableTop = Offset(center.x - cable.width / 2, top + h - ink)
    drawRoundRect(Color(0xFF3A4246), cableTop, cable, CornerRadius(4.dp.toPx()))
    drawRoundRect(bench.ink, cableTop, cable, CornerRadius(4.dp.toPx()), style = Stroke(ink))
}

/** A small breadboard with a resistor and a lit red LED. */
internal fun DrawScope.drawBreadboardArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.2f
    val h = size.height * 0.7f
    val left = center.x - w / 2
    val top = size.height * 0.14f
    val corner = CornerRadius(8.dp.toPx())
    drawRoundRect(Color(0xFFF7F4EC), Offset(left, top), Size(w, h), corner)
    drawLine(
        Color(0xFFD9534F),
        Offset(left + w * 0.08f, top + h * 0.12f),
        Offset(left + w * 0.92f, top + h * 0.12f),
        ink,
    )
    drawLine(
        Color(0xFF3B6FD9),
        Offset(left + w * 0.08f, top + h * 0.88f),
        Offset(left + w * 0.92f, top + h * 0.88f),
        ink,
    )
    val dot = w / 40
    for (row in 0..<4) {
        for (col in 0..<9) {
            drawCircle(
                Color(0xFF2B3035),
                dot,
                Offset(left + w * (0.12f + col * 0.095f), top + h * (0.3f + row * 0.14f)),
            )
        }
    }
    val resistorTop = Offset(left + w * 0.3f, top + h * 0.28f)
    drawRoundRect(Color(0xFFE8D3A6), resistorTop, Size(w * 0.09f, h * 0.4f), CornerRadius(4.dp.toPx()))
    drawRect(Color(0xFFE8711A), resistorTop + Offset(0f, h * 0.08f), Size(w * 0.09f, h * 0.05f))
    drawRect(Color(0xFF7A4A21), resistorTop + Offset(0f, h * 0.2f), Size(w * 0.09f, h * 0.05f))
    drawRoundRect(
        bench.ink,
        resistorTop,
        Size(w * 0.09f, h * 0.4f),
        CornerRadius(4.dp.toPx()),
        style =
            Stroke(
                ink * 0.7f,
            ),
    )
    val led = Offset(left + w * 0.62f, top + h * 0.5f)
    drawCircle(Color(0x66FF8A80), h * 0.34f, led)
    drawCircle(Color(0xFFFF5A4F), h * 0.16f, led)
    drawCircle(bench.ink, h * 0.16f, led, style = Stroke(ink * 0.8f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
}

internal fun DrawScope.drawToolboxArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val w = size.minDimension * 1.3f
    val h = size.height * 0.5f
    val left = center.x - w / 2
    val top = size.height * 0.38f
    val handle = Size(w * 0.4f, h * 0.5f)
    drawRoundRect(
        bench.ink,
        Offset(center.x - handle.width / 2, top - handle.height * 0.8f),
        handle,
        CornerRadius(6.dp.toPx()),
        style = Stroke(ink * 2),
    )
    drawRoundRect(Color(0xFFC62828), Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()))
    drawRect(Color(0xFF9E1F1F), Offset(left, top + h * 0.35f), Size(w, h * 0.12f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), CornerRadius(8.dp.toPx()), style = Stroke(ink))
    drawRoundRect(
        bench.contact,
        Offset(center.x - w * 0.08f, top + h * 0.28f),
        Size(w * 0.16f, h * 0.26f),
        CornerRadius(3f),
    )
}

/** A digital multimeter with its two leads. */
internal fun DrawScope.drawMultimeterArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val h = size.height * 0.84f
    val w = h * 0.62f
    val left = center.x - w * 0.9f
    val top = size.height * 0.08f
    val corner = CornerRadius(8.dp.toPx())
    drawRoundRect(Color(0xFFF2B33D), Offset(left, top), Size(w, h), corner)
    drawRoundRect(
        Color(0xFF2B3A55),
        Offset(left + w * 0.14f, top + h * 0.1f),
        Size(w * 0.72f, h * 0.26f),
        CornerRadius(3.dp.toPx()),
    )
    drawRect(Color(0xFFB8E6C9), Offset(left + w * 0.24f, top + h * 0.17f), Size(w * 0.52f, h * 0.12f))
    val dial = Offset(left + w / 2, top + h * 0.6f)
    drawCircle(Color(0xFF3A4246), w * 0.22f, dial)
    drawLine(bench.paper, dial, dial + Offset(w * 0.12f, -w * 0.12f), ink)
    drawCircle(bench.ink, w * 0.22f, dial, style = Stroke(ink * 0.8f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
    val jacks = top + h * 0.9f
    drawLine(Color(0xFFD32F2F), Offset(left + w * 0.7f, jacks), Offset(left + w * 1.7f, top + h * 0.35f), ink * 1.3f)
    drawLine(Color(0xFF2B3035), Offset(left + w * 0.3f, jacks), Offset(left + w * 1.9f, top + h * 0.75f), ink * 1.3f)
}

/** A solar panel under the sun. */
internal fun DrawScope.drawSolarArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val h = size.height * 0.58f
    val w = h * 1.7f
    val left = center.x - w * 0.62f
    val top = size.height * 0.34f
    val sun = Offset(left + w * 1.05f, size.height * 0.24f)
    drawCircle(Color(0xFFF2B33D), size.height * 0.15f, sun)
    drawCircle(bench.ink, size.height * 0.15f, sun, style = Stroke(ink * 0.8f))
    drawRoundRect(Color(0xFF2E4C8C), Offset(left, top), Size(w, h), CornerRadius(4.dp.toPx()))
    for (i in 1..<4) {
        val x = left + w * i / 4
        drawLine(Color(0xFF8FB2EE), Offset(x, top), Offset(x, top + h), ink * 0.5f)
    }
    drawLine(Color(0xFF8FB2EE), Offset(left, top + h / 2), Offset(left + w, top + h / 2), ink * 0.5f)
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), CornerRadius(4.dp.toPx()), style = Stroke(ink))
}

/** A bicycle wheel with its valve. */
internal fun DrawScope.drawWheelArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val r = size.height * 0.44f
    val hub = Offset(center.x, size.height / 2)
    drawCircle(Color(0xFF2B3035), r, hub)
    drawCircle(Color(0xFFE8EEF0), r * 0.78f, hub)
    for (i in 0..<8) {
        val a = i * kotlin.math.PI.toFloat() / 4
        drawLine(Color(0xFF8A95B3), hub, hub + Offset(kotlin.math.cos(a), kotlin.math.sin(a)) * (r * 0.78f), ink * 0.4f)
    }
    drawCircle(bench.ink, r * 0.12f, hub)
    drawCircle(bench.ink, r, hub, style = Stroke(ink))
    drawCircle(bench.ink, r * 0.78f, hub, style = Stroke(ink * 0.6f))
    drawRect(bench.contact, Offset(hub.x - r * 0.06f, hub.y + r * 0.62f), Size(r * 0.12f, r * 0.2f))
}

/** An Aedes aegypti mosquito seen from the side: black body, white bands and ringed legs. */
internal fun DrawScope.drawMosquitoArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val s = size.height
    val body = Offset(center.x - s * 0.1f, s * 0.48f)
    val black = Color(0xFF202326)
    // Legs first, so the body sits on them: long, thin, with white rings.
    val legs = listOf(-0.42f to 0.42f, -0.12f to 0.46f, 0.18f to 0.44f)
    for ((dx, dy) in legs) {
        val knee = body + Offset(dx * s * 0.55f, -s * 0.12f)
        val foot = body + Offset(dx * s, dy * s)
        drawLine(black, body, knee, ink * 0.8f)
        drawLine(black, knee, foot, ink * 0.8f)
        for (k in 1..3) {
            val p = knee + (foot - knee) * (k / 4f)
            drawCircle(Color.White, ink * 0.7f, p)
        }
    }
    // Abdomen with white bands, thorax, head with the proboscis.
    val abdomen = Size(s * 0.62f, s * 0.2f)
    val abdomenTop = Offset(body.x - abdomen.width, body.y - abdomen.height / 2)
    drawOval(black, abdomenTop, abdomen)
    for (k in 1..4) {
        val x = abdomenTop.x + abdomen.width * k / 5f
        drawLine(Color.White, Offset(x, abdomenTop.y + ink), Offset(x, abdomenTop.y + abdomen.height - ink), ink * 0.9f)
    }
    drawOval(bench.ink, abdomenTop, abdomen, style = Stroke(ink * 0.6f))
    drawCircle(black, s * 0.14f, body)
    drawArc(
        Color.White,
        200f,
        140f,
        useCenter = false,
        body - Offset(s * 0.08f, s * 0.08f),
        Size(s * 0.16f, s * 0.16f),
        style =
            Stroke(
                ink * 0.7f,
            ),
    )
    val head = body + Offset(s * 0.17f, s * 0.02f)
    drawCircle(Color(0xFF7A2E25), s * 0.07f, head)
    drawLine(black, head, head + Offset(s * 0.26f, s * 0.14f), ink * 0.7f)
    // A translucent wing.
    drawOval(Color(0x88DDE6EE), Offset(body.x - s * 0.5f, body.y - s * 0.26f), Size(s * 0.5f, s * 0.14f))
}

/** An emergency backpack, ready by the door: earthquake preparedness. */
internal fun DrawScope.drawBackpackArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val h = size.height * 0.82f
    val w = h * 0.72f
    val left = center.x - w / 2
    val top = size.height * 0.1f
    val corner = CornerRadius(w * 0.22f)
    val orange = Color(0xFFE8711A)
    drawRoundRect(orange, Offset(left, top), Size(w, h), corner)
    drawRoundRect(
        Color(0xFFC75C10),
        Offset(left + w * 0.16f, top + h * 0.5f),
        Size(w * 0.68f, h * 0.36f),
        CornerRadius(
            w * 0.1f,
        ),
    )
    // A white cross: the first-aid kit inside.
    val c = Offset(center.x, top + h * 0.68f)
    drawRect(Color.White, Offset(c.x - w * 0.05f, c.y - w * 0.15f), Size(w * 0.1f, w * 0.3f))
    drawRect(Color.White, Offset(c.x - w * 0.15f, c.y - w * 0.05f), Size(w * 0.3f, w * 0.1f))
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
    drawArc(
        bench.ink,
        180f,
        180f,
        useCenter = false,
        Offset(center.x - w * 0.22f, top - h * 0.1f),
        Size(w * 0.44f, h * 0.24f),
        style = Stroke(ink),
    )
}

/** A phone with a suspicious message and a warning sign: spotting digital scams. */
internal fun DrawScope.drawScamPhoneArt(bench: BenchColors) {
    val ink = InkWidth.toPx()
    val h = size.height * 0.86f
    val w = h * 0.52f
    val left = center.x - w * 0.8f
    val top = size.height * 0.07f
    val corner = CornerRadius(w * 0.16f)
    drawRoundRect(Color(0xFF2B3035), Offset(left, top), Size(w, h), corner)
    drawRoundRect(
        Color(0xFFE8EEF0),
        Offset(left + w * 0.08f, top + h * 0.08f),
        Size(w * 0.84f, h * 0.8f),
        CornerRadius(
            w * 0.06f,
        ),
    )
    // A message bubble with a link line.
    drawRoundRect(
        Color(0xFFB8E6C9),
        Offset(left + w * 0.14f, top + h * 0.2f),
        Size(w * 0.7f, h * 0.24f),
        CornerRadius(
            w * 0.08f,
        ),
    )
    drawLine(
        Color(0xFF1F5FBF),
        Offset(left + w * 0.22f, top + h * 0.36f),
        Offset(left + w * 0.72f, top + h * 0.36f),
        ink * 0.8f,
    )
    drawRoundRect(bench.ink, Offset(left, top), Size(w, h), corner, style = Stroke(ink))
    // The warning triangle beside it.
    val t = Offset(left + w * 1.45f, top + h * 0.55f)
    val r = h * 0.26f
    val tri =
        androidx.compose.ui.graphics.Path().apply {
            moveTo(t.x, t.y - r)
            lineTo(t.x + r * 0.95f, t.y + r * 0.6f)
            lineTo(t.x - r * 0.95f, t.y + r * 0.6f)
            close()
        }
    drawPath(tri, Color(0xFFF2B33D))
    drawPath(tri, bench.ink, style = Stroke(ink))
    drawLine(bench.ink, Offset(t.x, t.y - r * 0.45f), Offset(t.x, t.y + r * 0.1f), ink * 1.2f)
    drawCircle(bench.ink, ink * 0.8f, Offset(t.x, t.y + r * 0.35f))
}

/** A tiny QR-like square: the sign for "scan or type the teacher's code". */
internal fun DrawScope.drawQRGlyph(color: Color) {
    val s = size.minDimension
    val cell = s / 7
    val stroke = Stroke(cell * 0.9f)
    for (corner in listOf(Offset(0f, 0f), Offset(cell * 4, 0f), Offset(0f, cell * 4))) {
        drawRect(color, corner + Offset(cell * 0.45f, cell * 0.45f), Size(cell * 2.1f, cell * 2.1f), style = stroke)
    }
    drawRect(color, Offset(cell * 4.5f, cell * 4.5f), Size(cell * 2, cell * 2))
}
