package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.model.Zone
import io.github.me7aben.knack.ui.practice.StepItems
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** Loads the bundled breadboard package through PackageLoader. */
suspend fun loadBreadboard(): Procedure =
    when (val state = BundledKits.load(BundledKits.breadboard, ::readBundled)) {
        is KitState.Ready -> state.procedure
        is KitState.Broken -> fail("The breadboard kit does not load: ${state.errors}")
    }

class BreadboardKitTest {
    private fun Procedure.step(id: String) = steps.first { it.id == id }

    @Test
    fun loadsWithTheStepTypesItNeeds() =
        runTest {
            val types = loadBreadboard().steps.map { it::class }.toSet()
            val expectedTypes =
                listOf(
                    Step.Checklist::class,
                    Step.TapZone::class,
                    Step.SetValue::class,
                    Step.DragToTarget::class,
                    Step.TapSequence::class,
                )
            for (expected in expectedTypes) {
                assertTrue(expected in types, "missing ${expected.simpleName}")
            }
        }

    @Test
    fun speaksBothLanguagesAndHasNoImages() =
        runTest {
            for (step in loadBreadboard().steps) {
                assertNull(step.image, step.id)
                assertNotNull(step.instruction.es, "${step.id} has no Spanish instruction")
                assertNotNull(step.hint?.es, "${step.id} has no Spanish hint")
            }
        }

    @Test
    fun theResistorFollowsOhmsLaw() =
        runTest {
            val value = assertIs<Step.SetValue>(loadBreadboard().step("resistor-value"))
            val exact = (SUPPLY_VOLTS - LED_VOLTS) / CURRENT_AMPS
            assertTrue(
                exact in value.target - value.tolerance..value.target + value.tolerance,
                "$exact Ω must be accepted",
            )
            assertEquals(330.0, value.target, "the next standard value above 300 Ω")
            val current = (SUPPLY_VOLTS - LED_VOLTS) / (value.target + value.tolerance)
            assertTrue(
                current > MIN_VISIBLE_AMPS,
                "the highest accepted value still lights the LED (${current * 1000} mA)",
            )
        }

    @Test
    fun theBuildIsOneClosedLoopOnTheScene() =
        runTest {
            val build = assertIs<Step.DragToTarget>(loadBreadboard().step("build"))
            assertEquals(Scenes.BREADBOARD, build.scene)
            assertTrue(build.critical, "a jumper across the rails shorts the supply")
            assertTrue(
                build.targets.all { it.id in BreadboardGeometry.Spans },
                "every target is a span the scene draws",
            )
            for ((piece, target) in build.placement) {
                assertTrue(PartKind.of(piece).fits(BreadboardGeometry.Spans.getValue(target)), "$piece fits $target")
            }
            assertEquals(BuiltPlacement, build.placement, "the power-on scene draws this same build")
            val loop = listOf("plus-9", "9-12", "12-13", "13-minus").map(BreadboardGeometry.Spans::getValue)
            val start = assertIs<Hole.Rail>(loop.first().from)
            val end = assertIs<Hole.Rail>(loop.last().to)
            assertEquals(SupplyRail.TopPlus, start.rail, "the loop starts on the + rail")
            assertEquals(SupplyRail.TopMinus, end.rail, "the loop returns to the − rail of the same pair")
            assertTrue(
                start.rail in BreadboardGeometry.PoweredRails && end.rail in BreadboardGeometry.PoweredRails,
                "both ends are on rails the supply drives",
            )
            loop.zipWithNext().forEach { (a, b) ->
                assertEquals(a.to.rowOrNull(), b.from.rowOrNull(), "${a.id} ends where ${b.id} starts")
            }
        }

    @Test
    fun theShortCircuitJoinsPlusAndMinusOfThePoweredPair() =
        runTest {
            val build = assertIs<Step.DragToTarget>(loadBreadboard().step("build"))
            val short = BreadboardGeometry.Spans.getValue("plus-minus")
            val rails = listOf(short.from, short.to).map { assertIs<Hole.Rail>(it).rail }.toSet()
            assertEquals(BreadboardGeometry.PoweredRails, rails, "a jumper between the + and − the supply drives")
            assertTrue(
                "plus-minus" in
                    build.targets.map {
                        it.id
                    } &&
                    "plus-minus" !in build.placement.values,
                "the short is offered and never right",
            )
        }

    @Test
    fun theLedsAnodeFacesTheResistor() {
        val resistor = BreadboardGeometry.Spans.getValue("9-12")
        val led = BreadboardGeometry.Spans.getValue("12-13")
        assertEquals(
            resistor.to.rowOrNull(),
            led.from.rowOrNull(),
            "the LED's first leg (anode) shares the resistor's row",
        )
    }

    @Test
    fun zonesMatchTheDrawing() =
        runTest {
            val procedure = loadBreadboard()
            val power = assertIs<Step.TapZone>(procedure.step("power-on"))
            assertEquals(Scenes.BREADBOARD, power.scene)
            assertTrue(
                power.zones
                    .single {
                        it.id == "switch"
                    }.contains(BreadboardGeometry.Switch),
                "the switch zone covers the switch",
            )
            val trace = assertIs<Step.TapSequence>(procedure.step("trace-current"))
            val supplyPlus = BreadboardGeometry.position(Hole.Rail(2, SupplyRail.TopPlus))
            val blackReturn = BreadboardGeometry.position(BreadboardGeometry.Spans.getValue("13-minus").to)
            assertTrue(
                trace.zones
                    .single {
                        it.id == "plus-rail"
                    }.contains(supplyPlus),
                "+ is where the red supply wire meets the rail",
            )
            assertTrue(
                trace.zones
                    .single {
                        it.id == "minus-rail"
                    }.contains(blackReturn),
                "− is where the black jumper meets the top − rail",
            )
            assertTrue(
                trace.zones
                    .single {
                        it.id == "led"
                    }.contains(BreadboardGeometry.middle(BreadboardGeometry.Spans.getValue("12-13"))),
            )
            assertTrue(
                trace.zones
                    .single {
                        it.id == "resistor"
                    }.contains(BreadboardGeometry.middle(BreadboardGeometry.Spans.getValue("9-12"))),
            )
            assertNotNull(BundledKits.breadboard.stepArt(trace), "the trace step needs the board drawing")
            assertNotNull(
                BundledKits.breadboard.stepArt(procedure.step("find-anode")),
                "the anode step needs the LED drawing",
            )
        }

    private fun Hole.rowOrNull(): Int? = (this as? Hole.Row)?.row

    private fun Zone.contains(point: Offset): Boolean {
        val x = point.x / BreadboardGeometry.DesignSize.width
        val y = point.y / BreadboardGeometry.DesignSize.height
        return x in left..right && y in top..bottom
    }

    private companion object {
        const val SUPPLY_VOLTS = 5.0
        const val LED_VOLTS = 2.0
        const val CURRENT_AMPS = 0.010
        const val MIN_VISIBLE_AMPS = 0.005
        const val SMALL_PHONE_BENCH = 339f
        const val TOUCH_TARGET_DP = 48f
    }

    @Test
    fun traceTargetsAndBadgesNeverOverlapOnASmallPhone() =
        runTest {
            val trace = assertIs<Step.TapSequence>(loadBreadboard().step("trace-current"))
            val stops = assertNotNull(BundledKits.breadboard.traceStops(trace))
            assertEquals(trace.correctSequence, stops.map { it.zoneId }, "the legend follows the expected order")
            val scale = SMALL_PHONE_BENCH / BreadboardGeometry.DesignSize.width
            val touch = TOUCH_TARGET_DP / scale
            val zones = StepItems.tapZones(trace.zones)
            val targets = zones.map { it.toRect(BreadboardGeometry.DesignSize).atLeast(touch) }
            for ((i, a) in targets.withIndex()) {
                targets.drop(i + 1).forEach { b -> assertTrue(!a.overlaps(b), "tap targets overlap: $a and $b") }
            }
            val badges = stops.map { stop -> badgeRect(badgeCenter(zones.single { it.id == stop.zoneId }, stop)) }
            for ((i, a) in badges.withIndex()) {
                badges.drop(i + 1).forEach { b -> assertTrue(!a.overlaps(b), "badges overlap: $a and $b") }
            }
        }

    private fun Rect.atLeast(min: Float): Rect {
        val halfWidth = maxOf(width, min) / 2
        val halfHeight = maxOf(height, min) / 2
        return Rect(center.x - halfWidth, center.y - halfHeight, center.x + halfWidth, center.y + halfHeight)
    }
}
