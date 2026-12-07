package io.github.me7aben.knack.live

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RoomCodeTest {
    @Test
    fun fourDigitsAreACodeAndLeadingZerosStay() {
        assertEquals("0427", RoomCode.parse("0427")?.digits)
        assertEquals("0427", RoomCode.parse("  0427 ")?.digits, "spaces around are ignored")
    }

    @Test
    fun anythingElseIsNotACode() {
        for (code in listOf(null, "", "427", "04271", "04a7", "04 7", "-427", "٠٤٢٧")) {
            assertNull(RoomCode.parse(code), "'$code' should not be a room code")
        }
    }

    @Test
    fun randomCodesAreAlwaysFourDigits() {
        val random = Random(42)
        repeat(500) {
            val code = RoomCode.random(random)
            assertEquals(RoomCode.LENGTH, code.digits.length)
            assertNotNull(RoomCode.parse(code.digits))
        }
        val codes = (1..200).map { RoomCode.random(random).digits }.toSet()
        assertTrue(codes.size > 150, "codes should vary, got ${codes.size} distinct")
    }
}
