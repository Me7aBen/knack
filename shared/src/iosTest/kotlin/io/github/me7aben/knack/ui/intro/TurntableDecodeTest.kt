package io.github.me7aben.knack.ui.intro

import io.github.me7aben.knack.intro.Turntable
import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.ui.kit.readBundled
import kotlinx.coroutines.test.runTest
import org.jetbrains.compose.resources.decodeToImageBitmap
import kotlin.test.Test
import kotlin.test.assertEquals

/** The turntable pictures are WebP: iOS decodes them like the other platforms. */
class TurntableDecodeTest {
    @Test
    fun theFramesDecodeOnIos() =
        runTest {
            val frame = readBundled(Turntable.framePath(IntroModels.MULTIMETER, 0)).decodeToImageBitmap()
            assertEquals(FRAME_SIZE, frame.width)
            assertEquals(FRAME_SIZE, frame.height)
        }

    private companion object {
        const val FRAME_SIZE = 512
    }
}
