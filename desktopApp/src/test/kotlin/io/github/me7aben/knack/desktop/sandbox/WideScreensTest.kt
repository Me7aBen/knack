package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.history.Attempt
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.flow.flowOf
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * The home tabs on the screens Knack runs on besides a phone: a tablet held upright, a tablet on its
 * side (about the size of the Android XR panel), and a large tablet. The captures are for looking at;
 * the catalog test checks that a wide screen gets the two-pane layout.
 */
@OptIn(ExperimentalTestApi::class)
class WideScreensTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private val screens =
        listOf(
            Triple("phone", 412, 915),
            Triple("tablet-portrait", 800, 1280),
            Triple("tablet-landscape", 1280, 800),
            Triple("tablet-large", 1848, 1155),
        )

    @Test
    fun homeTabsOnEveryScreen() {
        screens.forEach { (name, width, height) ->
            runDesktopComposeUiTest(width = width, height = height) {
                setContent { App(history = NoAttempts) }
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                    onAllNodes(hasTestTag("kit-rj45-t568b")).fetchSemanticsNodes().isNotEmpty()
                }
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("30-$name-catalog.png")
                if (width >= WIDE_FROM) onNodeWithTag("catalog-wide").assertExists()
                onNodeWithTag("nav-Progress").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("31-$name-progress.png")
                onNodeWithTag("nav-Settings").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("32-$name-settings.png")
                onNodeWithTag("nav-Practice").performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                // The kit's first button is Practice.
                onAllNodes(hasClickAction() and hasAnyAncestor(hasTestTag("kit-rj45-t568b")))[0].performClick()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("33-$name-practice.png")
            }
        }
    }

    private fun androidx.compose.ui.test.ComposeUiTest.save(name: String) =
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))

    private object NoAttempts : AttemptHistory {
        override val attempts = flowOf(emptyList<Attempt>())

        override suspend fun save(
            record: ResultRecord,
            at: LocalStamp,
        ) = Unit
    }

    private companion object {
        const val TIMEOUT_MILLIS = 10_000L
        const val SETTLE_MILLIS = 1_500L
        const val WIDE_FROM = 840
    }
}
