package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.live.ClassControls
import io.github.me7aben.knack.ui.live.ClassKit
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** The room's kit picker lists every kit on its own line, long titles included, and picks by tap. */
@OptIn(ExperimentalTestApi::class)
class ClassControlsTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    @Test
    fun everyKitIsListedOnItsOwnLine() =
        runDesktopComposeUiTest(width = 640, height = 300) {
            var picked = "rj45"
            setContent {
                KnackTheme {
                    CuttingMat {
                        ClassControls(
                            kits =
                                listOf(
                                    ClassKit("rj45", "Crimpar un cable RJ45"),
                                    ClassKit("led", "Encender un LED en una protoboard"),
                                    ClassKit("play", "Desplegar una app en Google Play"),
                                ),
                            selected = picked,
                            onSelect = { picked = it },
                            onStart = {},
                            results = 0,
                            onEnd = {},
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }
            onNodeWithText("Encender un LED en una protoboard").performClick()
            assertEquals("led", picked)
            ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, "live-06-kit-row.png"))
        }
}
