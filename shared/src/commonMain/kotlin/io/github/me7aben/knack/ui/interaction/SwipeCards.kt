package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.prefersReducedMotion
import kotlinx.coroutines.launch

/**
 * Which way a card dragged [dx] pixels on a stack [width] pixels wide is going: -1 for the left
 * pile, 1 for the right one, 0 while it is still within [SWIPE_THRESHOLD] of the middle.
 */
internal fun swipeSide(
    dx: Float,
    width: Float,
): Int =
    when {
        width <= 0f -> 0
        dx <= -width * SWIPE_THRESHOLD -> -1
        dx >= width * SWIPE_THRESHOLD -> 1
        else -> 0
    }

/** How far, as a fraction of the stack's width, a card must travel to land on a pile. */
internal const val SWIPE_THRESHOLD = 0.28f

/**
 * A stack of statement cards the learner swipes left or right into two [piles] (the first one is
 * the left pile). The top card tilts and follows the finger, and flies to its pile when let go far
 * enough. Two buttons under the stack do the same for a mouse, a headset pointer or a screen
 * reader. Tapping a card in a pile puts it back on top of the stack. Generic: the caller owns
 * [placement] (card id to pile id) and hears every move through [onSort] (null = back to the stack).
 * [marks] are by card id.
 */
@Composable
fun SwipeCards(
    cards: List<DragPiece>,
    piles: List<DropTarget>,
    placement: Map<String, String>,
    onSort: (cardId: String, pileId: String?) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    require(piles.size == 2) { "SwipeCards needs a left and a right pile" }
    VerdictFeedback(marks)
    val feedback = rememberFeedback()
    val scope = rememberCoroutineScope()
    val reduced = prefersReducedMotion()
    val remaining = cards.filter { it.id !in placement }
    val top = remaining.firstOrNull()
    val offset = remember(top?.id) { Animatable(Offset.Zero, Offset.VectorConverter) }
    var width by remember { mutableFloatStateOf(0f) }
    var flying by remember { mutableStateOf(false) }
    val currentOnSort by rememberUpdatedState(onSort)
    val send: (Int) -> Unit = send@{ side ->
        val card = top ?: return@send
        if (flying || side == 0) return@send
        flying = true
        scope.launch {
            if (!reduced) offset.animateTo(Offset(side * width * FLY_OUT, offset.value.y), tween(FLY_MILLIS))
            feedback.play(FeedbackEvent.Tick)
            currentOnSort(card.id, piles[if (side < 0) 0 else 1].id)
            flying = false
        }
    }
    val leaning = swipeSide(offset.value.x, width)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // The piles are compact trays on top while sorting, so the card gets the room; once everything
        // is sorted they fill the bench for the review.
        val sorting = top != null
        SwipePiles(
            cards,
            piles,
            placement,
            marks,
            leaning,
            enabled,
            if (sorting) Modifier.height(TrayHeight) else Modifier.weight(1f),
            compact = sorting,
        ) { onSort(it, null) }
        if (top == null) {
            // Everything is sorted: the deck and its arrows step aside and the piles take the room,
            // so every card can be reviewed (and put back) before checking.
            Text(
                allSortedText(),
                style = KnackTheme.type.help,
                color = KnackTheme.bench.help,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().testTag("swipe-done"),
            )
        } else {
            Deck(remaining, offset, width, piles, leaning, enabled && !flying, send, { width = it }) { gesture ->
                when (gesture) {
                    is CardGesture.Move -> scope.launch { offset.snapTo(offset.value + gesture.by) }
                    is CardGesture.Release ->
                        swipeSide(offset.value.x, width).let { side ->
                            if (side != 0) send(side) else scope.launch { offset.animateTo(Offset.Zero, spring()) }
                        }
                }
            }
        }
    }
}

/** What the finger does to the top card. */
internal sealed interface CardGesture {
    data class Move(
        val by: Offset,
    ) : CardGesture

    data object Release : CardGesture
}

/**
 * The top card follows the finger; when it crosses into a pile's side, a click and a light tap say
 * so. [onGesture] gets every move and the release.
 */
internal fun Modifier.swipeGestures(
    key: Any?,
    enabled: Boolean,
    width: () -> Float,
    offsetX: () -> Float,
    onCross: () -> Unit,
    onStart: () -> Unit,
    onGesture: (CardGesture) -> Unit,
): Modifier =
    pointerInput(key, enabled) {
        if (!enabled) return@pointerInput
        var side = 0
        detectDragGestures(
            onDragStart = {
                side = 0
                onStart()
            },
            onDrag = { change, amount ->
                change.consume()
                onGesture(CardGesture.Move(amount))
                val now = swipeSide(offsetX() + amount.x, width())
                if (now != side && now != 0) onCross()
                side = now
            },
            onDragEnd = { onGesture(CardGesture.Release) },
            onDragCancel = { onGesture(CardGesture.Release) },
        )
    }

/** The deck between its two arrows; the arrows send the top card the same way a swipe does. */
@Composable
private fun Deck(
    remaining: List<DragPiece>,
    offset: Animatable<Offset, AnimationVector2D>,
    width: Float,
    piles: List<DropTarget>,
    leaning: Int,
    enabled: Boolean,
    send: (Int) -> Unit,
    onWidth: (Float) -> Unit,
    onGesture: (CardGesture) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(StackHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        SideArrow(piles[0].label, left = true, enabled, send, Modifier.testTag("swipe-left"))
        Box(
            Modifier.weight(1f).fillMaxHeight().onSizeChanged { onWidth(it.width.toFloat()) },
            contentAlignment = Alignment.Center,
        ) { CardStack(remaining, offset.value, width, piles, leaning, enabled, onGesture) }
        SideArrow(piles[1].label, left = false, enabled, send, Modifier.testTag("swipe-right"))
    }
}

/**
 * A round arrow beside the deck that sends the top card to the pile on its side: the way for a
 * mouse, a headset pointer or a screen reader, which hears the pile's name.
 */
@Composable
private fun SideArrow(
    pile: String,
    left: Boolean,
    enabled: Boolean,
    send: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = rememberHaptics()
    RoundBenchButton(
        onClick = {
            if (enabled) {
                haptic.perform(Haptic.Selection)
                send(if (left) -1 else 1)
            }
        },
        contentDescription = pile,
        modifier = modifier,
    ) { color -> drawSideArrow(color, left) }
}

/** An arrow across its box, pointing left or right, with a rounded stroke. */
private fun DrawScope.drawSideArrow(
    color: Color,
    left: Boolean,
) {
    val stroke = size.minDimension * ARROW_STROKE
    val y = size.height / 2
    val tip = if (left) 0f else size.width
    val tail = size.width - tip
    val back = if (left) size.width * ARROW_HEAD else size.width * (1 - ARROW_HEAD)
    drawLine(color, Offset(tail, y), Offset(tip, y), stroke, StrokeCap.Round)
    drawLine(color, Offset(tip, y), Offset(back, y - size.height * ARROW_HEAD), stroke, StrokeCap.Round)
    drawLine(color, Offset(tip, y), Offset(back, y + size.height * ARROW_HEAD), stroke, StrokeCap.Round)
}

private val StackHeight = 184.dp
private val TrayHeight = 168.dp
private const val ARROW_STROKE = 0.12f
private const val ARROW_HEAD = 0.38f
private const val FLY_OUT = 1.3f
private const val FLY_MILLIS = 200
