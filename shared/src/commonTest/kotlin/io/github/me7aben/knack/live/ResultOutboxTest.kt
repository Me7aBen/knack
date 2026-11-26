package io.github.me7aben.knack.live

import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.results.ResultsFixtures
import io.github.me7aben.knack.scoring.GradeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ResultOutboxTest {
    private val room = JoinLink("192.168.1.20", JoinLink.DEFAULT_PORT, RoomCode.parse("0427")!!)

    private fun result(startedAt: Long = 1_000L): ClassResult {
        val state = ResultsFixtures.hintAndMistake()
        val record = ResultRecord.from(state, "Lucía", GradeScale.Twenty).copy(startedAtMillis = startedAt)
        return ClassResult.of(state, record)
    }

    private fun ResultOutbox.waiting() = pending.value.entries

    @Test
    fun aResultWaitsUntilTheSocketTakesIt() {
        val outbox = ResultOutbox().apply { useRoom(room) }
        val key = outbox.add(result())

        assertEquals(listOf(key), outbox.waiting().keys.toList())
        assertEquals(result(), outbox.waiting().getValue(key).classResult())
        outbox.sent(key)
        assertTrue(outbox.waiting().isEmpty())
    }

    @Test
    fun theSameAttemptIsQueuedOnce() {
        val outbox = ResultOutbox().apply { useRoom(room) }
        val first = outbox.add(result())
        val again = outbox.add(result())
        val other = outbox.add(result(startedAt = 2_000L))

        assertEquals(first, again)
        assertEquals(listOf(first, other), outbox.waiting().keys.toList(), "oldest first")
    }

    @Test
    fun reconnectingToTheSameRoomKeepsTheQueue() {
        val outbox = ResultOutbox().apply { useRoom(room) }
        val key = outbox.add(result())

        outbox.useRoom(room.copy(name = "Lucía"))
        assertEquals(setOf(key), outbox.waiting().keys, "the learner's name is not part of the room")
    }

    @Test
    fun anotherRoomStartsEmpty() {
        val outbox = ResultOutbox().apply { useRoom(room) }
        outbox.add(result())

        outbox.useRoom(room.copy(room = RoomCode.parse("9999")!!))
        assertTrue(outbox.waiting().isEmpty())
        outbox.add(result())
        outbox.useRoom(room.copy(port = 9000))
        assertTrue(outbox.waiting().isEmpty())
    }

    @Test
    fun sentForAnUnknownKeyChangesNothing() {
        val outbox = ResultOutbox().apply { useRoom(room) }
        val key = outbox.add(result())

        outbox.sent("nope")
        assertEquals(setOf(key), outbox.waiting().keys)
    }
}
