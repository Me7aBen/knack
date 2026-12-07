package io.github.me7aben.knack.ui.feedback

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToneSynthTest {
    private fun ByteArray.ascii(
        from: Int,
        length: Int,
    ) = (from..<from + length).map { this[it].toInt().toChar() }.joinToString("")

    private fun ByteArray.int32(at: Int) = (0..<4).sumOf { (this[at + it].toInt() and 0xFF) shl (8 * it) }

    @Test
    fun samplesLastAsLongAsTheTonesAndGaps() {
        val samples = ToneSynth.samples(listOf(Tone(440.0, 100, gapMillis = 50), Tone(880.0, 100)))
        assertEquals(ToneSynth.SAMPLE_RATE * 250 / 1000, samples.size)
    }

    @Test
    fun toneStartsAndEndsSilentWithoutClipping() {
        val samples = ToneSynth.samples(listOf(Tone(440.0, 100, volume = 1.0)))
        assertEquals(0, samples.first().toInt())
        assertTrue(abs(samples.last().toInt()) < 50, "tail should fade out, was ${samples.last()}")
        assertTrue(samples.all { it in Short.MIN_VALUE..Short.MAX_VALUE })
        assertTrue(samples.maxOf { abs(it.toInt()) } > Short.MAX_VALUE / 2, "full volume should be loud")
    }

    @Test
    fun wavHeaderDescribesMono16BitPcm() {
        val wav = ToneSynth.wav(listOf(Tone(440.0, 50)))
        val dataBytes = ToneSynth.SAMPLE_RATE * 50 / 1000 * 2
        assertEquals("RIFF", wav.ascii(0, 4))
        assertEquals("WAVE", wav.ascii(8, 4))
        assertEquals("fmt ", wav.ascii(12, 4))
        assertEquals("data", wav.ascii(36, 4))
        assertEquals(ToneSynth.HEADER_BYTES + dataBytes, wav.size)
        assertEquals(wav.size - 8, wav.int32(4))
        assertEquals(ToneSynth.SAMPLE_RATE, wav.int32(24))
        assertEquals(dataBytes, wav.int32(40))
    }

    @Test
    fun everyEventHasAShortSound() {
        for (event in FeedbackEvent.entries) {
            val millis = ToneSynth.samples(event.tones).size * 1000 / ToneSynth.SAMPLE_RATE
            val allowed = if (event.isOngoing) 5..60 else 50..700
            assertTrue(millis in allowed, "$event lasts $millis ms")
        }
    }

    @Test
    fun ongoingSoundsStayQuieterThanVerdicts() {
        fun peak(event: FeedbackEvent) = ToneSynth.samples(event.tones).maxOf { abs(it.toInt()) }
        val loudestOngoing = FeedbackEvent.entries.filter { it.isOngoing }.maxOf(::peak)
        val quietestVerdict = FeedbackEvent.entries.filterNot { it.isOngoing }.minOf(::peak)
        assertTrue(loudestOngoing < quietestVerdict, "ticks must not drown out verdicts")
    }
}
