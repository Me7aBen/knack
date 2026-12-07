@file:Suppress("MagicNumber") // SHA-1 and UUID bit layouts: the numbers are the published algorithms.

package io.github.me7aben.knack.results

/**
 * SHA-1 (FIPS 180-4) in pure Kotlin, so every platform hashes the same bytes the same way without
 * platform crypto. It is used to fingerprint a trace and to derive name-based UUIDs, never for
 * security: SHA-1 is not collision resistant against an attacker, which does not matter here.
 */
internal object Sha1 {
    private const val BLOCK_BYTES = 64
    private const val LENGTH_BYTES = 8
    private const val ROUNDS = 80

    fun digest(input: ByteArray): ByteArray {
        val paddedSize = ((input.size + LENGTH_BYTES) / BLOCK_BYTES + 1) * BLOCK_BYTES
        val message = input.copyOf(paddedSize)
        message[input.size] = 0x80.toByte()
        val bitLength = input.size.toLong() * 8
        for (i in 0..<LENGTH_BYTES) message[paddedSize - 1 - i] = (bitLength ushr (8 * i)).toByte()

        val h = intArrayOf(0x67452301, 0xEFCDAB89.toInt(), 0x98BADCFE.toInt(), 0x10325476, 0xC3D2E1F0.toInt())
        val w = IntArray(ROUNDS)
        for (block in 0..<paddedSize step BLOCK_BYTES) {
            for (i in 0..<16) w[i] = readInt(message, block + 4 * i)
            for (i in 16..<ROUNDS) w[i] = (w[i - 3] xor w[i - 8] xor w[i - 14] xor w[i - 16]).rotateLeft(1)
            compress(h, w)
        }
        return ByteArray(20) { (h[it / 4] ushr (24 - 8 * (it % 4))).toByte() }
    }

    private fun compress(
        h: IntArray,
        w: IntArray,
    ) {
        var a = h[0]
        var b = h[1]
        var c = h[2]
        var d = h[3]
        var e = h[4]
        for (i in 0..<ROUNDS) {
            val f =
                when (i / 20) {
                    0 -> (b and c) or (b.inv() and d)
                    2 -> (b and c) or (b and d) or (c and d)
                    else -> b xor c xor d
                }
            val k = ROUND_CONSTANTS[i / 20]
            val t = a.rotateLeft(5) + f + e + k + w[i]
            e = d
            d = c
            c = b.rotateLeft(30)
            b = a
            a = t
        }
        h[0] += a
        h[1] += b
        h[2] += c
        h[3] += d
        h[4] += e
    }

    private fun readInt(
        bytes: ByteArray,
        at: Int,
    ): Int =
        ((bytes[at].toInt() and 0xff) shl 24) or
            ((bytes[at + 1].toInt() and 0xff) shl 16) or
            ((bytes[at + 2].toInt() and 0xff) shl 8) or
            (bytes[at + 3].toInt() and 0xff)

    private val ROUND_CONSTANTS = intArrayOf(0x5A827999, 0x6ED9EBA1, 0x8F1BBCDC.toInt(), 0xCA62C1D6.toInt())
}

/** Lowercase hexadecimal, two characters per byte. */
internal fun ByteArray.toHex(): String = joinToString("") { (it.toInt() and 0xff).toString(16).padStart(2, '0') }

/**
 * Name-based UUIDs, version 5 (RFC 9562 §5.5): SHA-1 of the namespace bytes followed by the UTF-8
 * name, first 16 bytes, with the version and variant bits set. The same namespace and name always give
 * the same UUID, on every platform, which keeps exports reproducible.
 */
internal object Uuid5 {
    /** The RFC 9562 namespace for names that are URLs. */
    const val NAMESPACE_URL = "6ba7b811-9dad-11d1-80b4-00c04fd430c8"

    fun of(
        namespace: String,
        name: String,
    ): String {
        val hash = Sha1.digest(parse(namespace) + name.encodeToByteArray())
        val bytes = hash.copyOf(16)
        bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x50).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
        val hex = bytes.toHex()
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-" +
            "${hex.substring(16, 20)}-${hex.substring(20)}"
    }

    private fun parse(uuid: String): ByteArray {
        val hex = uuid.replace("-", "")
        require(hex.length == 32) { "Not a UUID: $uuid" }
        return ByteArray(16) { hex.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
    }
}

/** Writes epoch milliseconds the way xAPI and spreadsheets expect: ISO 8601, UTC, millisecond precision. */
internal object IsoTime {
    private const val MILLIS_PER_DAY = 86_400_000L

    /** 0 → "1970-01-01T00:00:00.000Z". */
    fun utc(epochMillis: Long): String {
        val days = epochMillis.floorDiv(MILLIS_PER_DAY)
        val ms = epochMillis.mod(MILLIS_PER_DAY)
        val (year, month, day) = civilFromDays(days)
        val hours = ms / 3_600_000
        val minutes = ms / 60_000 % 60
        val seconds = ms / 1_000 % 60
        return "${pad(year, 4)}-${pad(month, 2)}-${pad(day, 2)}T" +
            "${pad(hours, 2)}:${pad(minutes, 2)}:${pad(seconds, 2)}.${pad(ms % 1_000, 3)}Z"
    }

    /** An ISO 8601 duration in seconds with up to two decimals, as xAPI recommends: 7250 → "PT7.25S". */
    fun duration(millis: Long): String {
        val centis = millis.coerceAtLeast(0) / 10
        val whole = centis / 100
        val fraction = centis % 100
        return if (fraction == 0L) "PT${whole}S" else "PT$whole.${pad(fraction, 2).trimEnd('0')}S"
    }

    /** Days since 1970-01-01 to a proleptic Gregorian date (H. Hinnant's `civil_from_days`). */
    private fun civilFromDays(daysSinceEpoch: Long): Triple<Long, Long, Long> {
        val z = daysSinceEpoch + 719_468
        val era = z.floorDiv(146_097)
        val dayOfEra = z - era * 146_097
        val yearOfEra = (dayOfEra - dayOfEra / 1_460 + dayOfEra / 36_524 - dayOfEra / 146_096) / 365
        val dayOfYear = dayOfEra - (365 * yearOfEra + yearOfEra / 4 - yearOfEra / 100)
        val mp = (5 * dayOfYear + 2) / 153
        val day = dayOfYear - (153 * mp + 2) / 5 + 1
        val month = if (mp < 10) mp + 3 else mp - 9
        val year = yearOfEra + era * 400 + if (month <= 2) 1 else 0
        return Triple(year, month, day)
    }

    private fun pad(
        value: Long,
        width: Int,
    ): String = value.toString().padStart(width, '0')
}
