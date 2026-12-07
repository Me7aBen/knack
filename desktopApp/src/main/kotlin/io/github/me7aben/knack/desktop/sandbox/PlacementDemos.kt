package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.interaction.DragPiece
import io.github.me7aben.knack.ui.interaction.DragToTarget
import io.github.me7aben.knack.ui.interaction.DropTarget
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.Swatch
import io.github.me7aben.knack.ui.interaction.TapZone

private val JointBins =
    listOf(DropTarget("good", "Good"), DropTarget("cold", "Cold joint"), DropTarget("bridge", "Bridge"))

private val Joints =
    listOf(
        DragPiece("a", "Shiny concave fillet") to "good",
        DragPiece("b", "Dull, grainy surface") to "cold",
        DragPiece("c", "Solder joins two pads") to "bridge",
        DragPiece("d", "Ball sitting on the pad") to "cold",
        DragPiece("e", "Smooth cone, pad wetted") to "good",
        DragPiece("f", "Thin strand between pins") to "bridge",
    )

/** Placing on a target that already holds a piece sends that piece back to the tray. */
private fun Map<String, String>.drop(
    pieceId: String,
    targetId: String?,
): Map<String, String> =
    if (targetId == null) this - pieceId else filterValues { it != targetId } + (pieceId to targetId)

@Composable
internal fun ClassifyDemo(modifier: Modifier = Modifier) {
    var placement by remember { mutableStateOf(emptyMap<String, String>()) }
    var marks by remember { mutableStateOf(emptyMap<String, Mark>()) }
    val expected = Joints.associate { (piece, bin) -> piece.id to bin }

    DemoCard("Drag to target · classify", "Drag each solder joint to its bin.", modifier) {
        DragToTarget(
            pieces = Joints.map { it.first },
            targets = JointBins,
            placement = placement,
            onDrop = { piece, bin ->
                placement = if (bin == null) placement - piece else placement + (piece to bin)
                marks = emptyMap()
            },
            marks = marks,
            modifier = Modifier.fillMaxWidth().testTag("classify"),
        )
        Button(
            onClick = {
                marks =
                    placement.mapValues { (piece, bin) -> if (expected[piece] == bin) Mark.Correct else Mark.Wrong }
            },
            modifier = Modifier.testTag("classify-check"),
        ) { Text("Check") }
        val right = placement.count { (piece, bin) -> expected[piece] == bin }
        Status("${placement.size} / ${Joints.size} sorted · $right right", "classify-status")
    }
}

private val Resistor = DragPiece("resistor", "Resistor", Swatch(Color(0xFFD9C08A), Color(0xFF7A4A21)))
private val Led = DragPiece("led", "LED", Swatch(Color(0xFFD6342C)))
private val Jumper = DragPiece("jumper", "Jumper", Swatch(Color(0xFF1F5FBF)))
private val Capacitor = DragPiece("capacitor", "Capacitor", Swatch(Color(0xFF2B3A67)))

private val BoardTargets =
    listOf(
        DropTarget("r1", "R1", TapZone("r1", 0.06f, 0.30f, 0.34f, 0.62f)),
        DropTarget("d1", "D1", TapZone("d1", 0.40f, 0.22f, 0.60f, 0.70f)),
        DropTarget("j1", "J1", TapZone("j1", 0.66f, 0.30f, 0.94f, 0.62f)),
    )
private val ExpectedOnBoard = mapOf("resistor" to "r1", "led" to "d1", "jumper" to "j1")

@Composable
internal fun PlaceDemo(modifier: Modifier = Modifier) {
    val board = remember { BoardPainter(BoardTargets.mapNotNull { it.zone }) }
    var placement by remember { mutableStateOf(emptyMap<String, String>()) }
    var marks by remember { mutableStateOf(emptyMap<String, Mark>()) }

    DemoCard("Drag to target · place", "Place the parts on their footprints. One part is not needed.", modifier) {
        DragToTarget(
            pieces = listOf(Resistor, Led, Jumper, Capacitor),
            targets = BoardTargets,
            placement = placement,
            onDrop = { piece, target ->
                placement = placement.drop(piece, target)
                marks = emptyMap()
            },
            image = board,
            marks = marks,
            modifier = Modifier.fillMaxWidth().testTag("place"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                marks =
                    placement.mapValues { (piece, target) ->
                        if (ExpectedOnBoard[piece] ==
                            target
                        ) {
                            Mark.Correct
                        } else {
                            Mark.Wrong
                        }
                    }
            }) { Text("Check") }
            OutlinedButton(onClick = {
                placement = emptyMap()
                marks = emptyMap()
            }) { Text("Reset") }
        }
        val right = placement.count { (piece, target) -> ExpectedOnBoard[piece] == target }
        Status("$right / ${ExpectedOnBoard.size} parts placed right", "place-status")
    }
}

private val DesignSize = Size(800f, 420f)
private val BoardGreen = Color(0xFF1F5E3B)
private val Silkscreen = Color(0xFFF1F3EE)
private val Copper = Color(0xFFC8963E)
private const val SILK_STROKE = 4f
private const val PAD_RADIUS = 12f
private const val TRACE_WIDTH = 10f
private const val BOARD_CORNER = 24f

/** A drawn circuit board: footprints for the [zones] (normalized), joined by copper traces. */
private class BoardPainter(
    private val zones: List<TapZone>,
) : Painter() {
    override val intrinsicSize: Size = DesignSize

    override fun DrawScope.onDraw() {
        scale(size.width / DesignSize.width, size.height / DesignSize.height, pivot = Offset.Zero) {
            drawRoundRect(BoardGreen, size = DesignSize, cornerRadius = CornerRadius(BOARD_CORNER))
            val rects = zones.map { it.toRect(DesignSize) }
            rects.zipWithNext().forEach { (a, b) ->
                drawLine(Copper, Offset(a.right, a.center.y), Offset(b.left, b.center.y), TRACE_WIDTH)
            }
            for (r in rects) {
                drawRect(Silkscreen, r.topLeft, r.size, style = Stroke(SILK_STROKE))
                drawCircle(Copper, PAD_RADIUS, Offset(r.left, r.center.y))
                drawCircle(Copper, PAD_RADIUS, Offset(r.right, r.center.y))
            }
        }
    }
}
