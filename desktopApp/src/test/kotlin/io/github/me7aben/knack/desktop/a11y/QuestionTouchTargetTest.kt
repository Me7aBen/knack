package io.github.me7aben.knack.desktop.a11y

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.desktop.practice.QuestionKit
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.practice.PracticeScreen
import io.github.me7aben.knack.ui.practice.PracticeSession
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Every clickable of the question controls is at least 48 × 48 dp on a phone, with cards in the piles too. */
@OptIn(ExperimentalTestApi::class)
class QuestionTouchTargetTest {
    private fun SemanticsNode.all(): List<SemanticsNode> = listOf(this) + children.flatMap { it.all() }

    @Test
    fun questionControls() {
        for (step in listOf("swipe", "match", "choose")) {
            runDesktopComposeUiTest(width = 412, height = 915) {
                val session = PracticeSession(QuestionKit.procedure(listOf(step)), Mode.Practice, { 0L })
                setContent {
                    KnackTheme {
                        PracticeScreen(
                            session,
                            BundledKit("tests/questions", KitArt.Toolbox),
                            rememberFeedback(),
                            muted = true,
                            {},
                            {},
                            {},
                        )
                    }
                }
                if (step == "swipe") onNodeWithTag("swipe-left").performClick()
                mainClock.advanceTimeBy(1_500)
                val density = density.density
                val small =
                    onAllNodes(isRoot())
                        .fetchSemanticsNodes()
                        .flatMap { it.all() }
                        .filter { SemanticsActions.OnClick in it.config }
                        .filter {
                            it.touchBoundsInRoot.width / density < 47.5f ||
                                it.touchBoundsInRoot.height / density < 47.5f
                        }.map { node ->
                            node.config.getOrNull(SemanticsProperties.TestTag)
                                ?: node.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
                        }
                assertEquals(emptyList(), small, "touch targets under 48 dp on the $step step")
            }
        }
    }
}
