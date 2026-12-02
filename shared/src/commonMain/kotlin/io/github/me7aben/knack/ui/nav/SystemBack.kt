package io.github.me7aben.knack.ui.nav

import androidx.compose.runtime.Composable

/**
 * Runs [onBack] on the system back gesture or button while [enabled]. Only Android has one; on iOS
 * and the desktop it does nothing.
 */
@Composable
internal expect fun SystemBack(
    enabled: Boolean,
    onBack: () -> Unit,
)
