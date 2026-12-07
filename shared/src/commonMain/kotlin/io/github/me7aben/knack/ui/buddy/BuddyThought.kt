package io.github.me7aben.knack.ui.buddy

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import kotlinx.coroutines.delay

/** Longest idea the bubble holds; longer texts belong on screen, not in the buddy's head. */
const val THOUGHT_MAX_CHARS = 60

private const val DOT_STAGGER_MILLIS = 90
private const val CARD_DELAY_MILLIS = 260L
private const val DEFAULT_SHOW_MILLIS = 6_000L
private const val START_SCALE = 0.8f

/**
 * An idea that rises from the buddy: three dots and a short paper card (at most
 * [THOUGHT_MAX_CHARS] characters, with an optional [actionLabel]). It goes away on its own after
 * [showMillis] or when tapped; [onDismiss] is called either way. Place it above the buddy.
 */
@Composable
fun BuddyThought(
    text: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    showMillis: Long = DEFAULT_SHOW_MILLIS,
) {
    require(text.length <= THOUGHT_MAX_CHARS) { "A thought holds at most $THOUGHT_MAX_CHARS characters" }
    val currentOnDismiss = rememberUpdatedState(onDismiss)
    val dots = List(3) { remember { Animatable(0f) } }
    val card = remember { Animatable(0f) }
    LaunchedEffect(text) {
        for (dot in dots) dot.snapTo(0f)
        card.snapTo(0f)
        for (dot in dots) dot.animateTo(1f, tween(DOT_STAGGER_MILLIS))
        delay(CARD_DELAY_MILLIS)
        card.animateTo(1f, spring(dampingRatio = 0.6f))
        delay(showMillis)
        currentOnDismiss.value()
    }
    Column(
        modifier
            .clickable(role = Role.Button) { currentOnDismiss.value() }
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PaperCard(
            Modifier
                .widthIn(max = 260.dp)
                .graphicsLayer {
                    alpha = card.value.coerceIn(0f, 1f)
                    scaleX = START_SCALE + (1 - START_SCALE) * card.value
                    scaleY = START_SCALE + (1 - START_SCALE) * card.value
                },
            shape = RoundedCornerShape(18.dp),
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(text, style = KnackTheme.type.body, color = KnackTheme.bench.onPaper)
                if (actionLabel != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel, style = KnackTheme.type.captionBold)
                    }
                }
            }
        }
        // Three dots rising from the buddy, smallest closest to it.
        Row(Modifier.padding(end = 28.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((i, size) in listOf(14.dp, 10.dp, 7.dp).withIndex()) {
                val paper = KnackTheme.bench.paper
                val ink = KnackTheme.bench.ink
                Canvas(Modifier.size(size).graphicsLayer { alpha = dots[2 - i].value }) {
                    drawCircle(paper)
                    drawCircle(ink, style = Stroke(2.dp.toPx()))
                }
            }
        }
    }
}
