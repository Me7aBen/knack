package io.github.me7aben.knack.ui.kit

import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** Reads a file under `composeResources`, the way this test target can. */
expect suspend fun readBundled(path: String): ByteArray

/** Loads the bundled RJ45 package through PackageLoader. */
suspend fun loadRj45(): Procedure =
    when (val state = BundledKits.load(BundledKits.rj45, ::readBundled)) {
        is KitState.Ready -> state.procedure
        is KitState.Broken -> fail("The RJ45 kit does not load: ${state.errors}")
    }

class Rj45KitTest {
    @Test
    fun loadsAndUsesTheMainInteractions() =
        runTest {
            val procedure = loadRj45()
            val types = procedure.steps.map { it::class }.toSet()
            val expectedTypes =
                listOf(
                    Step.Order::class,
                    Step.TapZone::class,
                    Step.Hold::class,
                    Step.Checklist::class,
                    Step.SetValue::class,
                )
            for (expected in expectedTypes) {
                assertTrue(expected in types, "missing ${expected.simpleName}")
            }
        }

    @Test
    fun hasNoImagesAndSpeaksBothLanguages() =
        runTest {
            val procedure = loadRj45()
            for (step in procedure.steps) {
                assertEquals(null, step.image, step.id)
                assertNotNull(step.instruction.es, "${step.id} has no Spanish instruction")
                assertNotNull(step.hint?.es, "${step.id} has no Spanish hint")
            }
        }

    @Test
    fun wiresFollowT568B() =
        runTest {
            val order = loadRj45().steps.filterIsInstance<Step.Order>().single()
            assertEquals(T568B.ids, order.correctOrder)
            assertTrue(order.items.map { it.id } != order.correctOrder, "the tiles must start shuffled")
            for (item in order.items) assertNotNull(T568B.swatchFor(item.id), "no color for ${item.id}")
        }

    @Test
    fun inspectionZonesMatchThePlugDrawing() =
        runTest {
            val step = loadRj45().steps.filterIsInstance<Step.TapZone>().single()
            assertNotNull(BundledKits.rj45.stepArt(step), "the inspection step needs the plug drawing")
            assertEquals(setOf("end${SHORT_WIRE_INDEX + 1}"), step.correctZoneIds, "the short wire is the answer")
            assertEquals(InspectionZones.map { it.id }, step.zones.map { it.id })
            step.zones.zip(InspectionZones).forEach { (zone, drawn) ->
                val edges =
                    listOf(
                        zone.left to drawn.left,
                        zone.top to drawn.top,
                        zone.right to drawn.right,
                        zone.bottom to drawn.bottom,
                    )
                for ((a, b) in edges) {
                    assertTrue(abs(a - b) < 1e-3f, "${zone.id}: $a vs $b")
                }
            }
        }

    @Test
    fun crimpingIsTheCriticalStep() =
        runTest {
            val critical = loadRj45().steps.filter { it.critical }
            assertIs<Step.Hold>(critical.single())
        }

    @Test
    fun orderingAndCrimpingHappenOnTheirScenes() =
        runTest {
            val steps = loadRj45().steps.associateBy { it.id }
            assertEquals(Scenes.RJ45_PLUG, assertIs<Step.Order>(steps["t568b-order"]).scene)
            assertEquals(Scenes.CRIMPER, assertIs<Step.Hold>(steps["crimp"]).scene)
        }
}

class BrokenKitTest {
    @Test
    fun aBrokenPackageIsReportedInsteadOfThrown() =
        runTest {
            val state = BundledKits.load(BundledKits.rj45) { """{"schemaVersion": 9, "id": "x"}""".encodeToByteArray() }
            val broken = assertIs<KitState.Broken>(state)
            assertTrue(broken.errors.isNotEmpty())
        }

    @Test
    fun anInvalidProcedureListsEveryProblem() =
        runTest {
            val json =
                """
                {"schemaVersion": 2, "id": "x", "title": {"en": "X"}, "summary": {"en": "X"}, "steps": [
                  {"type": "checklist", "id": "a", "instruction": {"en": "A"}, "items": []},
                  {"type": "hold", "id": "b", "instruction": {"en": "B"}, "fillMillis": 0, "windowStart": 0.5, "windowEnd": 0.6}
                ]}
                """.trimIndent()
            val broken = assertIs<KitState.Broken>(BundledKits.load(BundledKits.rj45) { json.encodeToByteArray() })
            assertEquals(listOf(null, "a", "b"), broken.errors.map { it.stepId })
        }
}
