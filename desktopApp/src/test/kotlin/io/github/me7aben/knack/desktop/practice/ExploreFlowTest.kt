package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.practice.PracticeScreen
import io.github.me7aben.knack.ui.practice.PracticeSession
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.runBlocking
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The explore step of each kit that opens with one, inside the real practice screen on a phone:
 * the button waits for every point, the open point is explained, the markers stay put while the
 * card changes, and moving on shows no verdict panel. Screens go to `desktopApp/build/sandbox-captures/explore-*`.
 */
@OptIn(ExperimentalTestApi::class)
class ExploreFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.explore(kit: BundledKit) {
        val procedure = runBlocking { (BundledKits.load(kit) as KitState.Ready).procedure }
        val step = procedure.steps.first() as Step.Explore
        val session = PracticeSession(procedure, Mode.Practice, { 0L })
        setContent {
            KnackTheme {
                PracticeScreen(
                    session = session,
                    kit = kit,
                    feedback = rememberFeedback(),
                    muted = true,
                    onMuteChange = {},
                    onClose = {},
                    onFinished = {},
                )
            }
        }
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists("explore-drawing") }
        onNodeWithTag("step-check").assertIsNotEnabled()
        val first = onNodeWithTag("explore-point-${step.points.first().id}").getBoundsInRoot()
        step.points.forEach { point ->
            onNodeWithTag("explore-point-${point.id}").performClick()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            assertTrue(exists("explore-explain"), "${point.id} opens its explanation")
            assertTrue(
                listOf("en", "es").any { language ->
                    onAllNodes(hasText(point.explain.forLanguage(language))).fetchSemanticsNodes().isNotEmpty()
                },
                "${point.id} shows its own text",
            )
        }
        // A long explanation must not shrink the drawing: the markers are where they were.
        assertEquals(first, onNodeWithTag("explore-point-${step.points.first().id}").getBoundsInRoot())
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "explore-${step.id}.png"))
        onNodeWithTag("step-check").assertIsEnabled().performClick()
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        assertEquals(procedure.steps[1].id, session.step?.id, "the practice moves on")
        assertTrue(!exists("feedback-continue"), "exploring shows no verdict")
    }

    @Test
    fun theScamKitOpensWithTheFakeMessage() = runDesktopComposeUiTest(WIDTH, HEIGHT) { explore(BundledKits.scam) }

    @Test
    fun theDengueKitOpensWithTheLifeCycle() = runDesktopComposeUiTest(WIDTH, HEIGHT) { explore(BundledKits.dengue) }

    @Test
    fun theEarthquakeKitOpensWithTheSafeZones() =
        runDesktopComposeUiTest(WIDTH, HEIGHT) { explore(BundledKits.earthquake) }

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 915
        const val SETTLE_MILLIS = 800L
        const val TIMEOUT_MILLIS = 10_000L
    }
}
