package io.github.me7aben.knack.desktop.language

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * The app on a device set to Quechua: the catalog and the dengue kit read in Quechua, and a text the
 * kit has no Quechua for reads in Spanish. Screens go to `desktopApp/build/sandbox-captures/quechua-*`.
 */
@OptIn(ExperimentalTestApi::class)
class QuechuaFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(1_500)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "quechua-$name.png"))
    }

    private fun ComposeUiTest.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun theCatalogAndThePeruKitsReadInQuechua() {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("qu"))
        try {
            runDesktopComposeUiTest(width = 420, height = 900) {
                setContent { App() }
                waitForText("¿Imatataq kunan yachapakusun?")
                waitForText("Perúpi waqaychakuy")
                waitForText("Dengue ch'uspiq wawachakunanta chinkachiy")
                save("1-catalog")
                onAllNodes(
                    hasClickAction() and hasAnyAncestor(hasTestTag("kit-dengue-breeding-sites")),
                )[0].performSemanticsAction(SemanticsActions.OnClick)
                waitForText("Muyuchiy, hinaspa sapa chiqasta llamiy.")
                save("2-dengue-intro")
                onNodeWithTag("step-close").performClick()
                waitUntil(timeoutMillis = 10_000) {
                    onAllNodes(hasTestTag("nav-Settings")).fetchSemanticsNodes().isNotEmpty()
                }
                onNodeWithTag("nav-Settings").performClick()
                waitForText("QU")
                save("3-settings")
            }
        } finally {
            Locale.setDefault(default)
        }
    }
}
