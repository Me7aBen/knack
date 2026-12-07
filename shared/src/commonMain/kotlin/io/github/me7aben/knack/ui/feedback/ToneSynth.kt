package io.github.me7aben.knack.ui.feedback

import kotlin.math.PI
import kotlin.math.sign
import kotlin.math.sin

/** Shape of a synthesized tone. */
internal enum class Wave { Sine, Square }

/** One note: [hz] for [millis], then [gapMillis] of silence. [volume] goes from 0 to 1. */
internal data class Tone(
    val hz: Double,
    val millis: Int,
    val gapMillis: Int = 0,
    val volume: Double = DEFAULT_VOLUME,
    val wave: Wave = Wave.Sine,
)

private const val DEFAULT_VOLUME = 0.4
private const val ATTACK_MILLIS = 5
private const val MILLIS_PER_SECOND = 1000
private const val RIFF_PREAMBLE_BYTES = 8
private const val FMT_CHUNK_BYTES = 16
private const val PCM_FORMAT: Short = 1
private const val MONO: Short = 1

/**
 * Builds the feedback sounds in code: short tones with a fast attack and a smooth decay, as 16-bit
 * mono PCM wrapped in a WAV file. No audio files are shipped, so every sound is the project's own.
 */
internal object ToneSynth {
    const val SAMPLE_RATE = 22_050
    const val HEADER_BYTES = 44

    fun samples(tones: List<Tone>): ShortArray {
        val out = ArrayList<Short>()
        for (tone in tones) {
            val count = SAMPLE_RATE * tone.millis / MILLIS_PER_SECOND
            val attack = minOf(SAMPLE_RATE * ATTACK_MILLIS / MILLIS_PER_SECOND, count)
            for (i in 0..<count) {
                val phase = 2 * PI * tone.hz * i / SAMPLE_RATE
                val raw = if (tone.wave == Wave.Sine) sin(phase) else sign(sin(phase))
                val envelope =
                    if (i < attack) {
                        i.toDouble() / attack
                    } else {
                        val rest = 1 - (i - attack).toDouble() / (count - attack)
                        rest * rest
                    }
                out += (raw * envelope * tone.volume * Short.MAX_VALUE).toInt().toShort()
            }
            repeat(SAMPLE_RATE * tone.gapMillis / MILLIS_PER_SECOND) { out += 0 }
        }
        return out.toShortArray()
    }

    fun wav(tones: List<Tone>): ByteArray {
        val pcm = samples(tones)
        val dataBytes = pcm.size * Short.SIZE_BYTES
        val out = ByteWriter(HEADER_BYTES + dataBytes)
        out.ascii("RIFF")
        out.int32(HEADER_BYTES - RIFF_PREAMBLE_BYTES + dataBytes)
        out.ascii("WAVE")
        out.ascii("fmt ")
        out.int32(FMT_CHUNK_BYTES)
        out.int16(PCM_FORMAT)
        out.int16(MONO)
        out.int32(SAMPLE_RATE)
        out.int32(SAMPLE_RATE * Short.SIZE_BYTES)
        out.int16(Short.SIZE_BYTES.toShort())
        out.int16(Short.SIZE_BITS.toShort())
        out.ascii("data")
        out.int32(dataBytes)
        for (sample in pcm) out.int16(sample)
        return out.bytes
    }
}

/** Little-endian writer for the WAV header and samples. */
private class ByteWriter(
    size: Int,
) {
    val bytes = ByteArray(size)
    private var position = 0

    fun ascii(text: String) {
        for (char in text) bytes[position++] = char.code.toByte()
    }

    fun int32(value: Int) = repeat(Int.SIZE_BYTES) { bytes[position++] = (value shr (it * Byte.SIZE_BITS)).toByte() }

    fun int16(value: Short) =
        repeat(Short.SIZE_BYTES) { bytes[position++] = (value.toInt() shr (it * Byte.SIZE_BITS)).toByte() }
}
