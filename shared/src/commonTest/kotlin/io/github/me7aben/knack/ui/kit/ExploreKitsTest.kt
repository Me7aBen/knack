package io.github.me7aben.knack.ui.kit

import androidx.compose.ui.geometry.Offset
import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.test.runTest
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The explore steps of the bundled kits open them, have their drawing, and their points sit where it puts them. */
class ExploreKitsTest {
    private suspend fun firstStep(kit: BundledKit) =
        assertIs<KitState.Ready>(BundledKits.load(kit, ::readBundled), "${kit.folder} must load")
            .procedure.steps
            .first()

    private suspend fun check(
        kit: BundledKit,
        drawn: Map<String, Offset>,
    ) {
        val step = assertIs<Step.Explore>(firstStep(kit), "${kit.folder} opens with an explore step")
        assertNotNull(kit.stepArt(step), "${step.id} needs its drawing")
        assertEquals(drawn.keys, step.points.map { it.id }.toSet())
        step.points.forEach { point ->
            val at = drawn.getValue(point.id)
            assertTrue(abs(point.x - at.x) < TOLERANCE && abs(point.y - at.y) < TOLERANCE, "${point.id} moved")
        }
    }

    @Test
    fun dengueOpensWithTheLifeCycle() = runTest { check(BundledKits.dengue, MosquitoCyclePoints) }

    @Test
    fun scamOpensWithTheFakeMessage() = runTest { check(BundledKits.scam, ScamSmsPoints) }

    @Test
    fun earthquakeOpensWithTheSafeZones() = runTest { check(BundledKits.earthquake, SafeHomePoints) }

    private companion object {
        const val TOLERANCE = 1e-3f
    }
}
