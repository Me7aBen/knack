package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.App
import io.github.me7aben.knack.ui.kit.BreadboardGeometry
import io.github.me7aben.knack.ui.kit.SceneTouch
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** Completes the breadboard kit in the real app, every step answered right, up to the lit LED and the result. */
@OptIn(ExperimentalTestApi::class)
class BreadboardFlowTest {
    private val kit = "kit-breadboard-led"
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.onStep(
        id: String,
        capture: String,
    ) {
        waitUntil(
            timeoutMillis = TIMEOUT_MILLIS,
        ) { onAllNodes(hasTestTag("practice-$id")).fetchSemanticsNodes().isNotEmpty() }
        save(capture)
    }

    /** Taps the panel's only button (Continue, or Retry after a mistake). */
    private fun ComposeUiTest.next() {
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
            onAllNodes(hasTestTag("feedback-continue")).fetchSemanticsNodes().isNotEmpty()
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        onNodeWithTag("feedback-continue").performClick()
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private fun ComposeUiTest.checkEverything() {
        val items = onAllNodes(isToggleable())
        repeat(items.fetchSemanticsNodes().size) { items[it].performClick() }
        onNodeWithTag("step-check").performClick()
    }

    /** Taps the step image at a point given in fractions of the image. */
    private fun ComposeUiTest.tapImage(
        x: Float,
        y: Float,
    ) = onNodeWithTag("step-image").performTouchInput { click(percentOffset(x, y)) }

    /**
     * Drags the part in tray slot [slot] so that, drawn above the finger, it lands on [target]: the
     * finger ends one lift below the span.
     */
    private fun ComposeUiTest.placePart(
        slot: Int,
        target: String,
    ) {
        onNodeWithTag("step-breadboard").performTouchInput {
            val (scale, offset) = BreadboardGeometry.fit(Size(width.toFloat(), height.toFloat()))
            val lift = Offset(0f, SceneTouch.LIFT_DP.dp.toPx())
            val aim = offset + BreadboardGeometry.middle(BreadboardGeometry.Spans.getValue(target)) * scale + lift
            val start = offset + BreadboardGeometry.traySlot(slot) * scale
            down(start)
            moveTo((start + aim) / 2f)
            moveTo(aim)
            up()
        }
        waitForIdle()
    }

    /** A point of the breadboard drawing (design units) on screen. */
    private fun TouchInjectionScope.onBoard(design: Offset): Offset {
        val (scale, offset) = BreadboardGeometry.fit(Size(width.toFloat(), height.toFloat()))
        return offset + design * scale
    }

    /** Tap-to-place: taps the part in tray slot [slot], then a leg hole of [target]. */
    private fun ComposeUiTest.tapPart(
        slot: Int,
        target: String,
    ) {
        onNodeWithTag("step-breadboard").performTouchInput { click(onBoard(BreadboardGeometry.traySlot(slot))) }
        waitForIdle()
        onNodeWithTag("step-breadboard").performTouchInput {
            click(onBoard(BreadboardGeometry.position(BreadboardGeometry.Spans.getValue(target).to)))
        }
        waitForIdle()
    }

    /**
     * Taps the four stops of the current on the trace board, in order, and saves [halfway] after
     * two taps: the legend, the ring on the next stop and the flowing current.
     */
    private fun ComposeUiTest.traceTheCurrent(halfway: String) {
        val board = onNodeWithTag("trace-board").getBoundsInRoot()
        val legend = onNodeWithTag("trace-legend").getBoundsInRoot()
        assertTrue(board.bottom <= legend.top, "the legend sits on the board")
        for ((i, stop) in TRACE.withIndex()) {
            onNodeWithTag("trace-board").performTouchInput { click(onBoard(stop)) }
            waitForIdle()
            if (i == 1) save(halfway)
        }
    }

    /** Answers every step before the build right, then opens the build step. */
    private fun ComposeUiTest.upToTheBuild(prefix: String) {
        setContent { App() }
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(kit)).fetchSemanticsNodes().isNotEmpty() }
        onAllNodes(
            hasClickAction() and hasAnyAncestor(hasTestTag(kit)),
        )[0].performSemanticsAction(SemanticsActions.OnClick)
        onStep("gather", "$prefix-gather.png")
        checkEverything()
        next()
        onStep("find-anode", "$prefix-anode.png")
        tapImage(LONG_LEG_X, LONG_LEG_Y)
        next()
        onStep("resistor-value", "$prefix-resistor.png")
        onNodeWithTag("step-dial").performSemanticsAction(SemanticsActions.SetProgress) { it(RESISTOR_OHMS) }
        onNodeWithTag("step-check").performClick()
        next()
        onStep("build", "$prefix-build-empty.png")
    }

    /** From the trace step to the result, every answer right; returns the grade text. */
    private fun ComposeUiTest.afterTheBuild(prefix: String): String {
        onStep("trace-current", "$prefix-trace.png")
        traceTheCurrent("$prefix-trace-half.png")
        next()
        onStep("before-power", "$prefix-before-power.png")
        checkEverything()
        next()
        onStep("power-on", "$prefix-power-off.png")
        onNodeWithTag("step-power").performTouchInput { click(onBoard(BreadboardGeometry.Switch)) }
        mainClock.advanceTimeBy(LIT_CAPTURE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "$prefix-led-lit.png"))
        next()
        save("$prefix-kit-done.png")
        waitUntil(
            timeoutMillis = TIMEOUT_MILLIS,
        ) { onAllNodes(hasTestTag("result")).fetchSemanticsNodes().isNotEmpty() }
        save("$prefix-result.png")
        return onNodeWithTag("result-grade").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
    }

    @Test
    fun theKitCanBeCompletedWithTapToPlaceOnly() =
        runDesktopComposeUiTest(width = SMALL_PHONE_WIDTH, height = HEIGHT) {
            upToTheBuild("tap")
            onNodeWithTag("step-breadboard").performTouchInput { click(onBoard(BreadboardGeometry.traySlot(1))) }
            save("tap-01-resistor-selected-valid-holes.png")
            onNodeWithTag("step-breadboard").performTouchInput {
                down(onBoard(BreadboardGeometry.position(BreadboardGeometry.Spans.getValue("9-12").to)))
            }
            save("tap-02-ghost-while-pressed.png")
            onNodeWithTag("step-breadboard").performTouchInput { up() }
            waitForIdle()
            tapPart(0, "plus-9")
            tapPart(2, "12-13")
            tapPart(3, "13-minus")
            save("tap-03-built.png")
            onNodeWithTag("step-check").performClick()
            next()
            val grade = afterTheBuild("tap")
            assertTrue("100" in grade, "tap-to-place alone completes the kit with full marks, got $grade")
        }

    @Test
    fun aLongHintShowsCompletelyOnASmallPhone() =
        runDesktopComposeUiTest(width = SMALL_PHONE_WIDTH, height = HEIGHT) {
            upToTheBuild("long")
            onNodeWithTag("step-hint").performClick()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            val layouts = mutableListOf<TextLayoutResult>()
            onNodeWithTag(
                "buddy-speech-text",
            ).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val layout = layouts.single()
            assertTrue(!layout.hasVisualOverflow, "no ellipsis: the whole hint is laid out")
            assertTrue(
                layout.lineCount > OLD_LINE_LIMIT,
                "the hint needs ${layout.lineCount} lines, more than the old three",
            )
            onNodeWithTag("buddy-speech-text").performTouchInput { swipeUp() }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            onNodeWithTag("buddy-speech").assertExists()
            save("panel-05-long-hint-bubble-375dp.png")
        }

    @Test
    fun aDragShowsTheGhostAndAWrongBuildPulsesTheRightRows() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            upToTheBuild("usability")
            onNodeWithTag("step-breadboard").performTouchInput {
                val start = onBoard(BreadboardGeometry.traySlot(2))
                val (scale, _) = BreadboardGeometry.fit(Size(width.toFloat(), height.toFloat()))
                val aim =
                    onBoard(BreadboardGeometry.middle(BreadboardGeometry.Spans.getValue("12-13"))) +
                        Offset(0f, SceneTouch.LIFT_DP.dp.toPx())
                down(start)
                moveTo(aim + Offset(GHOST_MISS * scale, 0f))
            }
            save("usability-01-drag-lifted-with-ghost.png")
            onNodeWithTag("step-breadboard").performTouchInput { up() }
            waitForIdle()
            placePart(0, "plus-minus")
            placePart(1, "9-12")
            placePart(3, "13-minus")
            onNodeWithTag("step-check").performClick()
            waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                onAllNodes(hasTestTag("feedback-critical")).fetchSemanticsNodes().isNotEmpty()
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("panel-04-critical-short-circuit.png")
            next()
            save("usability-02-practice-pulse-after-a-short.png")
        }

    @Test
    fun theKitEndsWithTheLedLitAndAFullGrade() =
        runDesktopComposeUiTest(width = WIDTH, height = HEIGHT) {
            setContent { App() }
            waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(kit)).fetchSemanticsNodes().isNotEmpty() }
            save("board-01-catalog.png")
            onAllNodes(
                hasClickAction() and hasAnyAncestor(hasTestTag(kit)),
            )[0].performSemanticsAction(SemanticsActions.OnClick)

            onStep("gather", "board-02-gather.png")
            checkEverything()
            next()
            onStep("find-anode", "board-03-anode.png")
            tapImage(LONG_LEG_X, LONG_LEG_Y)
            next()
            onStep("resistor-value", "board-04-resistor.png")
            onNodeWithTag("step-dial").performSemanticsAction(SemanticsActions.SetProgress) { it(RESISTOR_OHMS) }
            onNodeWithTag("step-check").performClick()
            next()

            onStep("build", "board-05-build-empty.png")
            placePart(0, "plus-9")
            placePart(1, "9-12")
            save("board-06-build-half.png")
            placePart(2, "12-13")
            placePart(3, "13-minus")
            save("board-07-build-done.png")
            onNodeWithTag("step-check").performClick()
            next()

            onStep("trace-current", "board-08-trace.png")
            traceTheCurrent("board-08b-trace-half.png")
            next()
            onStep("before-power", "board-09-before-power.png")
            checkEverything()
            next()

            onStep("power-on", "board-10-power-off.png")
            onNodeWithTag("step-power").performTouchInput {
                val (scale, offset) = BreadboardGeometry.fit(Size(width.toFloat(), height.toFloat()))
                click(offset + BreadboardGeometry.Switch * scale)
            }
            mainClock.advanceTimeBy(LIT_CAPTURE_MILLIS)
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "board-11-led-lit.png"))
            next()
            waitUntil(
                timeoutMillis = TIMEOUT_MILLIS,
            ) { onAllNodes(hasTestTag("result")).fetchSemanticsNodes().isNotEmpty() }
            save("board-12-result.png")
            val grade =
                onNodeWithTag(
                    "result-grade",
                ).fetchSemanticsNode().config[SemanticsProperties.Text].joinToString()
            assertTrue("100" in grade, "every step right gives full marks, got $grade")
        }

    private companion object {
        const val WIDTH = 420
        const val SMALL_PHONE_WIDTH = 375
        const val OLD_LINE_LIMIT = 3
        const val GHOST_MISS = 18f
        const val HEIGHT = 900
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 800L
        const val LIT_CAPTURE_MILLIS = 600L
        const val LONG_LEG_X = 0.436f
        const val LONG_LEG_Y = 0.82f
        const val RESISTOR_OHMS = 330f

        /** The centers of the trace zones (design units): + of the supply, resistor, LED, back at the −. */
        val TRACE = listOf(Offset(130f, 98f), Offset(130f, 216f), Offset(164f, 280f), Offset(198f, 72f))
    }
}
