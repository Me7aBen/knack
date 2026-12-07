package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.history.Attempt
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.intro.IntroShowing
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.flow.flowOf
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * A kit with an intro, opened from the phone's catalog: the model turns with a drag, each point opens
 * from the model or from the list, the practice unlocks once every point was seen and then starts.
 * An exam skips the intro. Screens go to `desktopApp/build/sandbox-captures/intro-*`.
 */
@OptIn(ExperimentalTestApi::class)
class IntroFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "intro-$name.png"))
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitForTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists(tag) }

    /** The practice (0) or exam (1) button of the intro kit's card. */
    private fun ComposeUiTest.kitButton(index: Int): SemanticsNodeInteraction {
        // The catalog only builds the cards on screen; the teacher's kit comes after the bundled ones.
        waitForTag("catalog-join")
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty()
        }
        onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag(KIT_TAG))
        waitForTag(KIT_TAG)
        return onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(KIT_TAG)))[index]
    }

    /** What the picture of the model says, e.g. "The model turned 40 degrees…". */
    private fun ComposeUiTest.modelView(): String =
        onNodeWithTag("intro-model")
            .fetchSemanticsNode()
            .config[SemanticsProperties.ContentDescription]
            .joinToString()

    private fun ComposeUiTest.openIntro() {
        setContent { App(history = NoAttempts, shelf = IntroShelf) }
        // The button's own action: on a phone the catalog's first touch may only close the buddy's thought.
        kitButton(0).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        waitForTag("intro-model")
        // The model swings once to show that it turns, and comes back to the front.
        mainClock.advanceTimeBy(HINT_MILLIS)
    }

    private fun ComposeUiTest.dragModel(fraction: Float) {
        onNodeWithTag("intro-model").performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(width * fraction / DRAG_STEPS, 0f)) }
            up()
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun inBothLanguages(block: (String) -> Unit) {
        val default = Locale.getDefault()
        try {
            for (code in listOf("en", "es")) {
                Locale.setDefault(Locale.forLanguageTag(code))
                block(code)
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun exploringEveryPointUnlocksThePractice() =
        inBothLanguages { language ->
            runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
                openIntro()
                assertEquals("multimeter", IntroShowing.model.value, "the platform hears which model is showing")
                val front = modelView()
                save("1-start-$language")
                onNodeWithTag("intro-start").assertIsNotEnabled()

                // A point on the model itself, seen from the front.
                onNodeWithTag("intro-spot-socket_com").performClick()
                assertTrue(
                    says(
                        if (language ==
                            "es"
                        ) {
                            "la punta negra va siempre aquí"
                        } else {
                            "black lead always"
                        },
                    ),
                )
                save("2-com-$language")

                dragModel(DRAG)
                assertNotEquals(front, modelView(), "a drag turns the model")
                save("3-turned-$language")

                // The rest from the list: the model turns back to show each one.
                POINTS.filter { it != "socket_com" }.forEach { onNodeWithTag("intro-point-$it").performClick() }
                onNodeWithTag("intro-start").assertIsEnabled()
                save("4-all-seen-$language")

                onNodeWithTag("intro-start").performClick()
                waitForTag("practice-prepare")
                assertNull(IntroShowing.model.value, "the intro is gone, and so is its model")
                save("5-practice-$language")
            }
        }

    @Test
    fun theIntroSitsBesideTheModelOnAWideScreen() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
            openIntro()
            onNodeWithTag("intro-point-display").performClick()
            onNodeWithTag("intro-point-dial").performClick()
            save("6-wide")
            val model = onNodeWithTag("intro-model").fetchSemanticsNode().boundsInRoot
            val card = onNodeWithTag("intro-card").fetchSemanticsNode().boundsInRoot
            assertTrue(card.left >= model.right, "the card is beside the model, not under it")
        }

    @Test
    fun anExamStartsWithoutTheIntro() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            setContent { App(history = NoAttempts, shelf = IntroShelf) }
            kitButton(1).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
            waitForTag("practice-prepare")
            assertFalse(exists("intro"))
        }

    @Test
    fun closingTheIntroGoesBackToTheCatalog() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            openIntro()
            onNodeWithTag("step-close").performClick()
            waitForTag("catalog-join")
            assertFalse(exists("intro"))
            assertNull(IntroShowing.model.value)
        }

    private fun ComposeUiTest.says(text: String): Boolean =
        onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()

    private object NoAttempts : AttemptHistory {
        override val attempts = flowOf(emptyList<Attempt>())

        override suspend fun save(
            record: ResultRecord,
            at: LocalStamp,
        ) = Unit
    }

    /** A teacher's kit with the multimeter intro and one step. */
    private object IntroShelf : KitShelf {
        private val json =
            checkNotNull(IntroFlowTest::class.java.getResource("/kits/multimeter-intro.json")).readText()

        override val kits = flowOf(listOf(SavedKit("multimeter-intro", json)))

        override suspend fun save(
            kit: SavedKit,
            atMillis: Long,
        ) = Unit
    }

    private companion object {
        const val KIT_TAG = "kit-multimeter-intro"
        val POINTS = listOf("display", "dial", "off", "socket_com", "socket_vohm", "socket_10a")
        const val PHONE_WIDTH = 412
        const val PHONE_HEIGHT = 915
        const val WIDE_WIDTH = 1280
        const val WIDE_HEIGHT = 800
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 1_200L
        const val HINT_MILLIS = 4_000L
        const val DRAG_STEPS = 12
        const val DRAG = 0.4f
    }
}
