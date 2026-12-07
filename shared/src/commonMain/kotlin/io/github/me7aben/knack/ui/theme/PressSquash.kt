package io.github.me7aben.knack.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

private const val PRESSED_SCALE = 0.94f

/**
 * Clickable without the rectangular ripple: the element squashes a little under the finger
 * instead, so the feedback keeps the shape of a drawn object (the buddy, a coin).
 */
@Composable
internal fun Modifier.squashClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    return graphicsLayer {
        val squash = if (pressed) PRESSED_SCALE else 1f
        scaleX = squash
        scaleY = squash
    }.clickable(touch, indication = null, enabled = enabled, onClickLabel = onClickLabel, onClick = onClick)
}
