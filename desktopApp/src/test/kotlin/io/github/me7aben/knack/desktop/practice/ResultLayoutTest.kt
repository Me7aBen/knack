package io.github.me7aben.knack.desktop.practice

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.StepScore
import io.github.me7aben.knack.ui.result.ResultScreen
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/** The result screen on phone sizes: the last step scrolls clear of the buttons, and long titles wrap. */
@OptIn(ExperimentalTestApi::class)
class ResultLayoutTest {
    private val captures = File("build/layout-captures").apply { mkdirs() }

    private val titles =
        listOf(
            "Pela la cubierta",
            "Destrenza los pares",
            "Ordena los cables según la norma T568B de izquierda a derecha",
            "Corta parejo",
            "Inserta los cables hasta el fondo del conector",
            "Revisa que cada cable llegue al final antes de crimpar",
            "Crimpa el conector con fuerza",
            "Prueba el cable con el probador",
        )

    private val score =
        Score(
            points = 610,
            maxPoints = 800,
            passed = true,
            criticalErrors = 0,
            overTime = false,
            percent = 76,
            steps =
                titles.mapIndexed { i, title ->
                    val deductions =
                        when (i) {
                            2 -> listOf(Deduction.WrongAnswer, Deduction.WrongAnswer)
                            5 -> listOf(Deduction.HintUsed)
                            7 -> listOf(Deduction.WrongAnswer, Deduction.HintUsed)
                            else -> emptyList()
                        }
                    StepScore(title, 100, deductions)
                },
        )

    @Test
    fun lastStepScrollsClearOfTheButtonsOnPhones() {
        for ((width, height) in PHONES) {
            runDesktopComposeUiTest(width = width, height = height) {
                setContent { KnackTheme { ResultScreen("Crimpar un cable RJ45 (T568B)", score, titles, {}, {}) } }
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                val bar = onNodeWithTag("result-bar").getBoundsInRoot()
                val area = onNodeWithTag("result-scroll").getBoundsInRoot()
                assertTrue(area.bottom <= bar.top, "${width}x$height: the step area runs under the bar")
                onNodeWithTag("result-step-${titles.size}").performScrollTo()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                val last = onNodeWithTag("result-step-${titles.size}").getBoundsInRoot()
                assertTrue(last.bottom <= bar.top, "${width}x$height: step ${titles.size} ends under the buttons")
                val again = onNodeWithTag("result-again").getBoundsInRoot()
                assertTrue(
                    again.bottom <= bar.bottom && again.top >= bar.top,
                    "${width}x$height: button outside the bar",
                )
                save("5-resultado-${width}x$height.png")
            }
        }
    }

    @Test
    fun longStepTitlesWrapToTwoLines() =
        runDesktopComposeUiTest(width = SMALL_WIDTH, height = SMALL_HEIGHT) {
            setContent { KnackTheme { ResultScreen("Crimpar un cable RJ45 (T568B)", score, titles, {}, {}) } }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            val short = onNodeWithTag("result-step-title-1").getBoundsInRoot().let { it.bottom - it.top }
            val long = onNodeWithTag("result-step-title-3").getBoundsInRoot().let { it.bottom - it.top }
            assertTrue(long > short * TWO_LINES, "a long title stays on one line ($long vs $short)")
        }

    private fun ComposeUiTest.save(name: String) =
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val SMALL_WIDTH = 375
        const val SMALL_HEIGHT = 667
        const val TWO_LINES = 1.5f
        val PHONES = listOf(SMALL_WIDTH to SMALL_HEIGHT, 393 to 852, 402 to 874)
    }
}
