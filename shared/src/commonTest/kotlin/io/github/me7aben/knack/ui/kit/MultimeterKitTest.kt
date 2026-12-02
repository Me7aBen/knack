package io.github.me7aben.knack.ui.kit

import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MultimeterKitTest {
    @Test
    fun loadsWithItsIntroAndTheQuestionSteps() =
        runTest {
            val state = BundledKits.load(BundledKits.multimeter, ::readBundled)
            val procedure = assertIs<KitState.Ready>(state, "the multimeter kit must load: $state").procedure
            assertNotNull(procedure.intro, "the kit opens with the 3D model")
            val scenes =
                procedure.steps
                    .filterIsInstance<Step.DragToTarget>()
                    .mapNotNull { it.scene }
                    .toSet()
            assertEquals(setOf(Scenes.SWIPE, Scenes.MATCH), scenes)
            assertTrue(procedure.steps.any { it is Step.Choose }, "it has a choose question")
        }

    @Test
    fun everyBundledKitLoads() =
        runTest {
            BundledKits.all.forEach { kit ->
                assertIs<KitState.Ready>(BundledKits.load(kit, ::readBundled), "${kit.id} must load")
            }
        }
}
