package io.github.me7aben.knack.desktop.practice

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.practice.FeedbackPanel
import io.github.me7aben.knack.ui.practice.PanelText
import io.github.me7aben.knack.ui.practice.PanelTone
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** The feedback panel on a small phone and on the widest iPhone: big buddy, one-line title, compact height. */
@OptIn(ExperimentalTestApi::class)
class FeedbackPanelLayoutTest {
    private val captures = File("build/layout-captures").apply { mkdirs() }

    private val correct = PanelText(PanelTone.Correct, "¡Bien hecho!", null, "Continuar")
    private val mistake =
        PanelText(
            PanelTone.Mistake,
            "Las posiciones 3 y 6 están cambiadas",
            "Arrastra cada cable a su lugar según la norma. Mira los colores de izquierda a derecha.",
            "Intentar otra vez",
        )

    private fun ComposeUiTest.panel(
        text: PanelText,
        insets: WindowInsets = WindowInsets(0.dp),
    ) = setContent {
        KnackTheme {
            Box(Modifier.fillMaxSize()) {
                FeedbackPanel(text, {}, Modifier.align(Alignment.BottomCenter), windowInsets = insets)
            }
        }
    }

    /** With an iPhone's insets (59 dp on top, 34 dp at the home indicator) the panel still hugs its content. */
    @Test
    fun theTopInsetNeverPadsThePanel() =
        runDesktopComposeUiTest(width = PRO_MAX_WIDTH, height = PRO_MAX_HEIGHT) {
            panel(correct, WindowInsets(top = IOS_TOP.dp, bottom = IOS_BOTTOM.dp))
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            val card = onNodeWithTag("feedback-panel").getBoundsInRoot()
            val buddy = onNodeWithTag("feedback-buddy").getBoundsInRoot()
            val button = onNodeWithTag("feedback-continue").getBoundsInRoot()
            assertTrue(card.bottom - card.top < MAX_IOS_HEIGHT.dp, "the panel is ${card.bottom - card.top} tall")
            assertTrue(
                buddy.top - card.top <= MAX_TOP_GAP.dp,
                "an empty band of ${buddy.top - card.top} above the buddy",
            )
            assertTrue(
                card.bottom - button.bottom >= IOS_BOTTOM.dp,
                "the button sits on the home indicator: card $card, button $button, buddy $buddy",
            )
            save("1-panel-acierto-insets-ios.png")
        }

    private fun ComposeUiTest.titleLines(): Int {
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithTag("feedback-title")
            .fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single().lineCount
    }

    @Test
    fun theBuddyIsBigAndTheTitleFitsOnPhones() {
        for (width in WIDTHS) {
            runDesktopComposeUiTest(width = width, height = HEIGHT) {
                panel(correct)
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                val buddy = onNodeWithTag("feedback-buddy").getBoundsInRoot()
                assertTrue(buddy.right - buddy.left >= MIN_BUDDY.dp, "$width: the buddy is small")
                assertTrue(titleLines() == 1, "$width: «¡Bien hecho!» wraps")
                val card = onNodeWithTag("feedback-panel").getBoundsInRoot()
                assertTrue(
                    card.bottom - card.top <= MAX_CORRECT_HEIGHT.dp,
                    "$width: the panel is taller than its content",
                )
                val title = onNodeWithTag("feedback-title").getBoundsInRoot()
                assertTrue(title.left >= buddy.right, "$width: the title is not to the right of the buddy")
                save("1-panel-acierto-$width.png")
            }
            runDesktopComposeUiTest(width = width, height = HEIGHT) {
                panel(mistake)
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                assertTrue(titleLines() <= 2, "$width: the mistake title takes more than two lines")
                val buddy = onNodeWithTag("feedback-buddy").getBoundsInRoot()
                val body = onNodeWithTag("feedback-body").getBoundsInRoot()
                assertTrue(body.top >= buddy.bottom, "$width: the body runs beside the buddy instead of under it")
                assertTrue(body.right - body.left > (width / 2).dp, "$width: the body does not use the full width")
                save("1-panel-error-$width.png")
            }
        }
    }

    private fun ComposeUiTest.save(name: String) =
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))

    private companion object {
        const val HEIGHT = 700
        const val SETTLE_MILLIS = 1_500L
        const val MIN_BUDDY = 88
        const val MAX_CORRECT_HEIGHT = 230
        val WIDTHS = listOf(375, 440)
        const val PRO_MAX_WIDTH = 440
        const val PRO_MAX_HEIGHT = 956
        const val IOS_TOP = 59
        const val IOS_BOTTOM = 34
        const val MAX_IOS_HEIGHT = 240
        const val MAX_TOP_GAP = 20
    }
}
