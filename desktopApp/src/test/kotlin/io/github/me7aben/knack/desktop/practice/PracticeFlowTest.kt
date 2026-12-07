package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.model.ValidationError
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.CrimperGeometry
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.kit.PlugGeometry
import io.github.me7aben.knack.ui.nav.KitNotices
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Clicks through the whole flow in the real app: catalog → practice or exam → result → back. */
@OptIn(ExperimentalTestApi::class)
class PracticeFlowTest {
    private val kit = "kit-rj45-t568b"
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    /** Saves the screen as it is now, for reviewing the flow without running the app. */
    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists(tag) }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** The Practice (first) or Exam (second) button of the RJ45 card. */
    private fun ComposeUiTest.kitButton(index: Int): SemanticsNodeInteraction =
        onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag(kit)))[index]

    private fun ComposeUiTest.titleText(): String =
        onNodeWithTag("step-title").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()

    private fun ComposeUiTest.checkEveryItem() {
        val items = onAllNodes(isToggleable())
        repeat(items.fetchSemanticsNodes().size) { items[it].performClick() }
    }

    /** Taps the panel's only button (Continue, or Retry after a mistake). */
    private fun ComposeUiTest.next() {
        waitForTag("feedback-continue")
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        onNodeWithTag("feedback-continue").performClick()
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun ComposeUiTest.check() = onNodeWithTag("step-check").performClick()

    /** Slides the cutter of the ruler step on screen to [millimeters]. */
    private fun ComposeUiTest.cutAt(millimeters: Float) {
        waitForTag("step-ruler")
        onNodeWithTag("step-ruler").performSemanticsAction(SemanticsActions.SetProgress) { it(millimeters) }
    }

    private fun ComposeUiTest.onStep(
        id: String,
        capture: String? = null,
    ) {
        waitForTag("practice-$id")
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        capture?.let { save(it) }
    }

    /** Taps the bent contact (pin 6) on the plug drawing. */
    private fun ComposeUiTest.tapShortWire() =
        onNodeWithTag("step-image").performTouchInput { click(percentOffset(END6_X, END6_Y)) }

    /** Drags the wire waiting at each fan position into the slot with the same index. */
    private fun ComposeUiTest.seatEveryWire() =
        repeat(PlugGeometry.SLOTS) { i ->
            onNodeWithTag("step-plug").performTouchInput {
                val (scale, offset) = PlugGeometry.fit(Size(width.toFloat(), height.toFloat()))
                val slot = Offset(PlugGeometry.slotX(i), (PlugGeometry.SLOT_TOP + PlugGeometry.SLOT_BOTTOM) / 2)
                down(offset + PlugGeometry.fanTip(i) * scale)
                moveTo(offset + slot * scale)
                up()
            }
            waitForIdle()
        }

    /** Drags the crimper's knob [fraction] of the way and lets go. */
    private fun ComposeUiTest.squeeze(fraction: Float) =
        onNodeWithTag("step-crimper").performTouchInput {
            val (scale, offset) = CrimperGeometry.fit(Size(width.toFloat(), height.toFloat()))
            down(offset + CrimperGeometry.KnobOpen * scale)
            moveBy(Offset(-CrimperGeometry.TRAVEL * scale * fraction / 2, 0f))
            moveBy(Offset(-CrimperGeometry.TRAVEL * scale * fraction / 2, 0f))
            up()
        }

    @Test
    fun afterACriticalErrorTheButtonPracticesThatStepAlone() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(EXAM).performSemanticsAction(SemanticsActions.OnClick)
            onStep("gather")
            check()
            next()
            onStep("strip-jacket")
            check()
            next()
            onStep("t568b-order")
            seatEveryWire()
            next()
            onStep("trim-wires")
            check()
            next()
            onStep("inspect-plug")
            tapShortWire()
            next()
            onStep("crimp")
            squeeze(EARLY_RELEASE)
            next()
            onStep("verify")
            check()
            next()
            waitForTag("result")
            onNodeWithTag("result-again").performClick()

            // Only the crimp, in practice mode: the drill does not start the kit over.
            onStep("crimp", "flow-14-drill-crimp.png")
            onNodeWithTag("practice-gather").assertDoesNotExist()
            onNodeWithTag("step-hint").assertExists()
        }

    @Test
    fun examFromCatalogToResultAndBack() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            save("flow-01-catalog.png")
            kitButton(EXAM).performSemanticsAction(SemanticsActions.OnClick)

            onStep("gather", "flow-02-exam-gather.png")
            onNodeWithTag("step-hint").assertDoesNotExist()
            check()
            next()
            cutAt(STRIP_MM)
            onStep("strip-jacket", "flow-03-exam-strip.png")
            check()
            next()
            onStep("t568b-order", "flow-04-exam-order.png")
            seatEveryWire()
            next()
            cutAt(TRIM_MM)
            onStep("trim-wires", "flow-05-exam-trim.png")
            check()
            next()
            onStep("inspect-plug", "flow-06-exam-inspect.png")
            tapShortWire()
            next()
            onStep("crimp", "flow-07-exam-crimp.png")
            squeeze(CRIMP_FRACTION)
            next()
            onStep("verify", "flow-08-exam-verify.png")
            check()
            next()

            waitForTag("result")
            save("flow-09-result.png")
            onNodeWithTag("result-tag").assertIsDisplayed()
            onNodeWithTag("result-step-7").assertExists()
            onNodeWithTag("result-again").performClick()
            onStep("gather")
            onNodeWithTag("step-close").performClick()
            waitForTag(kit)

            // Back home, the buddy cheers the day that now counts for the streak.
            waitForTag("catalog-thought")
            save("flow-12-catalog-streak.png")

            // The finished exam was saved: today counts for the streak and the kit has a best grade.
            onNodeWithTag("nav-Progress").performClick()
            waitUntil(timeoutMillis = TIMEOUT_MILLIS) { streak() != "0" }
            onAllNodes(hasAnyAncestor(hasTestTag("progress-rj45-t568b")) and hasText("—")).assertCountEquals(0)
            save("flow-13-progress-after-exam.png")
        }

    private fun ComposeUiTest.streak(): String =
        onNodeWithTag("progress-streak").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()

    @Test
    fun practiceShowsTheHintAndStaysOnAWrongStep() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(PRACTICE).performSemanticsAction(SemanticsActions.OnClick)

            onStep("gather")
            val instruction = titleText()
            onNodeWithTag("step-hint").performClick()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("step-hint").assertIsNotEnabled()
            save("flow-10-practice-hint.png")
            check()
            waitForTag("feedback-mistake")
            save("flow-11-practice-mistake.png")
            assertEquals(instruction, titleText(), "the step stays as it was behind the panel")
            next()
            onStep("gather")
            onNodeWithTag("feedback-panel").assertDoesNotExist()

            onNodeWithTag("step-close").performClick()
            waitForTag(kit)
        }

    @Test
    fun theBuddysMessageFloatsWithoutMovingTheFooter() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(PRACTICE).performSemanticsAction(SemanticsActions.OnClick)
            onStep("gather")
            val footer = listOf("step-check", "step-hint", "step-buddy")

            fun bounds() = footer.map { onNodeWithTag(it).fetchSemanticsNode().boundsInRoot }
            val before = bounds()
            onNodeWithTag("step-hint").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("buddy-speech").assertIsDisplayed()
            assertEquals(before, bounds(), "Check, Hint and the buddy keep their size and place while the buddy speaks")
            save("speech-01-hint-bubble-left-of-buddy.png")
            val bubble = onNodeWithTag("buddy-speech").fetchSemanticsNode().boundsInRoot
            assertTrue(bubble.bottom <= before[0].top, "the bubble never covers Check")
            assertTrue(bubble.bottom <= before[2].top, "nor the buddy")
            mainClock.advanceTimeBy(SPEECH_GONE_MILLIS)
            onNodeWithTag("buddy-speech").assertDoesNotExist()
            assertEquals(before, bounds(), "nothing moves when the bubble goes away")
            // The closed message leaves a small "…" bubble by the buddy: it can be heard again.
            onNodeWithTag("buddy-say-again").assertIsDisplayed()
            save("speech-02-say-again-badge.png")
            onNodeWithTag("buddy-say-again").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("buddy-speech").assertIsDisplayed()
            onNodeWithTag("buddy-say-again").assertDoesNotExist()
            mainClock.advanceTimeBy(SPEECH_GONE_MILLIS)
            onNodeWithTag("step-buddy").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("buddy-speech").performClick()
            mainClock.advanceTimeBy(SPEECH_GONE_MILLIS)
            onNodeWithTag("buddy-speech").assertIsDisplayed()
            assertEquals(before, bounds(), "a pinned bubble still moves nothing")
            onNodeWithTag("buddy-speech-close").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("buddy-speech").assertDoesNotExist()
            onNodeWithTag("step-buddy").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("step-title").performClick()
            mainClock.advanceTimeBy(SPEECH_SHOWN_MILLIS)
            onNodeWithTag("buddy-speech").assertDoesNotExist()
        }

    @Test
    fun onlyContinueMovesOnAfterARightAnswer() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(PRACTICE).performSemanticsAction(SemanticsActions.OnClick)
            onStep("gather")
            checkEveryItem()
            check()
            waitForTag("feedback-correct")
            save("panel-01-correct.png")
            mainClock.advanceTimeBy(WAIT_MILLIS)
            onNodeWithTag("practice-gather").assertExists()
            onNodeWithTag("feedback-panel").assertIsDisplayed()
            next()
            onStep("strip-jacket")
            onNodeWithTag("feedback-panel").assertDoesNotExist()
        }

    @Test
    fun anExamPanelNeverRevealsRightOrWrong() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            kitButton(EXAM).performSemanticsAction(SemanticsActions.OnClick)
            onStep("gather")
            check()
            waitForTag("feedback-neutral")
            save("panel-02-exam-saved.png")
            listOf(
                "feedback-correct",
                "feedback-mistake",
                "feedback-critical",
            ).forEach { onNodeWithTag(it).assertDoesNotExist() }
            next()
            onStep("strip-jacket")
            check()
            waitForTag("feedback-neutral")
            listOf(
                "feedback-correct",
                "feedback-mistake",
                "feedback-critical",
            ).forEach { onNodeWithTag(it).assertDoesNotExist() }
        }

    @Test
    fun theGradeScaleIsASetting() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitForTag(kit)
            onNodeWithTag("nav-Settings").performClick()
            onNodeWithTag("settings-grade-scale").assertIsDisplayed()
            save("flow-12-settings-grade-scale.png")
        }

    @Test
    fun aBrokenKitShowsItsErrors() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val broken =
                KitState.Broken(
                    BundledKits.rj45,
                    listOf(ValidationError("crimp", "fillMillis must be positive")),
                )
            setContent {
                KnackTheme {
                    CatalogScreen(emptyList(), {}, {}, {}, notice = { KitNotices(listOf(broken)) })
                }
            }
            onNodeWithTag("kit-broken").assertIsDisplayed()
            save("flow-13-kit-broken.png")
        }

    private companion object {
        const val WIDTH = 420
        const val HEIGHT = 900
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 800L
        const val WAIT_MILLIS = 5_000L
        const val SPEECH_SHOWN_MILLIS = 600L
        const val SPEECH_GONE_MILLIS = 13_000L
        const val PRACTICE = 0
        const val EXAM = 1
        const val CRIMP_FRACTION = 0.9f
        const val END6_X = 0.65f
        const val END6_Y = 0.08f
        const val STRIP_MM = 25f
        const val TRIM_MM = 13f
        const val EARLY_RELEASE = 0.3f
    }
}
