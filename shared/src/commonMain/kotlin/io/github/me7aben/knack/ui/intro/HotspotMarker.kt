package io.github.me7aben.knack.ui.intro

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.intro_point
import io.github.me7aben.knack.resources.intro_point_seen
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.prefersReducedMotion
import io.github.me7aben.knack.ui.theme.squashClickable
import org.jetbrains.compose.resources.stringResource

/** The touch target of a marker: the dot is smaller, the finger gets 48 dp. */
internal val MarkerTouch = 48.dp
private val MarkerDot = 27.dp

/**
 * A numbered point on the model, or in the list of points. Brass and pulsing until it is opened,
 * paper once seen; the open one has a brass ring.
 */
@Composable
internal fun HotspotMarker(
    number: Int,
    label: String,
    seen: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    val pulse = if (seen || prefersReducedMotion()) null else rememberPulse()
    val description = stringResource(if (seen) Res.string.intro_point_seen else Res.string.intro_point, number, label)
    Box(
        modifier
            .size(MarkerTouch)
            .squashClickable(onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) { drawMarker(bench, seen, selected, pulse?.value) }
        Text(
            number.toString(),
            style = KnackTheme.type.smallBold,
            color = if (seen) bench.onPaperMuted else bench.onBrass,
        )
    }
}

@Composable
private fun rememberPulse(): State<Float> =
    rememberInfiniteTransition().animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(PULSE_MILLIS), RepeatMode.Restart),
    )

private fun DrawScope.drawMarker(
    bench: BenchColors,
    seen: Boolean,
    selected: Boolean,
    pulse: Float?,
) {
    val dot = MarkerDot.toPx() / 2 * if (selected) SELECTED_SCALE else 1f
    val edge = size.minDimension / 2
    pulse?.let { drawCircle(bench.brass.copy(alpha = (1f - it) * PULSE_ALPHA), dot + it * (edge - dot)) }
    val shadow = 2.dp.toPx()
    drawCircle(Color.Black.copy(alpha = SHADOW_ALPHA), dot, center + Offset(shadow, shadow))
    drawCircle(if (seen) bench.paper else bench.brassButton, dot)
    drawCircle(bench.ink, dot, style = Stroke(2.5.dp.toPx()))
    if (selected) {
        drawCircle(
            bench.brass,
            (dot + 4.dp.toPx()).coerceAtMost(edge - 2.dp.toPx()),
            style = Stroke(3.dp.toPx()),
        )
    }
}

private const val PULSE_MILLIS = 1_400
private const val PULSE_ALPHA = 0.7f
private const val SHADOW_ALPHA = 0.3f
private const val SELECTED_SCALE = 1.12f
