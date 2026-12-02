package io.github.me7aben.knack.live

import io.ktor.client.HttpClient
import io.ktor.client.HttpClientConfig
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.CloseReason
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlin.random.Random
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/** Where the connection to the teacher stands. None of these is an error the learner has to see. */
sealed interface LiveStatus {
    data object Idle : LiveStatus

    data object Connecting : LiveStatus

    data class Connected(
        val clientId: String,
    ) : LiveStatus

    /** The teacher's server is not reachable right now; the client keeps trying quietly. */
    data class Retrying(
        val attempt: Int,
    ) : LiveStatus

    /** The server answered but has no room with that code; no point retrying. */
    data object WrongRoom : LiveStatus
}

/** A message from the room; for a [MessageType.PONG] to our own ping, the measured round trip. */
data class LiveMessage(
    val envelope: Envelope,
    val roundTripMillis: Long? = null,
)

/** The WebSocket path served by the teacher's desktop. */
const val LIVE_PATH = "/live"

private const val FIRST_RETRY_MILLIS = 1_000L
private const val MAX_RETRY_MILLIS = 10_000L
private const val MESSAGE_BUFFER = 64
private const val WS_PING_MILLIS = 15_000L
private const val MAX_PENDING_PINGS = 20
private const val MAX_DOUBLINGS = 4 // 1 s doubled four times is 16 s, past the 10 s cap

/** Wait before retry number [attempt] (1, 2, 4, 8, then 10 s). */
internal fun reconnectDelayMillis(attempt: Int): Long =
    (FIRST_RETRY_MILLIS shl (attempt - 1).coerceIn(0, MAX_DOUBLINGS)).coerceAtMost(MAX_RETRY_MILLIS)

/** The platform HTTP client (OkHttp on Android, Darwin on iOS, CIO on desktop) with WebSockets. */
internal expect fun liveHttpClient(): HttpClient

internal fun HttpClientConfig<*>.installLiveWebSockets() {
    install(WebSockets) { pingIntervalMillis = WS_PING_MILLIS }
}

internal fun JsonElement.stringField(key: String): String? =
    (this as? JsonObject)?.get(key)?.jsonPrimitive?.contentOrNull

internal fun JsonElement.longField(key: String): Long? = (this as? JsonObject)?.get(key)?.jsonPrimitive?.longOrNull

/**
 * The student's side of the live class. Optional by design (decision 22): practice never waits for
 * it, and when the teacher's server is missing it only retries in the background. It answers pings by
 * itself, so the teacher (or another student) can check that everyone is there.
 */
class LiveClient(
    private val scope: CoroutineScope,
    httpClient: () -> HttpClient = ::liveHttpClient,
) {
    private val http by lazy(httpClient)
    private val mutableStatus = MutableStateFlow<LiveStatus>(LiveStatus.Idle)
    private val mutableMessages =
        MutableSharedFlow<LiveMessage>(
            extraBufferCapacity = MESSAGE_BUFFER,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )
    private val pendingPings = MutableStateFlow<Map<Long, TimeMark>>(emptyMap())
    private var connection: Job? = null
    private var outbox: Channel<Outgoing>? = null
    private val results = ResultOutbox()

    /** The name given to the last [join]; null when not in a room. */
    var name: String? = null
        private set

    /** Where the last [join] went; null when not in a room. */
    var link: JoinLink? = null
        private set

    val status: StateFlow<LiveStatus> = mutableStatus.asStateFlow()
    val messages: SharedFlow<LiveMessage> = mutableMessages.asSharedFlow()

    /** Connects to [link] as [name] and stays connected (reconnecting quietly) until [leave]. */
    fun join(
        link: JoinLink,
        name: String,
    ) {
        leave()
        this.name = name
        this.link = link
        results.useRoom(link)
        connection = scope.launch { keepConnected(link, name) }
    }

    fun leave() {
        connection?.cancel()
        connection = null
        outbox = null
        name = null
        link = null
        mutableStatus.value = LiveStatus.Idle
    }

    /** Sends [envelope] if connected; returns false (and drops it) otherwise. */
    fun send(envelope: Envelope): Boolean = outbox?.trySend(Outgoing(envelope))?.isSuccess == true

    /**
     * Sends a finished attempt to the teacher. Unlike [send], it is not lost while offline: it waits
     * (once per attempt) and goes out after reconnecting to the same room. Joining another room
     * forgets what was waiting; the attempt is still in the phone's own history.
     */
    fun sendResult(result: ClassResult) {
        results.add(result)
        if (mutableStatus.value is LiveStatus.Connected) flushResults()
    }

    private fun flushResults() {
        results.pending.value.entries
            .forEach { (key, envelope) -> outbox?.trySend(Outgoing(envelope, key)) }
    }

    /** Pings [to] (one client id) or everyone in the room; their pongs arrive with the round trip time. */
    fun ping(to: String? = null): Boolean {
        val nonce = Random.nextLong()
        // Kept after the first pong: a ping to everyone gets one answer per participant.
        pendingPings.update { pings ->
            val added = pings + (nonce to TimeSource.Monotonic.markNow())
            if (added.size > MAX_PENDING_PINGS) added - added.keys.first() else added
        }
        return send(Envelope(MessageType.PING, buildJsonObject { put("nonce", nonce) }, to = to))
    }

    private suspend fun keepConnected(
        link: JoinLink,
        name: String,
    ) {
        var attempt = 0
        while (true) {
            mutableStatus.value = if (attempt == 0) LiveStatus.Connecting else LiveStatus.Retrying(attempt)
            if (connectOnce(link, name) == Outcome.WrongRoom) {
                mutableStatus.value = LiveStatus.WrongRoom
                return
            }
            attempt++
            delay(reconnectDelayMillis(attempt))
        }
    }

    // Whatever goes wrong (no network, no server, dropped socket) means "no teacher right now":
    // stay quiet and retry (decision 22). Cancellation still propagates.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun connectOnce(
        link: JoinLink,
        name: String,
    ): Outcome =
        try {
            session(link, name)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            Outcome.Lost
        }

    private suspend fun session(
        link: JoinLink,
        name: String,
    ): Outcome {
        var outcome = Outcome.Lost
        http.webSocket(
            host = link.host,
            port = link.port,
            path = LIVE_PATH,
            request = {
                url.parameters.append("room", link.room.digits)
                url.parameters.append("name", name)
            },
        ) {
            val box = Channel<Outgoing>(Channel.BUFFERED).also { outbox = it }
            val sender =
                launch {
                    for (out in box) {
                        // A result queued twice (flushed again before the first copy left) goes once.
                        if (out.resultKey != null && out.resultKey !in results.pending.value.entries) continue
                        send(Frame.Text(out.envelope.toJson()))
                        out.resultKey?.let(results::sent)
                    }
                }
            try {
                for (frame in incoming) {
                    if (frame is Frame.Text) Envelope.fromJson(frame.readText())?.let(::receive)
                }
            } finally {
                sender.cancel()
                box.close()
                if (outbox === box) outbox = null
            }
            if (closeReason.await()?.code == CloseReason.Codes.VIOLATED_POLICY.code) outcome = Outcome.WrongRoom
        }
        return outcome
    }

    private fun receive(envelope: Envelope) {
        var roundTrip: Long? = null
        when (envelope.type) {
            MessageType.WELCOME ->
                envelope.payload.stringField("clientId")?.let {
                    mutableStatus.value = LiveStatus.Connected(it)
                    flushResults()
                }
            MessageType.PING -> send(Envelope(MessageType.PONG, envelope.payload, to = envelope.from))
            MessageType.PONG -> roundTrip = takeRoundTrip(envelope.payload.longField("nonce"))
        }
        mutableMessages.tryEmit(LiveMessage(envelope, roundTrip))
    }

    private fun takeRoundTrip(nonce: Long?): Long? =
        nonce?.let { pendingPings.value[it] }?.elapsedNow()?.inWholeMilliseconds

    private enum class Outcome { Lost, WrongRoom }

    /** One message for the socket; [resultKey] marks a queued result, cleared once written. */
    private class Outgoing(
        val envelope: Envelope,
        val resultKey: String? = null,
    )
}
