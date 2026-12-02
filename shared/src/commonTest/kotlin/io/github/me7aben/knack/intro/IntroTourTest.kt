package io.github.me7aben.knack.intro

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntroTourTest {
    @Test
    fun thePracticeOpensOnceEveryPointWasSeen() {
        var tour = IntroTour(listOf("dial", "off", "socket_com"))
        assertEquals(0, tour.seenCount)
        assertTrue(tour.isNew("dial"))
        tour = tour.open("dial").open("off")
        assertEquals("off", tour.selected)
        assertFalse(tour.allSeen)
        tour = tour.open("dial")
        assertEquals(2, tour.seenCount, "opening a point again does not count twice")
        assertFalse(tour.isNew("dial"))
        tour = tour.open("socket_com")
        assertTrue(tour.allSeen)
        assertEquals(3, tour.numberOf("socket_com"))
    }

    @Test
    fun anUnknownPointChangesNothing() {
        val tour = IntroTour(listOf("dial"))
        assertEquals(tour, tour.open("knob"))
        assertNull(tour.selected)
        assertFalse(tour.isNew("knob"))
    }

    @Test
    fun theStageSaysWhichModelIsShowingUntilItsIntroCloses() {
        val stage = IntroStage()
        stage.show("multimeter")
        assertEquals("multimeter", stage.model.value)
        stage.hide("other")
        assertEquals("multimeter", stage.model.value, "only its own intro hides it")
        stage.hide("multimeter")
        assertNull(stage.model.value)
    }
}
