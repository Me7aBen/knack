package io.github.me7aben.knack.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import io.github.me7aben.knack.live.IncomingLinks
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LinkInbox
import kotlinx.coroutines.flow.filterNotNull

/** Hands each join link that opened the app (a scanned QR code, a tapped link) to [onLink], once. */
@Composable
fun ReceiveJoinLinks(
    inbox: LinkInbox = IncomingLinks,
    onLink: (JoinLink) -> Unit,
) {
    val current by rememberUpdatedState(onLink)
    LaunchedEffect(inbox) {
        inbox.pending.filterNotNull().collect { link ->
            inbox.consume(link)
            current(link)
        }
    }
}
