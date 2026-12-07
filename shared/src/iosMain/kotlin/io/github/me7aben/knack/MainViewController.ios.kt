package io.github.me7aben.knack

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import io.github.me7aben.knack.live.IncomingLinks
import platform.UIKit.UIViewController

/**
 * Entry point used by the iOS app (see iosApp/iosApp/ContentView.swift). The screens keep their own
 * fields above the keyboard (through the IME insets, as on Android), so the view is not shifted too.
 */
@Suppress("FunctionNaming", "ktlint:standard:function-naming")
fun MainViewController(): UIViewController =
    ComposeUIViewController(configure = { onFocusBehavior = OnFocusBehavior.DoNothing }) { App() }

/**
 * A `knack://live` link opened the app (the teacher's QR code, see iosApp/iosApp/iOSApp.swift):
 * the join card shows it. Returns false for any other URL.
 */
fun openJoinLink(url: String): Boolean = IncomingLinks.offer(url)
