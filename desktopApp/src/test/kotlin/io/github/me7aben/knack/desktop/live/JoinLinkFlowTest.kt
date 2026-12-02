package io.github.me7aben.knack.desktop.live

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.history.Attempt
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.live.IncomingLinks
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import java.io.File
import java.net.ServerSocket
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertNull

/** The teacher's QR code opens the app: the join card shows the room and only the name is left. */
@OptIn(ExperimentalTestApi::class)
class JoinLinkFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }
    private val room = RoomCode.parse("0427")!!

    @AfterTest
    fun forgetLinks() {
        IncomingLinks.pending.value?.let(IncomingLinks::consume)
    }

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun withServer(block: (LiveServer) -> Unit) {
        val server = LiveServer(room, requestedPort = ServerSocket(0).use { it.localPort })
        runBlocking { server.start() }
        try {
            block(server)
        } finally {
            server.close()
        }
    }

    private fun ComposeUiTest.waitForLearner(
        server: LiveServer,
        name: String,
    ) = waitUntil(timeoutMillis = TIMEOUT_MILLIS) { server.participants.value.any { it.name == name } }

    @Test
    fun theRoomQrCodeFillsTheCardAndAsksOnlyForTheName() =
        withServer { server ->
            runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
                setContent { App(history = NoAttempts, shelf = NoKits) }
                IncomingLinks.offer(JoinLink("127.0.0.1", server.port, room).toUri())
                waitForTag("live-link-name")
                assertNull(IncomingLinks.pending.value, "the link is handled once")
                onNodeWithTag("live-host").assertTextContains("127.0.0.1")
                save("join-link-01-ask-name.png")

                onNodeWithTag("live-name").performTextInput("Lucía")
                onNodeWithTag("live-join").performClick()
                waitForLearner(server, "Lucía")
                save("join-link-02-joined.png")
            }
        }

    @Test
    fun aLinkWithTheNameJoinsRightAway() =
        withServer { server ->
            runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
                setContent { App(history = NoAttempts, shelf = NoKits) }
                IncomingLinks.offer(JoinLink("127.0.0.1", server.port, room, name = "Joaquín").toUri())
                waitForLearner(server, "Joaquín")
            }
        }

    private object NoAttempts : AttemptHistory {
        override val attempts = flowOf(emptyList<Attempt>())

        override suspend fun save(
            record: ResultRecord,
            at: LocalStamp,
        ) = Unit
    }

    private object NoKits : KitShelf {
        override val kits = flowOf(emptyList<SavedKit>())

        override suspend fun save(
            kit: SavedKit,
            atMillis: Long,
        ) = Unit
    }

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val TIMEOUT_MILLIS = 15_000L
        const val PHONE_WIDTH = 420
        const val PHONE_HEIGHT = 900
    }
}
