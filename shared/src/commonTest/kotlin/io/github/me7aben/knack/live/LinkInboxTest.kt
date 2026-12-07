package io.github.me7aben.knack.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LinkInboxTest {
    private val room = RoomCode.parse("0427")!!

    /** The text of the teacher's QR code, exactly as the room builds it. */
    private val qr = JoinLink("192.168.1.20", JoinLink.DEFAULT_PORT, room).toUri()

    @Test
    fun theQRCodeOfTheRoomArrivesAsItsJoinLink() {
        val inbox = LinkInbox()
        assertTrue(inbox.offer(qr))
        assertEquals(JoinLink("192.168.1.20", JoinLink.DEFAULT_PORT, room), inbox.pending.value)
        assertNull(inbox.pending.value?.name, "the room's QR code has no name: the app asks for it")
    }

    @Test
    fun aLinkWithTheNameIsReadyToJoin() {
        val inbox = LinkInbox()
        inbox.offer(JoinLink("10.0.2.2", 8765, room, name = "Lucía").toUri())
        assertEquals("Lucía", inbox.pending.value?.name)
    }

    @Test
    fun otherTextIsIgnoredAndKeepsWhatWasPending() {
        val inbox = LinkInbox()
        for (link in listOf(null, "", "https://example.com", "knack://live?host=h&port=1")) {
            assertFalse(inbox.offer(link), link.toString())
        }
        assertNull(inbox.pending.value)
        inbox.offer(qr)
        assertFalse(inbox.offer("knack://other"))
        assertEquals(JoinLink.parse(qr), inbox.pending.value)
    }

    @Test
    fun aLinkIsHandledOnce() {
        val inbox = LinkInbox()
        inbox.offer(qr)
        inbox.consume(inbox.pending.value!!)
        assertNull(inbox.pending.value)
    }

    @Test
    fun aNewerLinkSurvivesConsumingTheOlderOne() {
        val inbox = LinkInbox()
        inbox.offer(qr)
        val older = inbox.pending.value!!
        val newer = JoinLink("192.168.1.30", 9000, RoomCode.parse("1234")!!)
        inbox.offer(newer.toUri())
        inbox.consume(older)
        assertEquals(newer, inbox.pending.value)
    }
}
