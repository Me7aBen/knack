package io.github.me7aben.knack.ui.nav

import androidx.compose.runtime.Composable

@Composable
internal actual fun SystemBack(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    // No system back here: the screens have their own close buttons.
}
