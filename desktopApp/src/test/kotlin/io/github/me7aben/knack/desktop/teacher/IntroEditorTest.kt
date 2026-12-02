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
import io.github.me7aben.knack.model.IntroModels
import java.io.File
import java.nio.file.Files
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The teacher picks a model for the intro, chooses its points, rewrites one, sees it in the preview and saves. */
@OptIn(ExperimentalTestApi::class)
class IntroEditorTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theIntroIsWrittenOnItsCardAndPreviewed() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("en"))
        try {
            runDesktopComposeUiTest(width = 1280, height = 900) {
                val dir = Files.createTempDirectory("knack-kits").toFile()
                try {
                    val folder = TeacherKitFolder(dir)
                    setContent { KitEditorScreen(folder) }
                    waitForTag("editor-intro")
                    onNodeWithTag("editor-intro-model-multimeter").performClick()
                    waitForTag("editor-intro-dial-label")
                    onNodeWithTag("editor-intro-probe_black").performScrollTo().performClick()
                    onNodeWithTag("editor-intro-display").performScrollTo().performClick()
                    onNodeWithTag("editor-intro-dial-label").performScrollTo().performTextReplacement("Range dial")
                    // Typing in the intro card puts the intro in the preview.
                    waitForTag("intro-model")
                    save("editor-10-intro.png")

                    onNodeWithTag("editor-save").performClick()
                    waitForTag("editor-kit-my-new-kit")
                    val intro =
                        folder.kits.value
                            .single()
                            .procedure.intro
                    assertEquals(IntroModels.MULTIMETER, intro?.model)
                    assertEquals(
                        listOf("dial", "off", "socket_10a", "socket_vohm", "socket_com", "probe_black"),
                        intro?.hotspots?.map { it.id },
                    )
                    assertEquals(
                        "Range dial",
                        intro
                            ?.hotspots
                            ?.first()
                            ?.label
                            ?.en,
                    )

                    onNodeWithTag("editor-intro-model-none").performScrollTo().performClick()
                    onNodeWithTag("editor-save").performClick()
                    waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                        folder.kits.value
                            .single()
                            .procedure.intro == null
                    }
                    assertNull(
                        folder.kits.value
                            .single()
                            .procedure.intro,
                    )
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
