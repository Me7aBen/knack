package io.github.me7aben.knack.desktop.live

import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.live.ClassMessage
import io.github.me7aben.knack.live.ClassProgress
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.live.LiveMessage
import io.github.me7aben.knack.live.LiveStatus
import io.github.me7aben.knack.live.MessageType
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.classStart
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.live.RoomNote
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.ServerSocket
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Real server, real clients (CIO engine) over the loopback interface. */
class LiveServerTest {
    private val room = RoomCode.parse("0427")!!

    private fun freePort(): Int = ServerSocket(0).use { it.localPort }

    private fun live(block: suspend Live.() -> Unit) =
        runBlocking {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            val server = LiveServer(room, requestedPort = freePort())
            server.start()
            try {
                withTimeout(TIMEOUT_MILLIS) { Live(scope, server).block() }
            } finally {
                scope.cancel()
                server.close()
            }
        }

    private class Live(
        val scope: CoroutineScope,
        var server: LiveServer,
    ) {
        val link get() = JoinLink("127.0.0.1", server.port, server.room)

        suspend fun joined(name: String): Pair<LiveClient, String> {
            val client = LiveClient(scope)
            client.join(link, name)
            val connected = client.status.first { it is LiveStatus.Connected } as LiveStatus.Connected
            return client to connected.clientId
        }

        fun LiveClient.next(type: String): Deferred<LiveMessage> =
            scope.async(start = CoroutineStart.UNDISPATCHED) { messages.first { it.envelope.type == type } }
    }

    @Test
    fun twoClientsJoinTheRoomAndPingEachOther() =
        live {
            val (desk, deskId) = joined("Desk")
            val (pixel, pixelId) = joined("Pixel")
            server.participants.first { it.size == 2 }
            assertEquals(listOf("Desk", "Pixel"), server.participants.value.map { it.name })

            val pingAtPixel = with(this) { pixel.next(MessageType.PING) }
            val pongAtDesk = with(this) { desk.next(MessageType.PONG) }
            assertTrue(desk.ping())
            assertEquals(deskId, pingAtPixel.await().envelope.from, "the server stamps the sender")
            val pong = pongAtDesk.await()
            assertEquals(pixelId, pong.envelope.from, "Pixel answered by itself")
            assertNotNull(pong.roundTripMillis, "Desk measured the round trip")

            val pingAtDesk = with(this) { desk.next(MessageType.PING) }
            val pongAtPixel = with(this) { pixel.next(MessageType.PONG) }
            assertTrue(pixel.ping(to = deskId))
            assertEquals(pixelId, pingAtDesk.await().envelope.from)
            assertEquals(deskId, pongAtPixel.await().envelope.from)
            assertTrue(
                RoomNote.Relayed("Desk", null, MessageType.PING) in server.log.value,
                server.log.value.toString(),
            )
        }

    @Test
    fun aPingToEveryoneMeasuresEveryAnswerAndLateComersLearnWhoIsThere() =
        live {
            val (desk, _) = joined("Desk")
            val (pixel, pixelId) = joined("Pixel")
            val late = LiveClient(scope)
            val welcome = with(this) { late.next(MessageType.WELCOME) }
            late.join(link, "Late")
            val members =
                welcome
                    .await()
                    .envelope.payload.jsonObject["members"]!!
                    .jsonArray
            assertEquals(setOf("Desk", "Pixel"), members.map { it.jsonObject["name"]!!.jsonPrimitive.content }.toSet())

            val pongs =
                scope.async(start = CoroutineStart.UNDISPATCHED) {
                    desk.messages
                        .filter {
                            it.envelope.type ==
                                MessageType.PONG
                        }.take(2)
                        .toList()
                }
            assertTrue(desk.ping())
            val answers = pongs.await()
            assertTrue(answers.all { it.roundTripMillis != null }, "every pong has a round trip: $answers")
            assertTrue(answers.any { it.envelope.from == pixelId })
            pixel.leave()
        }

    @Test
    fun theTeacherPingsEveryoneAndSeesEachRoundTrip() =
        live {
            joined("Desk")
            joined("Pixel")
            server.pingAll()
            val participants =
                server.participants.first { list ->
                    list.size == 2 &&
                        list.all { it.roundTripMillis != null }
                }
            assertEquals(2, participants.size)
        }

    @Test
    fun aWrongRoomCodeStopsWithoutRetrying() =
        live {
            val client = LiveClient(scope)
            client.join(link.copy(room = RoomCode.parse("9999")!!), "Lost")
            assertEquals(LiveStatus.WrongRoom, client.status.first { it == LiveStatus.WrongRoom })
            assertTrue(server.participants.value.isEmpty())
        }

    @Test
    fun withoutAServerTheClientOnlyRetriesQuietly() =
        live {
            val client = LiveClient(scope)
            client.join(link.copy(port = freePort()), "Alone")
            val status = client.status.first { it is LiveStatus.Retrying }
            assertEquals(LiveStatus.Retrying(1), status)
            client.leave()
            assertEquals(LiveStatus.Idle, client.status.value)
        }

    @Test
    fun theClientReconnectsWhenTheTeacherComesBack() =
        live {
            val (client, _) = joined("Desk")
            val port = server.port
            server.stop()
            client.status.first { it is LiveStatus.Retrying }
            server = LiveServer(room, requestedPort = port).also { it.start() }
            client.status.first { it is LiveStatus.Connected }
            server.participants.first { it.size == 1 }
        }

    @Test
    fun theClassStartReachesEveryPhoneAndTheirResultsComeBack() =
        live {
            val (ana, _) = joined("Ana")
            val startAtAna = with(this) { ana.next(ClassMessage.START) }
            val sent = server.liveClass.start("rj45-t568b", Mode.Exam, "Crimp an RJ45 cable")
            assertEquals(sent, startAtAna.await().envelope.classStart())

            val late = LiveClient(scope)
            val startAtLate = with(this) { late.next(ClassMessage.START) }
            late.join(link, "Luis")
            assertEquals(sent, startAtLate.await().envelope.classStart(), "late joiners get the current start")

            val state = Engine.reduce(Engine.newPractice(rj45(), Mode.Exam), PracticeAction.Start(0))
            assertTrue(ana.send(ClassProgress.of(state).toEnvelope()))
            server.participants.first { list -> list.any { it.progress != null } }

            val record = ResultRecord.from(state, "Ana's phone", GradeScale.Twenty)
            assertTrue(ana.send(ClassResult.of(state, record).toEnvelope()))
            val kept =
                server.liveClass.results
                    .first { it.isNotEmpty() }
                    .single()
            assertEquals("Ana", kept.record.learner, "the learner is the name they joined with")
            val bench =
                server.participants.first { list -> list.any { it.lastResult != null } }.first {
                    it.name ==
                        "Ana"
                }
            assertEquals(null, bench.progress, "a finished practice is no longer in progress")
            assertEquals(kept.record, bench.lastResult)

            server.liveClass.newClass()
            assertTrue(
                server.liveClass.results.value
                    .isEmpty(),
            )
            assertEquals(null, server.liveClass.current.value)
        }

    @Test
    fun aResultFinishedOfflineReachesTheTeacherOnceAfterReconnecting() =
        live {
            val (ana, _) = joined("Ana")
            val port = server.port
            server.stop()
            ana.status.first { it is LiveStatus.Retrying }

            val state = Engine.reduce(Engine.newPractice(rj45(), Mode.Exam), PracticeAction.Start(0))
            val result = ClassResult.of(state, ResultRecord.from(state, "Ana", GradeScale.Twenty))
            ana.sendResult(result)
            ana.sendResult(result)

            server = LiveServer(room, requestedPort = port).also { it.start() }
            ana.status.first { it is LiveStatus.Connected }
            val kept = server.liveClass.results.first { it.isNotEmpty() }
            assertEquals(result.record, kept.single().record)
            // A ping round trip after the result: anything sent twice would have arrived by now.
            server.pingAll()
            server.participants.first { list -> list.all { it.roundTripMillis != null } }
            assertEquals(1, server.liveClass.results.value.size, "the same attempt is sent once")
        }

    private fun rj45(): Procedure = runBlocking { (BundledKits.load(BundledKits.rj45) as KitState.Ready).procedure }

    private companion object {
        const val TIMEOUT_MILLIS = 20_000L
    }
}
