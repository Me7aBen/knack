package io.github.me7aben.knack.desktop.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.kit.CrimperGeometry
import io.github.me7aben.knack.ui.kit.CrimperScene
import io.github.me7aben.knack.ui.kit.PlugGeometry
import io.github.me7aben.knack.ui.kit.Rj45PlugScene
import io.github.me7aben.knack.ui.kit.SceneTouch
import io.github.me7aben.knack.ui.kit.T568B
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Drags wires into the plug's slots and squeezes the crimper, by touch and with a mouse. */
@OptIn(ExperimentalTestApi::class)
class BenchScenesTest {
    /** The wires wait on the fan in this (reversed) order, so no wire starts next to its slot. */
    private val fan = T568B.items.reversed()
    private var slots: List<String?> = List(PlugGeometry.SLOTS) { null }

    private fun ComposeUiTest.plug() =
        setContent {
            KnackTheme {
                var state by remember { mutableStateOf(slots) }
                Rj45PlugScene(
                    fan,
                    slots = state,
                    onSlotsChange = {
                        state = it
                        slots = it
                    },
                    modifier = Modifier.fillMaxSize().testTag("plug"),
                )
            }
        }

    /** A point of the plug drawing (design units) on screen. */
    private fun TouchInjectionScope.onScreen(design: Offset): Offset {
        val (scale, offset) = PlugGeometry.fit(Size(width.toFloat(), height.toFloat()))
        return offset + design * scale
    }

    private fun ComposeUiTest.dragWire(
        from: Offset,
        to: Offset,
    ) {
        onNodeWithTag("plug").performTouchInput {
            down(onScreen(from))
            moveTo(onScreen((from + to) / 2f))
            moveTo(onScreen(to))
            up()
        }
        waitForIdle()
    }

    private fun tipOf(wire: String) = PlugGeometry.fanTip(fan.indexOfFirst { it.id == wire }, fan.size)

    private fun slotPoint(index: Int) =
        Offset(
            PlugGeometry.slotX(index),
            (PlugGeometry.SLOT_TOP + PlugGeometry.SLOT_BOTTOM) / 2,
        )

    @Test
    fun wiresDraggedIntoSlotsGiveTheOrderPinOneToEight() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            for ((pin, wire) in T568B.ids.withIndex()) dragWire(tipOf(wire), slotPoint(pin) + Offset(MISS, 0f))
            assertEquals(T568B.ids, slots, "a drop slightly off the slot still snaps into it")
        }

    @Test
    fun aSeatedWireSwapsWithAnotherOrComesOut() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            dragWire(tipOf("blue"), slotPoint(0))
            dragWire(tipOf("green"), slotPoint(1))
            dragWire(slotPoint(0), slotPoint(1))
            assertEquals(listOf("green", "blue"), slots.take(2), "moving a seated wire onto another swaps them")
            dragWire(slotPoint(1), tipOf("brown") + Offset(0f, 60f))
            assertNull(slots[1], "dropping a seated wire away from the plug takes it out")
        }

    @Test
    fun aWireCanBeTappedThenItsSlotTapped() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            onNodeWithTag("plug").performTouchInput { click(onScreen(tipOf("blue"))) }
            waitForIdle()
            onNodeWithTag("plug").performTouchInput { click(onScreen(slotPoint(3) + Offset(MISS, 0f))) }
            waitForIdle()
            assertEquals("blue", slots[3], "tap the wire, then near its slot")
        }

    @Test
    fun aDraggedWireRidesAboveTheFingerWithAGhostInItsSlot() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            dragWire(tipOf("white-orange"), slotPoint(0))
            onNodeWithTag("plug").performTouchInput {
                val lift = Offset(0f, SceneTouch.LIFT_DP.dp.toPx())
                down(onScreen(tipOf("orange")))
                moveTo(onScreen(slotPoint(1)) + lift)
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            ImageIO.write(
                onRoot().captureToImage().toAwtImage(),
                "png",
                File(
                    File("build/sandbox-captures").apply {
                        mkdirs()
                    },
                    "plug-drag-lifted-with-ghost.png",
                ),
            )
            onNodeWithTag("plug").performTouchInput { up() }
            waitForIdle()
            assertEquals("orange", slots[1], "the wire lands in the slot its ghost showed, not under the finger")
        }

    @Test
    fun aMouseDragWorksToo() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            onNodeWithTag("plug").performMouseInput {
                val (scale, offset) = PlugGeometry.fit(Size(width.toFloat(), height.toFloat()))
                moveTo(offset + tipOf("orange") * scale)
                press()
                moveTo(offset + slotPoint(1) * scale)
                release()
            }
            waitForIdle()
            assertEquals("orange", slots[1])
        }

    @Test
    fun aScreenReaderCanSeatTheNextWire() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            plug()
            val actions = onNodeWithTag("plug").fetchSemanticsNode().config[SemanticsActions.CustomActions]
            assertEquals(PlugGeometry.SLOTS, actions.size, "one action per pin for the next loose wire")
            actions[2].action()
            waitForIdle()
            assertEquals(fan.first().id, slots[2])
            val description = onNodeWithTag("plug").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
            assertTrue(description.single().contains(fan.first().label))
        }

    private fun ComposeUiTest.crimper(onRelease: (Float) -> Unit) =
        setContent {
            KnackTheme {
                CrimperScene(
                    window = 0.85f..1f,
                    onRelease = onRelease,
                    modifier = Modifier.fillMaxSize().testTag("crimper"),
                )
            }
        }

    private fun ComposeUiTest.squeeze(fraction: Float) =
        onNodeWithTag("crimper").performTouchInput {
            val (scale, offset) = CrimperGeometry.fit(Size(width.toFloat(), height.toFloat()))
            val knob = offset + CrimperGeometry.KnobOpen * scale
            down(knob)
            moveBy(Offset(-CrimperGeometry.TRAVEL * scale * fraction / 2, 0f))
            moveBy(Offset(-CrimperGeometry.TRAVEL * scale * fraction / 2, 0f))
            up()
        }

    @Test
    fun squeezingTheHandleReportsHowFarItWent() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val released = mutableListOf<Float>()
            crimper { released += it }
            squeeze(SQUEEZE)
            waitForIdle()
            assertEquals(1, released.size)
            assertTrue(abs(released.single() - SQUEEZE) < 0.01f, "released at ${released.single()}")
        }

    @Test
    fun aStrayTouchIsNotAnAnswer() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val released = mutableListOf<Float>()
            crimper { released += it }
            squeeze(0.005f)
            onNodeWithTag("crimper").performTouchInput { click(center - Offset(0f, height / 3f)) }
            waitForIdle()
            assertEquals(emptyList(), released)
        }

    @Test
    fun aScreenReaderSetsTheSqueeze() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val released = mutableListOf<Float>()
            crimper { released += it }
            onNodeWithTag("crimper").performSemanticsAction(SemanticsActions.SetProgress) { it(SQUEEZE) }
            waitForIdle()
            assertEquals(listOf(SQUEEZE), released)
        }

    private companion object {
        const val WIDTH = 390
        const val HEIGHT = 600
        const val MISS = 14f
        const val SQUEEZE = 0.9f
        const val SETTLE_MILLIS = 600L
    }
}
