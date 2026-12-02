package io.github.me7aben.knack.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.me7aben.knack.android.xr.SpatialApp
import io.github.me7aben.knack.live.IncomingLinks

/**
 * The only activity. A `knack://live` link (the teacher's QR code) starts it or, with `singleTask`,
 * reaches the running one; either way the link goes to the shared inbox and the app shows the join card.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // After a rotation the same intent comes back; the link was already handled.
        if (savedInstanceState == null) IncomingLinks.offer(intent?.dataString)
        setContent { SpatialApp(activity = this) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        IncomingLinks.offer(intent.dataString)
    }
}
