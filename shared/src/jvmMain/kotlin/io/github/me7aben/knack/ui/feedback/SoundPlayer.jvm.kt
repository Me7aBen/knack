package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.io.ByteArrayInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.Clip

/** javax.sound player. Without an audio device (CI, some servers) it stays silent. */
private class JvmSoundPlayer(
    private val custom: Map<FeedbackEvent, ByteArray>,
) : SoundPlayer {
    private val clips = mutableMapOf<FeedbackEvent, Clip?>()

    override fun play(event: FeedbackEvent) {
        val clip = clips.getOrPut(event) { load(event) } ?: return
        clip.stop()
        clip.framePosition = 0
        clip.start()
    }

    private fun load(event: FeedbackEvent): Clip? =
        runCatching {
            AudioSystem.getClip().apply {
                open(AudioSystem.getAudioInputStream(ByteArrayInputStream(custom.soundFor(event))))
            }
        }.getOrNull()

    override fun release() {
        for (clip in clips.values) clip?.close()
        clips.clear()
    }
}

/** The system property that turns every sound off when set to `off` (the test tasks set it). */
internal const val SOUND_PROPERTY = "knack.sound"

@Composable
internal actual fun rememberSoundPlayer(custom: Map<FeedbackEvent, ByteArray>): SoundPlayer =
    remember(custom) { if (System.getProperty(SOUND_PROPERTY) == "off") SilentSoundPlayer else JvmSoundPlayer(custom) }
