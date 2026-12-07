package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BreadboardGeometryTest {
    private val spans = BreadboardGeometry.Spans.values.toList()

    private fun middle(id: String) = BreadboardGeometry.middle(BreadboardGeometry.Spans.getValue(id))

    @Test
    fun partsFitOnlyWhereTheirLegsReach() {
        assertEquals(listOf("12-13"), BreadboardMoves.validSpans(PartKind.Led, spans).map { it.id })
        assertEquals(listOf("9-12"), BreadboardMoves.validSpans(PartKind.Resistor, spans).map { it.id })
        assertEquals(spans.size, BreadboardMoves.validSpans(PartKind.Jumper, spans).size, "a jumper reaches anywhere")
    }

    @Test
    fun validHolesAreTheEndsOfEverySpanAPartFits() {
        val led = BreadboardMoves.validHoles(PartKind.Led, spans)
        assertEquals(setOf(Hole.Row(3, 12), Hole.Row(3, 13)), led)
        val jumper = BreadboardMoves.validHoles(PartKind.Jumper, spans)
        assertTrue(jumper.containsAll(led), "valid holes show every possible place, not only the right one")
        assertTrue(Hole.Rail(7, SupplyRail.TopMinus) in jumper, "the short-circuit span is a possible place too")
    }

    @Test
    fun aLiftedPartSnapsOntoTheNearestSpanItFits() {
        assertEquals("9-12", BreadboardMoves.snapSpan(middle("9-12") + Offset(20f, 10f), PartKind.Resistor, spans)?.id)
        assertNull(
            BreadboardMoves.snapSpan(middle("9-12"), PartKind.Led, spans),
            "the LED's legs do not reach three rows",
        )
        assertNull(
            BreadboardMoves.snapSpan(BreadboardGeometry.traySlot(0), PartKind.Jumper, spans),
            "the tray is not the board",
        )
    }

    @Test
    fun theDraggedPartRidesAboveTheFingerAndLandsUnderIt() {
        val liftPx = SceneTouch.LIFT_DP * DENSITY
        val scale = 1.5f
        val finger = middle("12-13") + Offset(0f, liftPx / scale)
        val lifted = SceneTouch.lifted(finger, liftPx, scale)
        assertEquals(middle("12-13"), lifted, "the part is drawn exactly the lift above the finger")
        assertEquals(
            "12-13",
            BreadboardMoves.snapSpan(lifted, PartKind.Led, spans)?.id,
            "it lands where it is drawn, not under the finger",
        )
        assertTrue(
            liftPx / scale > BreadboardGeometry.rowY(9) - BreadboardGeometry.rowY(8),
            "the lift clears more than a row",
        )
    }

    @Test
    fun aTapNearAHolePicksTheSpanWithALegThere() {
        val radius = SceneTouch.TOUCH_TARGET_DP / 2
        val ledAnode = BreadboardGeometry.position(Hole.Row(3, 12))
        assertEquals("12-13", BreadboardMoves.spanForTap(ledAnode + Offset(8f, -6f), PartKind.Led, spans, radius)?.id)
        val rowNine = BreadboardGeometry.position(Hole.Row(1, 9))
        assertEquals("plus-9", BreadboardMoves.spanForTap(rowNine, PartKind.Jumper, spans, radius)?.id)
        assertNull(
            BreadboardMoves.spanForTap(BreadboardGeometry.position(Hole.Row(9, 15)), PartKind.Jumper, spans, radius),
            "no span has a leg there",
        )
        assertNull(
            BreadboardMoves.spanForTap(ledAnode, PartKind.Resistor, spans, radius),
            "a resistor cannot go on the LED's rows",
        )
    }

    @Test
    fun tappingAPlacedPartCyclesItsValidSpans() {
        assertEquals(
            "9-12",
            BreadboardMoves.nextSpan("jumper-red", "plus-9", spans)?.id,
            "a jumper reaches every span, in order",
        )
        assertEquals("plus-9", BreadboardMoves.nextSpan("jumper-red", "plus-minus", spans)?.id, "it wraps around")
        assertNull(BreadboardMoves.nextSpan("led", "12-13", spans), "the LED has a single valid place")
    }

    @Test
    fun placedPartsAndTrayPartsArePickedUp() {
        val placement = mapOf("resistor" to "9-12")
        val leg = BreadboardGeometry.position(BreadboardGeometry.Spans.getValue("9-12").from)
        assertEquals("resistor", BreadboardMoves.placedAt(leg + Offset(5f, 5f), placement))
        assertNull(BreadboardMoves.placedAt(Offset(300f, 300f), placement))
        assertEquals(
            "led",
            BreadboardMoves.trayPieceAt(
                BreadboardGeometry.traySlot(2),
                mapOf(
                    "led" to 2,
                    "resistor" to 1,
                ),
            ),
        )
    }

    @Test
    fun aPartOnAnOccupiedSpanSendsTheOtherBackToTheTray() {
        val placement = mapOf("jumper-red" to "plus-minus")
        assertEquals(
            mapOf("jumper-black" to "plus-minus"),
            BreadboardMoves.place(placement, "jumper-black", "plus-minus"),
        )
        assertEquals(
            mapOf("jumper-red" to "plus-9"),
            BreadboardMoves.place(placement, "jumper-red", "plus-9"),
            "moving a part frees its old span",
        )
    }

    @Test
    fun theBuildHalfIsWideAndTheUnusedHalfNarrower() {
        val left = BreadboardGeometry.columnX(1) - BreadboardGeometry.columnX(0)
        val right = BreadboardGeometry.columnX(6) - BreadboardGeometry.columnX(5)
        assertTrue(left > right, "columns a–e, where the circuit goes, are wider than f–j")
        for (row in BreadboardGeometry.FIRST_ROW..BreadboardGeometry.LAST_ROW) {
            for (column in 0..<BreadboardGeometry.COLUMNS) {
                assertTrue(BreadboardGeometry.Board.contains(BreadboardGeometry.position(Hole.Row(column, row))))
            }
        }
        val gaps =
            (BreadboardGeometry.FIRST_ROW..<BreadboardGeometry.LAST_ROW).map {
                BreadboardGeometry.rowY(it + 1) -
                    BreadboardGeometry.rowY(it)
            }
        assertTrue(gaps.all { abs(it - gaps.first()) < 0.01f })
        assertTrue(BreadboardGeometry.Tray.top > BreadboardGeometry.Board.bottom, "the tray sits under the board")
    }

    @Test
    fun onASmallPhoneTheTouchTargetCoversAHoleAndItsNeighbors() {
        val smallPhoneBench = 335f
        val scale = smallPhoneBench / BreadboardGeometry.DesignSize.width
        val reach = SceneTouch.TOUCH_TARGET_DP / scale
        val pitch = BreadboardGeometry.columnX(1) - BreadboardGeometry.columnX(0)
        assertTrue(reach >= pitch, "a 48 dp target spans at least one column pitch at 375 dp wide")
    }

    private companion object {
        const val DENSITY = 3f
    }
}
