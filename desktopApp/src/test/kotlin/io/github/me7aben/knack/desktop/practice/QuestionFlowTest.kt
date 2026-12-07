package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.geometry.Offset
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
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.Verdict
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.practice.PracticeScreen
import io.github.me7aben.knack.ui.practice.PracticeSession
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The three question controls inside the real practice screen, on a phone, in English and in
 * Spanish: cards swiped with the finger and with the buttons, lines drawn by dragging and by
 * tapping, and an answer picked. Each one is answered wrong first, to see its explanation, then
 * right. Screens go to `desktopApp/build/sandbox-captures/questions-*`.
 */
@OptIn(ExperimentalTestApi::class)
class QuestionFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }
    private var language = "en"

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "questions-$name-$language.png"))
    }

    private fun ComposeUiTest.show(session: PracticeSession) =
        setContent {
            KnackTheme {
                val feedback = rememberFeedback()
                PracticeScreen(
                    session = session,
                    kit = BundledKit("tests/questions", KitArt.Toolbox),
                    feedback = feedback,
                    muted = true,
                    onMuteChange = {},
                    onClose = {},
                    onFinished = {},
                )
            }
        }

    private fun session(
        vararg steps: String,
        mode: Mode = Mode.Practice,
    ) = PracticeSession(QuestionKit.procedure(steps.toList()), mode, { 0L })

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    /** Whether the feedback panel (or anything on screen) says [text]. */
    private fun ComposeUiTest.says(text: String): Boolean {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists("feedback-continue") }
        return onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty()
    }

    private fun ComposeUiTest.next() {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists("feedback-continue") }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        onNodeWithTag("feedback-continue").performClick()
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    /** Swipes the top card with the finger, [fraction] of the stack's width to the right (negative: left). */
    private fun ComposeUiTest.swipeCard(
        fraction: Float,
        lift: Boolean = true,
    ) {
        onNodeWithTag("swipe-card").performTouchInput {
            down(center)
            repeat(DRAG_STEPS) { moveBy(Offset(width * fraction / DRAG_STEPS, 4f)) }
            if (lift) up()
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    /** Drags a line from the left item [left] to the right item [right], on the whole screen. */
    private fun ComposeUiTest.drawLine(
        left: String,
        right: String,
    ) {
        val from = onNodeWithTag("match-left-$left").getBoundsInRoot()
        val to = onNodeWithTag("match-right-$right").getBoundsInRoot()
        onRoot().performTouchInput {
            val start = Offset(((from.left + from.right) / 2).toPx(), ((from.top + from.bottom) / 2).toPx())
            val end = Offset(((to.left + to.right) / 2).toPx(), ((to.top + to.bottom) / 2).toPx())
            down(start)
            repeat(DRAG_STEPS) { moveTo(start + (end - start) * ((it + 1f) / DRAG_STEPS)) }
            up()
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun inBothLanguages(block: () -> Unit) {
        val default = Locale.getDefault()
        try {
            for (code in listOf("en", "es")) {
                language = code
                Locale.setDefault(Locale.forLanguageTag(code))
                block()
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun cardsAreSwipedIntoPilesAndAWrongOneIsExplained() =
        inBothLanguages {
            runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
                val session = session("swipe")
                show(session)
                save("1-swipe-start")
                swipeCard(-SWIPE, lift = false)
                save("2-swipe-dragging")
                onNodeWithTag("swipe-card").performTouchInput { up() }
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                assertEquals(mapOf("wet-hands" to "danger"), session.placed(), "the first card was dragged left")
                onNodeWithTag("step-check").assertIsNotEnabled()
                swipeCard(-SWIPE)
                onNodeWithTag("swipe-left").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("3-swipe-three-sorted")
                onNodeWithTag("swipe-right").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                onNodeWithTag("swipe-done").assertExists()
                save("4-swipe-sorted")
                onNodeWithTag("step-check").assertIsEnabled().performClick()
                assertEquals(Verdict.Wrong, session.state.lastVerdict)
                assertTrue(says(QuestionKit.explain("power-off", language)))
                save("5-swipe-wrong")
                next()
                // Back to the stack, then onto the other pile.
                onNodeWithTag("swipe-sorted-power-off").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                swipeCard(SWIPE)
                onNodeWithTag("step-check").performClick()
                assertEquals(Verdict.Correct, session.state.lastVerdict)
                save("6-swipe-right")
            }
        }

    @Test
    fun linesAreDrawnByDraggingOrTappingAndCrossedOnesMarked() =
        inBothLanguages {
            runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
                val session = session("match")
                show(session)
                save("7-match-start")
                drawLine("crimper", "seat-plug")
                onNodeWithTag("match-left-tester").performClick()
                onNodeWithTag("match-right-remove-jacket").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                drawLine("stripper", "check-pins")
                assertEquals(3, session.placed().size, "three lines: ${session.placed()}")
                save("8-match-lines")
                onNodeWithTag("step-check").performClick()
                assertEquals(Verdict.Wrong, session.state.lastVerdict)
                save("9-match-wrong")
                next()
                save("10-match-marked")
                drawLine("tester", "check-pins")
                drawLine("stripper", "remove-jacket")
                onNodeWithTag("step-check").performClick()
                assertEquals(Verdict.Correct, session.state.lastVerdict)
            }
        }

    @Test
    fun aWrongAnswerSaysWhyAndTheRightOneMovesOn() =
        inBothLanguages {
            runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
                val session = session("choose")
                show(session)
                onNodeWithTag("step-check").assertIsNotEnabled()
                onNodeWithTag("answer-bigger").performClick()
                save("11-choose-picked")
                onNodeWithTag("step-check").performClick()
                assertTrue(says(QuestionKit.explain("bigger", language)))
                save("12-choose-wrong")
                next()
                onNodeWithTag("answer-same").performClick()
                onNodeWithTag("step-check").performClick()
                assertEquals(Verdict.Correct, session.state.lastVerdict)
                save("13-choose-right")
            }
        }

    @Test
    fun anExamSavesEachQuestionWithoutSayingIfItWasRight() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            val session = session("choose", "swipe", mode = Mode.Exam)
            show(session)
            onNodeWithTag("answer-wire").performClick()
            onNodeWithTag("step-check").performClick()
            waitUntil(timeoutMillis = TIMEOUT_MILLIS) { exists("feedback-continue") }
            onNodeWithTag("answer-wire").assertExists()
            next()
            onNodeWithTag("step-swipe").assertExists()
            assertEquals(1, session.state.results.size)
            assertFalse(
                session.state.results
                    .single()
                    .passed,
            )
        }

    @Test
    fun theMatchOnAWideScreenStaysInTheStepColumn() =
        runDesktopComposeUiTest(width = WIDE_WIDTH, height = WIDE_HEIGHT) {
            language = "wide"
            show(session("match"))
            drawLine("crimper", "seat-plug")
            val bench = onNodeWithTag("step-match").getBoundsInRoot()
            assertTrue(bench.right - bench.left <= STEP_COLUMN, "the match is ${bench.right - bench.left} wide")
            save("14-match")
        }

    private fun PracticeSession.placed(): Map<String, String> =
        (displayedDraft as io.github.me7aben.knack.ui.practice.Draft.Placed).pieceToTarget

    private companion object {
        const val WIDTH = 412
        const val HEIGHT = 915
        const val WIDE_WIDTH = 1280
        const val WIDE_HEIGHT = 800
        val STEP_COLUMN =
            androidx.compose.ui.unit
                .Dp(760f)
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 800L
        const val DRAG_STEPS = 10
        const val SWIPE = 0.5f
    }
}
