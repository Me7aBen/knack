package io.github.me7aben.knack.live

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Join links handed over by the platform: the teacher's QR code scanned with the camera, or a
 * `knack://live` link tapped anywhere. The platform [offer]s the raw text; the app takes the latest
 * valid link from [pending] and [consume]s it once its join card shows it.
 */
class LinkInbox {
    private val latest = MutableStateFlow<JoinLink?>(null)

    /** The newest join link not yet handled, or null. */
    val pending: StateFlow<JoinLink?> = latest.asStateFlow()

    /** Keeps [uri] if it is a valid join link (replacing an older one) and says whether it was. */
    fun offer(uri: String?): Boolean {
        val link = uri?.let(JoinLink::parse) ?: return false
        latest.value = link
        return true
    }

    /** Marks [link] as handled; a newer link that arrived meanwhile stays pending. */
    fun consume(link: JoinLink) {
        latest.compareAndSet(link, null)
    }
}

/** The app's inbox, filled by the Android activity and the iOS app when a join link opens Knack. */
val IncomingLinks = LinkInbox()
