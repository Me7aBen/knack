package io.github.me7aben.knack.ui.feedback

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.usePinned
import platform.AVFAudio.AVAudioPlayer
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryAmbient
import platform.AVFAudio.setActive
import platform.Foundation.NSData
import platform.Foundation.create

/** AVAudioPlayer player. The ambient category respects the silent switch and mixes with other audio. */
@OptIn(ExperimentalForeignApi::class)
private class IosSoundPlayer(
    private val custom: Map<FeedbackEvent, ByteArray>,
) : SoundPlayer {
    private val players = mutableMapOf<FeedbackEvent, AVAudioPlayer?>()

    init {
        AVAudioSession.sharedInstance().setCategory(AVAudioSessionCategoryAmbient, error = null)
        AVAudioSession.sharedInstance().setActive(true, error = null)
    }

    override fun play(event: FeedbackEvent) {
        val player =
            players.getOrPut(event) {
                AVAudioPlayer(data = custom.soundFor(event).toNSData(), error = null).also { it.prepareToPlay() }
            } ?: return
        player.currentTime = 0.0
        player.play()
    }

    override fun release() {
        for (player in players.values) player?.stop()
        players.clear()
    }
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { NSData.create(bytes = it.addressOf(0), length = size.convert()) }

@Composable
internal actual fun rememberSoundPlayer(custom: Map<FeedbackEvent, ByteArray>): SoundPlayer =
    remember(custom) { IosSoundPlayer(custom) }
