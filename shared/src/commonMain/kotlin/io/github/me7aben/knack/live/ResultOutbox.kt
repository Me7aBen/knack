package io.github.me7aben.knack.live

import io.github.me7aben.knack.results.ResultRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Results waiting to reach the teacher of one room. A result finished while the phone was offline
 * stays here and goes out again after reconnecting to the same room; joining another room forgets
 * them (they still live in the phone's own history). One entry per attempt: queuing the same attempt
 * twice keeps a single copy. Kept in memory only; thread-safe, since the socket writes from its own
 * coroutine.
 */
internal class ResultOutbox {
    private val state = MutableStateFlow(Queue(room = null, entries = emptyMap()))

    /** The envelopes still to send, oldest first, keyed by [attemptKey]. */
    val pending: StateFlow<Queue> = state.asStateFlow()

    /** Keeps the queue when [link] is the room it belongs to; otherwise starts an empty one for it. */
    fun useRoom(link: JoinLink) {
        val room = RoomKey.of(link)
        state.update { if (it.room == room) it else Queue(room, emptyMap()) }
    }

    /** Queues [result] (once per attempt) and returns its key. */
    fun add(result: ClassResult): String {
        val key = attemptKey(result.record)
        val envelope = result.toEnvelope()
        state.update { if (key in it.entries) it else it.copy(entries = it.entries + (key to envelope)) }
        return key
    }

    /** The teacher's socket took [key]: it no longer needs sending. */
    fun sent(key: String) = state.update { it.copy(entries = it.entries - key) }

    data class Queue(
        val room: RoomKey?,
        val entries: Map<String, Envelope>,
    )

    /** The room a queue belongs to: the same address, port and code (the learner's name does not matter). */
    data class RoomKey(
        val host: String,
        val port: Int,
        val room: String,
    ) {
        companion object {
            fun of(link: JoinLink) = RoomKey(link.host, link.port, link.room.digits)
        }
    }

    companion object {
        /** One attempt: the same kit, start time and answers. */
        fun attemptKey(record: ResultRecord): String =
            "${record.procedureId}|${record.mode}|${record.startedAtMillis}|${record.traceHash}"
    }
}
