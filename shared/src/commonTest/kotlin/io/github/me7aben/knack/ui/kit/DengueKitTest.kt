package io.github.me7aben.knack.ui.kit

import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class DengueKitTest {
    private suspend fun load() =
        assertIs<KitState.Ready>(
            BundledKits.load(BundledKits.dengue, ::readBundled),
            "the dengue kit must load",
        ).procedure

    @Test
    fun opensWithTheMosquitoAndEndsWithTheWeeklyCheck() =
        runTest {
            val procedure = load()
            assertEquals("mosquito", assertNotNull(procedure.intro).model)
            assertIs<Step.Checklist>(procedure.steps.last())
            assertEquals(listOf("fever-at-home"), procedure.steps.filter { it.critical }.map { it.id })
        }

    @Test
    fun theHiddenBreedingSiteIsThePlateAndTheZonesMatchThePatio() =
        runTest {
            val step = load().steps.filterIsInstance<Step.TapZone>().single()
            assertNotNull(BundledKits.dengue.stepArt(step), "the step needs the patio drawing")
            assertEquals(setOf("saucer"), step.correctZoneIds)
            assertEquals(PatioZones.map { it.id }, step.zones.map { it.id })
            step.zones.zip(PatioZones).forEach { (zone, drawn) ->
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
}
