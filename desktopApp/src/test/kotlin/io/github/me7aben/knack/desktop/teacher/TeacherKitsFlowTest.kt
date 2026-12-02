package io.github.me7aben.knack.desktop.teacher

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.editor.KitDraft
import io.github.me7aben.knack.history.Attempt
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.flow.flowOf
import java.io.File
import java.nio.file.Files
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The teacher writes a kit in the editor; a phone that got it shows it in its catalog. */
@OptIn(ExperimentalTestApi::class)
class TeacherKitsFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theTeacherWritesAKitAndSavesItOnlyWhenItIsReady() =
        runDesktopComposeUiTest(width = 1280, height = 760) {
            val dir = Files.createTempDirectory("knack-kits").toFile()
            try {
                val folder = TeacherKitFolder(dir)
                setContent { KitEditorScreen(folder) }
                waitForTag("editor-check")
                save("editor-01-template.png")
                onNodeWithTag("editor-tab-json").performClick()

                onNodeWithTag(
                    "editor-text",
                ).performTextReplacement(
                    KitDraft.template.replace(
                        "\"correctOrder\": [\"measure\", \"mark\", \"cut\"]",
                        "\"correctOrder\": []",
                    ),
                )
                save("editor-02-problems.png")
                onNodeWithTag("editor-save").performClick()
                assertEquals(emptyList(), folder.files(), "a kit with problems cannot be saved")

                onNodeWithTag("editor-text").performTextReplacement(KitDraft.template)
                onNodeWithTag("editor-save").performClick()
                waitForTag("editor-kit-my-new-kit")
                assertEquals(listOf("my-new-kit"), folder.kits.value.map { it.procedure.id })
                save("editor-03-saved.png")
            } finally {
                dir.deleteRecursively()
            }
        }

    @Test
    fun theEditorSaysWhatToFixInSpanishToo() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("es"))
        try {
            runDesktopComposeUiTest(width = 1280, height = 760) {
                val dir = Files.createTempDirectory("knack-kits").toFile()
                try {
                    setContent { KitEditorScreen(TeacherKitFolder(dir)) }
                    waitForTag("editor-check")
                    onNodeWithTag("editor-tab-json").performClick()
                    onNodeWithTag("editor-text").performTextReplacement(
                        KitDraft.template
                            .replace(
                                "\"correctOrder\": [\"measure\", \"mark\", \"cut\"]",
                                "\"correctOrder\": [\"cut\"]",
                            ).replace("\"max\": 24", "\"max\": 0"),
                    )
                    waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                        onAllNodes(hasText("sequence · correctOrder debe nombrar cada elemento una sola vez."))
                            .fetchSemanticsNodes()
                            .isNotEmpty()
                    }
                    assertTrue(
                        onAllNodes(hasText("voltage · min debe ser menor que max.")).fetchSemanticsNodes().isNotEmpty(),
                    )
                    save("editor-04-problems-es.png")
                } finally {
                    dir.deleteRecursively()
                }
            }
        } finally {
            Locale.setDefault(default)
        }
    }

    /** Runs [block] with the app in [tag] ("en" or "es"), whatever the machine's language is. */
    private fun inLanguage(
        tag: String,
        block: () -> Unit,
    ) {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun theTeacherChangesTheKitStepByStepWithoutJson() =
        inLanguage("es") {
            runDesktopComposeUiTest(width = 1280, height = 900) {
                val dir = Files.createTempDirectory("knack-kits").toFile()
                try {
                    val folder = TeacherKitFolder(dir)
                    setContent { KitEditorScreen(folder) }
                    waitForTag("editor-steps")
                    onNodeWithTag("editor-step-1-instruction").performTextReplacement("Despeja la mesa")
                    onNodeWithTag("editor-step-1-critical").performScrollTo().performClick()
                    onNodeWithTag("editor-step-1-add-item").performScrollTo().performClick()
                    onNodeWithTag("editor-add-hold").performScrollTo().performClick()
                    waitUntil(
                        timeoutMillis = TIMEOUT_MILLIS,
                    ) { onAllNodes(hasTestTag("editor-step-4")).fetchSemanticsNodes().isNotEmpty() }
                    save("editor-05-steps.png")
                    onNodeWithTag("editor-save").performClick()
                    waitForTag("editor-kit-my-new-kit")
                    val saved =
                        folder.kits.value
                            .single()
                            .procedure
                    val first = saved.steps.first()
                    assertEquals("Despeja la mesa", first.instruction.es)
                    assertEquals("Get ready", first.instruction.en, "editing in Spanish keeps the English text")
                    assertTrue(first.critical)
                    assertEquals(3, (first as Step.Checklist).items.size)
                    assertTrue(saved.steps.last() is Step.Hold)
                } finally {
                    dir.deleteRecursively()
                }
            }
        }

    @Test
    fun aKitMadeWithAnAssistantOpensOnItsSteps() =
        inLanguage("en") {
            runDesktopComposeUiTest(width = 1280, height = 900) {
                val dir = Files.createTempDirectory("knack-kits").toFile()
                var copied = ""
                try {
                    setContent { KitEditorScreen(TeacherKitFolder(dir), copy = { copied = it }) }
                    waitForTag("editor-steps")
                    onNodeWithTag("editor-tab-ai").performClick()
                    onNodeWithTag("editor-ai-material").performTextReplacement("1. Switch the supply off.")
                    onNodeWithTag("editor-ai-copy").performScrollTo().performClick()
                    assertTrue(copied.endsWith("1. Switch the supply off.\n=== END ===\n"), copied.takeLast(80))
                    save("editor-06-ai.png")
                    val reply =
                        "Here it is:\n```json\n" + KitDraft.template.replace("My new kit", "Fuse swap") + "\n```"
                    onNodeWithTag("editor-ai-reply").performScrollTo().performTextReplacement(reply)
                    onNodeWithTag("editor-ai-use").performScrollTo().performClick()
                    waitForTag("editor-steps")
                    assertTrue(onAllNodes(hasText("Fuse swap")).fetchSemanticsNodes().isNotEmpty())
                } finally {
                    dir.deleteRecursively()
                }
            }
        }

    @Test
    fun aKitFromTheTeacherShowsInThePhoneCatalog() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            setContent { App(history = NoAttempts, shelf = OneTeacherKit) }
            // The teacher's kit comes after the bundled ones: scroll the catalog down to it.
            waitForTag("catalog-join")
            waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                onAllNodes(hasScrollToNodeAction()).fetchSemanticsNodes().isNotEmpty()
            }
            onAllNodes(hasScrollToNodeAction())[0].performScrollToNode(hasTestTag("kit-my-new-kit"))
            waitForTag("kit-from-teacher")
            assertTrue(onAllNodes(hasTestTag("kit-my-new-kit")).fetchSemanticsNodes().isNotEmpty())
            save("catalog-teacher-kit.png")
        }

    private object NoAttempts : AttemptHistory {
        override val attempts = flowOf(emptyList<Attempt>())

        override suspend fun save(
            record: ResultRecord,
            at: LocalStamp,
        ) = Unit
    }

    private object OneTeacherKit : KitShelf {
        override val kits = flowOf(listOf(SavedKit("my-new-kit", KitDraft.template)))

        override suspend fun save(
            kit: SavedKit,
            atMillis: Long,
        ) = Unit
    }

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val TIMEOUT_MILLIS = 10_000L
        const val PHONE_WIDTH = 420
        const val PHONE_HEIGHT = 900
    }
}
