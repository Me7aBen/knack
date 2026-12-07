package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.buddy.BellyGlyph
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/** The bench buddy (#35): every mood drawn, and its reactions to the sandbox's feedback events. */
@OptIn(ExperimentalTestApi::class)
class BuddyTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    @Test
    fun everyExpressionSheet() =
        runDesktopComposeUiTest(width = 1400, height = 300) {
            val faces =
                listOf(
                    Triple("Calm", BuddyState(), null),
                    Triple("Happy", BuddyState(Mood.Happy), BellyGlyph.Check),
                    Triple("Party", BuddyState(Mood.Celebrating), null),
                    Triple("Sad", BuddyState(Mood.Worried, alarmed = true), null),
                    Triple("Worried", BuddyState(Mood.Worried), BellyGlyph.Sign("\u22122")),
                    Triple("Focus", BuddyState().focus(on = true), null),
                    Triple("Hint", BuddyState(Mood.Hinting), BellyGlyph.Sign("?")),
                )
            setContent {
                KnackTheme {
                    CuttingMat {
                        Row(Modifier.padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            for ((name, state, belly) in faces) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    BenchBuddy(state, Modifier.size(width = 170.dp, height = 165.dp), belly = belly)
                                    Text(name, style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        }
                    }
                }
            }
            mainClock.advanceTimeBy(SETTLE_ANIMATIONS_MILLIS)
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "7-buddy-expressions.png"))
        }

    @Test
    fun buddyReactsToTheSandboxFeedbackAndCalmsDown() =
        runDesktopComposeUiTest(width = 1480, height = 2300) {
            setContent { Sandbox(initialMuted = true) }
            val mood = onNodeWithTag("buddy-mood")
            mood.assertTextEquals("Calm")

            onNodeWithTag("event-Error").performClick()
            mood.assertTextEquals("Worried")

            repeat(3) { onNodeWithTag("event-Correct").performClick() }
            mood.assertTextEquals("Celebrating")

            onNodeWithTag("event-Hint").performClick()
            mood.assertTextEquals("Hinting")

            mainClock.advanceTimeBy(LONGEST_MOOD_MILLIS)
            mood.assertTextEquals("Calm")
        }

    @Test
    fun aCheckedAnswerInACardReachesTheBuddy() =
        runDesktopComposeUiTest(width = 1480, height = 2300) {
            setContent { Sandbox(initialMuted = true) }
            // Checking the shuffled T568B order marks wrong wires critical: the buddy gets worried.
            onNodeWithTag("order-check").performClick()
            onNodeWithTag("buddy-mood").assertTextEquals("Worried")
            ImageIO.write(
                onRoot().captureToImage().toAwtImage(),
                "png",
                File(captures, "8-buddy-worried-in-sandbox.png"),
            )
        }

    private companion object {
        const val SETTLE_ANIMATIONS_MILLIS = 1_500L
        const val LONGEST_MOOD_MILLIS = 4_500L
    }
}
