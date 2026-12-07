package io.github.me7aben.knack.live

/**
 * Everything a student needs to join: the teacher's address, port and room code (and, optionally,
 * the name to show). It travels as `knack://live?host=192.168.1.20&port=8765&room=0427`, the text of
 * the QR code on the teacher's screen and the link that opens the app.
 */
data class JoinLink(
    val host: String,
    val port: Int,
    val room: RoomCode,
    val name: String? = null,
) {
    fun toUri(): String =
        buildString {
            append(PREFIX).append("?host=").append(encodeQueryValue(host))
            append("&port=").append(port)
            append("&room=").append(room.digits)
            name?.let { append("&name=").append(encodeQueryValue(it)) }
        }

    companion object {
        const val PREFIX = "knack://live"
        const val DEFAULT_PORT = 8765
        private const val MAX_PORT = 65_535

        /** The link in [uri], or null if it is not a valid `knack://live` link. */
        fun parse(uri: String): JoinLink? {
            val query = uri.trim().takeIf { it.startsWith("$PREFIX?") }?.substringAfter('?') ?: return null
            val params =
                query
                    .split('&')
                    .mapNotNull { pair -> pair.split('=', limit = 2).takeIf { it.size == 2 } }
                    .associate { (key, value) -> key to (decodeQueryValue(value) ?: "") }
            val host = params["host"]?.takeIf(::isValidHost)
            val port = params["port"]?.toIntOrNull()?.takeIf { it in 1..MAX_PORT }
            val room = RoomCode.parse(params["room"])
            return if (host == null || port == null || room == null) {
                null
            } else {
                JoinLink(host, port, room, params["name"]?.takeIf { it.isNotBlank() })
            }
        }

        fun isValidHost(host: String): Boolean = host.isNotBlank() && host.none { it.isWhitespace() || it in "/?#@[]" }
    }
}

private const val HEX = "0123456789ABCDEF"
private const val NIBBLE = 4
private const val LOW_NIBBLE = 0xF
private const val BYTE_MASK = 0xFF
private const val RADIX_16 = 16
private const val ESCAPE_LENGTH = 3 // "%" plus two hex digits

private fun isUnreserved(c: Char) = c in 'a'..'z' || c in 'A'..'Z' || c in '0'..'9' || c in "-._~"

/** Percent-encodes a query value as UTF-8; ASCII letters, digits and `-._~` stay as they are. */
internal fun encodeQueryValue(value: String): String =
    buildString {
        for (byte in value.encodeToByteArray()) {
            val b = byte.toInt() and BYTE_MASK
            val c = b.toChar()
            if (isUnreserved(c)) append(c) else append('%').append(HEX[b shr NIBBLE]).append(HEX[b and LOW_NIBBLE])
        }
    }

/** Decodes a percent-encoded query value ("+" is a space); null if the encoding is broken. */
internal fun decodeQueryValue(value: String): String? {
    val bytes = ArrayList<Byte>()
    var i = 0
    while (i < value.length) {
        when (val c = value[i]) {
            '%' -> {
                val hex = value.substring(i + 1, minOf(i + ESCAPE_LENGTH, value.length))
                bytes += (hex.takeIf { it.length == ESCAPE_LENGTH - 1 }?.toIntOrNull(RADIX_16) ?: return null).toByte()
                i += ESCAPE_LENGTH
            }
            '+' -> {
                bytes += ' '.code.toByte()
                i++
            }
            else -> {
                for (byte in c.toString().encodeToByteArray()) bytes += byte
                i++
            }
        }
    }
    return bytes.toByteArray().decodeToString()
}
