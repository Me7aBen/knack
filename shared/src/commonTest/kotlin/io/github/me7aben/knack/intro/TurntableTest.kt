package io.github.me7aben.knack.intro

import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.ui.kit.readBundled
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TurntableTest {
    /** Four frames, a quarter turn each: "front" shows on frames 0, 1 and 3, "back" only on 2. */
    private val sample =
        """
        [
          {"frame": 1, "hotspots": {"front": {"x": 0.7, "y": 0.5, "visible": true},
                                    "back": {"x": 0.3, "y": 0.5, "visible": false}}},
          {"frame": 0, "hotspots": {"front": {"x": 0.5, "y": 0.25, "visible": true},
                                    "back": {"x": 0.5, "y": 0.25, "visible": false}}},
          {"frame": 2, "hotspots": {"front": {"x": 0.5, "y": 0.5, "visible": false},
                                    "back": {"x": 0.5, "y": 0.5, "visible": true}}},
          {"frame": 3, "camera": "unused", "hotspots": {"front": {"x": 0.3, "y": 0.5, "visible": true},
                                    "back": {"x": 0.7, "y": 0.5, "visible": false}}}
        ]
        """.trimIndent()

    private val table = assertNotNull(Turntable.parse(sample))

    @Test
    fun framesAreReadInOrderAndTheTurnWrapsAround() {
        assertEquals(listOf(0, 1, 2, 3), table.frames.map { it.frame })
        assertEquals(1, table.frameAt(5))
        assertEquals(3, table.frameAt(-1))
        assertEquals(FrameSpot(0.5f, 0.25f, true), table.spot(0, "front"))
        assertNull(table.spot(0, "back"), "a hidden point has no spot")
        assertNull(table.spot(0, "nowhere"))
    }

    @Test
    fun brokenDataIsNotATurntable() {
        assertNull(Turntable.parse("{ not json"))
        assertNull(Turntable.parse("""[{"frame": 0}]"""))
    }

    @Test
    fun aPointIsShownFromWhereItFacesTheLearnerTheShortWayRound() {
        assertEquals(0, table.bestView("front", from = 0), "already facing")
        assertEquals(4, table.bestView("front", from = 3), "forward to the front, not three frames back")
        assertEquals(2, table.bestView("back", from = 1))
        assertEquals(-2, table.bestView("back", from = -1))
        assertNull(table.bestView("nowhere", from = 0))
        assertEquals(-1, table.shortestTurn(0, 3))
        assertEquals(2, table.shortestTurn(1, 3))
    }

    @Test
    fun theFilePathsFollowTheModelsFolder() {
        assertEquals("files/models/multimeter/turntable_07.webp", Turntable.framePath("multimeter", 7))
        assertEquals("files/models/multimeter/turntable_hotspots.json", Turntable.spotsPath("multimeter"))
    }

    @Test
    fun everyBundledModelHasAFullTurnWithAllItsPoints() =
        runTest {
            IntroModels.hotspots.forEach { (model, ids) ->
                val bundled = assertNotNull(Turntable.parse(readBundled(Turntable.spotsPath(model)).decodeToString()))
                assertEquals(FRAMES, bundled.size, model)
                bundled.frames.forEach { frame ->
                    assertEquals(ids.toSet(), frame.hotspots.keys, "frame ${frame.frame}")
                }
                ids.forEach { id -> assertNotNull(bundled.bestView(id, 0), "$id shows somewhere") }
                assertTrue(
                    ids.all { bundled.spot(0, it) != null || it.startsWith("probe") },
                    "the front shows the controls",
                )
                repeat(FRAMES) { assertTrue(readBundled(Turntable.framePath(model, it)).isNotEmpty()) }
            }
        }

    private companion object {
        const val FRAMES = 36
    }
}
