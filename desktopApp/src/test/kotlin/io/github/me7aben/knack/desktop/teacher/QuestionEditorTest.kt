package io.github.me7aben.knack.desktop.teacher

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import java.io.File
import java.nio.file.Files
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** The teacher adds the three question steps from their cards, sees each one in the preview and saves. */
@OptIn(ExperimentalTestApi::class)
class QuestionEditorTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.add(kind: String) {
        onNodeWithTag("editor-add-$kind").performScrollTo().performClick()
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    @Test
    fun questionStepsAreWrittenOnCardsAndPreviewed() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("es"))
        try {
            runDesktopComposeUiTest(width = 1280, height = 900) {
                val dir = Files.createTempDirectory("knack-kits").toFile()
                try {
                    val folder = TeacherKitFolder(dir)
                    setContent { KitEditorScreen(folder) }
                    waitForTag("editor-steps")
                    add("swipe")
                    waitForTag("editor-step-4")
                    onNodeWithTag("editor-step-4-pieces-1").performScrollTo().performTextReplacement("Manos mojadas")
                    onNodeWithTag("editor-step-4-card-3-pile-1").performScrollTo().performClick()
                    save("editor-07-swipe.png")
                    add("match")
                    onNodeWithTag("editor-step-5-match-1").performScrollTo().performTextReplacement("Fijar el conector")
                    save("editor-08-match.png")
                    add("choose")
                    onNodeWithTag("editor-step-6-answer-2-right").performScrollTo().performClick()
                    onNodeWithTag(
                        "editor-step-6-options-1-explain",
                    ).performScrollTo().performTextReplacement("Muy grande")
                    save("editor-09-choose.png")
                    onNodeWithTag("editor-save").performClick()
                    waitForTag("editor-kit-my-new-kit")
                    val steps =
                        folder.kits.value
                            .single()
                            .procedure.steps
                    val swipe = steps[3] as Step.DragToTarget
                    assertEquals(Scenes.SWIPE, swipe.scene)
                    assertEquals("Manos mojadas", swipe.pieces[0].label.es)
                    assertEquals(
                        setOf(swipe.targets[0].id),
                        swipe.placement.values.toSet(),
                        "the third card moved left",
                    )
                    assertEquals(Scenes.MATCH, (steps[4] as Step.DragToTarget).scene)
                    val choose = steps[5] as Step.Choose
                    assertEquals(setOf(choose.options[1].id), choose.correctOptionIds)
                    assertEquals("Muy grande", choose.options[0].explain?.es)
                } finally {
                    dir.deleteRecursively()
                }
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val TIMEOUT_MILLIS = 10_000L
    }
}
