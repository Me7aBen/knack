package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlugGeometryTest {
    private val empty = List<String?>(PlugGeometry.SLOTS) { null }

    @Test
    fun slotsRunLeftToRightInsideThePlug() {
        val xs = (0..<PlugGeometry.SLOTS).map(PlugGeometry::slotX)
        assertEquals(xs.sorted(), xs, "pin 1 is the leftmost slot")
        for (x in xs) {
            assertTrue(
                x - PlugGeometry.SLOT_HALF_WIDTH > PlugGeometry.Body.left &&
                    x + PlugGeometry.SLOT_HALF_WIDTH < PlugGeometry.Body.right,
            )
        }
        for (i in 1..<xs.size) {
            assertTrue(xs[i] - xs[i - 1] >= 2 * PlugGeometry.SLOT_HALF_WIDTH, "channels must not overlap")
        }
    }

    @Test
    fun aDropSnapsToTheNearestSlotWithinTheMagnet() {
        val slot3 = PlugGeometry.slotX(2)
        assertEquals(2, PlugGeometry.dropSlotAt(Offset(slot3 + 12f, 150f)))
        assertEquals(
            2,
            PlugGeometry.dropSlotAt(Offset(slot3, PlugGeometry.SLOT_BOTTOM + 30f)),
            "just below the plug still snaps",
        )
        assertNull(PlugGeometry.dropSlotAt(Offset(slot3, 500f)), "far below the plug stays loose")
        assertNull(
            PlugGeometry.dropSlotAt(Offset(PlugGeometry.slotX(7) + PlugGeometry.MAGNET + 5f, 150f)),
            "outside the magnet",
        )
    }

    @Test
    fun aTapReachesTheNearestSlotWithinAFinger() {
        val between = (PlugGeometry.slotX(2) + PlugGeometry.slotX(3)) / 2 + 2f
        assertEquals(3, PlugGeometry.dropSlotAt(Offset(between, 120f), SceneTouch.TOUCH_TARGET_DP))
        assertNull(
            PlugGeometry.dropSlotAt(Offset(PlugGeometry.slotX(0), 500f), SceneTouch.TOUCH_TARGET_DP),
            "far below the plug is not a slot",
        )
    }

    @Test
    fun loseTipsAreFoundByTouchAndDoNotOverlap() {
        val tips = (0..<PlugGeometry.SLOTS).associate { "w$it" to PlugGeometry.fanTip(it) }
        assertEquals("w3", PlugGeometry.tipAt(tips.getValue("w3") + Offset(10f, -10f), tips))
        assertNull(PlugGeometry.tipAt(Offset(195f, 100f), tips))
        val points = tips.values.toList()
        for (i in points.indices) {
            for (j in i + 1..<points.size) {
                assertTrue(
                    (points[i] - points[j]).getDistance() > PlugGeometry.TIP_TOUCH_RADIUS,
                    "tips $i and $j are too close",
                )
            }
        }
        for (point in points) assertTrue(point.y > PlugGeometry.Body.bottom, "loose tips wait below the plug")
    }

    @Test
    fun aSeatedWireIsPickedUpFromItsChannel() {
        val slots = empty.toMutableList().apply { this[4] = "blue" }
        assertEquals(4, PlugGeometry.seatedSlotAt(Offset(PlugGeometry.slotX(4), 120f), slots))
        assertNull(
            PlugGeometry.seatedSlotAt(Offset(PlugGeometry.slotX(3), 120f), slots),
            "an empty slot has nothing to pick up",
        )
    }

    @Test
    fun droppingOnAnOccupiedSlotSwapsOrSendsTheOtherWireBack() {
        val seated = PlugGeometry.place(PlugGeometry.place(empty, "a", 0), "b", 1)
        val swapped = PlugGeometry.place(seated, "a", 1)
        assertEquals(listOf("b", "a"), swapped.take(2), "moving a seated wire swaps the two")
        val fromFan = PlugGeometry.place(seated, "c", 0)
        assertEquals("c", fromFan[0])
        assertTrue("a" !in fromFan, "a wire from the fan sends the displaced one back to the fan")
        assertEquals(List(PlugGeometry.SLOTS) { null }, PlugGeometry.remove(PlugGeometry.place(empty, "a", 3), "a"))
    }

    @Test
    fun theHintPointsAtTheFirstSlotToFix() {
        val correct = T568B.ids
        assertEquals(0, PlugGeometry.nextSlotToFix(empty, correct))
        val partly = correct.take(3) + listOf("brown") + List(4) { null }
        assertEquals(3, PlugGeometry.nextSlotToFix(partly, correct))
        assertNull(PlugGeometry.nextSlotToFix(correct, correct))
    }

    @Test
    fun theDrawingFitsCenteredInAnyBench() {
        val (scale, offset) = PlugGeometry.fit(Size(780f, 1600f))
        assertEquals(2f, scale)
        assertTrue(abs(offset.y - 200f) < 0.01f && offset.x == 0f)
    }
}

class CrimperGeometryTest {
    @Test
    fun draggingTheKnobLeftSqueezesTheTool() {
        assertEquals(0f, CrimperGeometry.fraction(0f))
        assertEquals(0.5f, CrimperGeometry.fraction(-CrimperGeometry.TRAVEL / 2))
        assertEquals(1f, CrimperGeometry.fraction(-CrimperGeometry.TRAVEL * 2), "it cannot squeeze past closed")
        assertEquals(0f, CrimperGeometry.fraction(40f), "dragging right does not open it further")
    }

    @Test
    fun theKnobFollowsTheSqueezeAndCanBeGrabbedThere() {
        val half = CrimperGeometry.knobAt(0.5f)
        assertEquals(CrimperGeometry.KnobOpen.x - CrimperGeometry.TRAVEL / 2, half.x)
        assertTrue(CrimperGeometry.grabsKnob(half + Offset(10f, 10f), 0.5f))
        assertTrue(!CrimperGeometry.grabsKnob(CrimperGeometry.GaugeCenter, 0f), "the gauge is not the knob")
    }

    @Test
    fun theNeedleSweepsTheArcAndTheHandlesClose() {
        assertEquals(CrimperGeometry.ARC_START, CrimperGeometry.angleAt(0f))
        assertEquals(CrimperGeometry.ARC_END, CrimperGeometry.angleAt(1f))
        assertTrue(CrimperGeometry.handleTilt(0f) > CrimperGeometry.handleTilt(0.5f))
        assertEquals(0f, CrimperGeometry.handleTilt(1f))
    }
}
