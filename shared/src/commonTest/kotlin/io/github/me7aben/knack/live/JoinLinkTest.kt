package io.github.me7aben.knack.live

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class JoinLinkTest {
    private val room = RoomCode.parse("0427")!!

    @Test
    fun linkRoundTrips() {
        val link = JoinLink("192.168.1.20", 8765, room, name = "Ana María & Co")
        val uri = link.toUri()
        assertEquals("knack://live?host=192.168.1.20&port=8765&room=0427&name=Ana%20Mar%C3%ADa%20%26%20Co", uri)
        assertEquals(link, JoinLink.parse(uri))
    }

    @Test
    fun nameIsOptional() {
        assertEquals(JoinLink("10.0.2.2", 8765, room), JoinLink.parse("knack://live?host=10.0.2.2&port=8765&room=0427"))
        assertEquals("Ana B", JoinLink.parse("knack://live?host=h&port=1&room=0427&name=Ana+B")?.name)
    }

    @Test
    fun brokenLinksAreNull() {
        val broken =
            listOf(
                "https://live?host=h&port=1&room=0427",
                "knack://live?host=h&port=1",
                "knack://live?host=h&port=0&room=0427",
                "knack://live?host=h&port=70000&room=0427",
                "knack://live?host=a b&port=1&room=0427",
                "knack://live?host=h&port=x&room=0427",
                "knack://live?host=h%2&port=1&room=0427",
            )
        for (link in broken) {
            assertNull(JoinLink.parse(link), link)
        }
    }

    @Test
    fun aBrokenNameIsDroppedButTheStudentCanStillJoin() {
        assertEquals(JoinLink("h", 1, room), JoinLink.parse("knack://live?host=h&port=1&room=0427&name=%E"))
    }
}
