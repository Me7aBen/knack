package io.github.me7aben.knack.ui.interaction

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.swipe_all_sorted
import io.github.me7aben.knack.resources.swipe_put_back
import io.github.me7aben.knack.resources.swipe_remaining
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.FitText
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawBrassTarget
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.min

@Composable
internal fun allSortedText(): String = stringResource(Res.string.swipe_all_sorted)

/**
 * The cards still to sort: the top one at [offset], tilted as it goes, with the pile it leans to
 * stamped on it; up to two more peek from under it.
 */
@Composable
internal fun CardStack(
    remaining: List<DragPiece>,
    offset: Offset,
    width: Float,
    piles: List<DropTarget>,
    leaning: Int,
    enabled: Boolean,
    onGesture: (CardGesture) -> Unit,
) {
    val haptic = rememberHaptics()
    val feedback = rememberFeedback()
    val top = remaining.first()
    val count = stringResource(Res.string.swipe_remaining, remaining.size)
    Box(Modifier.fillMaxWidth().fillMaxHeight(), contentAlignment = Alignment.Center) {
        remaining.drop(1).take(PEEKING).reversed().forEachIndexed { i, card ->
            val depth = min(PEEKING, remaining.size - 1) - i
            StatementCard(
                card.label,
                Modifier.graphicsLayer {
                    translationY = depth * PEEK_STEP.toPx()
                    rotationZ = if (depth % 2 == 0) PEEK_TILT else -PEEK_TILT
                },
                faded = true,
            )
        }
        val progress = if (width > 0f) (offset.x / (width * SWIPE_THRESHOLD)).coerceIn(-1f, 1f) else 0f
        StatementCard(
            top.label,
            Modifier
                .zIndex(1f)
                .testTag("swipe-card")
                .semantics { contentDescription = "${top.label}. $count" }
                .graphicsLayer {
                    translationX = offset.x
                    translationY = offset.y
                    rotationZ = offset.x / width.coerceAtLeast(1f) * MAX_TILT
                }.swipeGestures(
                    top.id,
                    enabled,
                    { width },
                    { offset.x },
                    onCross = {
                        haptic.perform(Haptic.Light)
                        feedback.play(FeedbackEvent.Tick)
                    },
                    onStart = { haptic.perform(Haptic.Selection) },
                    onGesture = onGesture,
                ),
            stamp = piles.getOrNull(if (progress < 0) 0 else 1)?.label?.takeIf { abs(progress) > STAMP_FROM },
            stampAlpha = abs(progress),
            stampOnLeft = progress > 0,
            strong = leaning != 0,
        )
        Text(
            count,
            style = KnackTheme.type.smallBold,
            color = KnackTheme.bench.help,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** A paper card with a statement; [stamp] is the pile it is heading to, in brass. */
@Composable
private fun StatementCard(
    text: String,
    modifier: Modifier = Modifier,
    faded: Boolean = false,
    stamp: String? = null,
    stampAlpha: Float = 0f,
    stampOnLeft: Boolean = false,
    strong: Boolean = false,
) {
    val bench = KnackTheme.bench
    val shape = MaterialTheme.shapes.large
    Box(
        modifier
            .fillMaxWidth(CARD_WIDTH)
            .height(CardHeight)
            .padding(bottom = 22.dp)
            .drawBehind {
                if (!faded) {
                    val lift = 5.dp.toPx()
                    translate(lift, lift) {
                        drawOutline(
                            shape.createOutline(size, layoutDirection, this),
                            bench.ink.copy(alpha = SHADOW_ALPHA),
                        )
                    }
                }
            }.background(bench.paper, shape)
            .border(if (strong) MarkWidth else InkWidth, if (strong) bench.brass else bench.ink, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (!faded) {
            // The whole sentence, always: the largest size it fits in, never cut.
            val type = KnackTheme.type
            FitText(
                text,
                listOf(type.title, type.bodyBold, type.captionBold, type.smallBold),
                bench.onPaper,
                textAlign = TextAlign.Center,
            )
        }
        stamp?.let {
            Text(
                it.uppercase(),
                style = KnackTheme.type.label,
                color = bench.onBrass,
                maxLines = 1,
                modifier =
                    Modifier
                        .align(if (stampOnLeft) Alignment.TopStart else Alignment.TopEnd)
                        .graphicsLayer {
                            alpha = stampAlpha
                            rotationZ = if (stampOnLeft) -STAMP_TILT else STAMP_TILT
                        }.background(bench.brassButton, RoundedCornerShape(6.dp))
                        .border(2.dp, bench.ink, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * The two piles, with the cards sorted so far. The pile the top card leans to glows brass. A sorted
 * card is a button that puts it back on the stack. [compact] piles are short trays with smaller
 * cards, the newest first and whole, so the deck keeps the room while sorting.
 */
@Composable
internal fun SwipePiles(
    cards: List<DragPiece>,
    piles: List<DropTarget>,
    placement: Map<String, String>,
    marks: Map<String, Mark>,
    leaning: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onPutBack: (String) -> Unit,
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        for ((i, pile) in piles.withIndex()) {
            val hot = (leaning < 0 && i == 0) || (leaning > 0 && i == 1)
            Pile(
                pile,
                cards.filter { placement[it.id] == pile.id }.let { if (compact) it.reversed() else it },
                marks,
                hot,
                enabled,
                compact,
                Modifier.weight(1f).fillMaxHeight().testTag("swipe-pile-${pile.id}"),
                onPutBack,
            )
        }
    }
}

@Composable
private fun Pile(
    pile: DropTarget,
    sorted: List<DragPiece>,
    marks: Map<String, Mark>,
    hot: Boolean,
    enabled: Boolean,
    compact: Boolean,
    modifier: Modifier,
    onPutBack: (String) -> Unit,
) {
    val bench = KnackTheme.bench
    val fill by animateColorAsState(if (hot) bench.brass.copy(alpha = HOT_FILL_ALPHA) else bench.panel)
    val corner = 14.dp
    Column(
        modifier
            .background(fill, RoundedCornerShape(corner))
            .drawWithContent {
                drawContent()
                drawBrassTarget(
                    if (hot) bench.brass else bench.help.copy(alpha = LINE_ALPHA),
                    corner.toPx(),
                    halo = hot,
                )
            }.padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pile.label, style = KnackTheme.type.bodyBold, color = bench.title, modifier = Modifier.weight(1f))
            Text("${sorted.size}", style = KnackTheme.type.bodyBold, color = bench.help)
        }
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (card in sorted) {
                SortedCard(
                    card,
                    marks[card.id] ?: Mark.None,
                    enabled = enabled,
                    compact = compact,
                ) { onPutBack(card.id) }
            }
        }
    }
}

@Composable
private fun SortedCard(
    card: DragPiece,
    mark: Mark,
    enabled: Boolean,
    compact: Boolean,
    onPutBack: () -> Unit,
) {
    val bench = KnackTheme.bench
    val haptic = rememberHaptics()
    val shakeX = remember { Animatable(0f) }
    LaunchedEffect(mark) { if (mark.isMistake) shakeX.shake() }
    val shape = MaterialTheme.shapes.small
    Text(
        card.label,
        style = if (compact) KnackTheme.type.smallBold else KnackTheme.type.captionBold,
        color = bench.onPaper,
        // Whole, never cut: a long card just takes another line; the pile scrolls.
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("swipe-sorted-${card.id}")
                .graphicsLayer { translationX = shakeX.value }
                .markBadge(mark)
                .background(bench.paper, shape)
                .border(if (mark == Mark.None) InkWidth else MarkWidth, markColor(mark, bench.ink), shape)
                .clickable(enabled = enabled, onClickLabel = stringResource(Res.string.swipe_put_back)) {
                    haptic.perform(Haptic.Selection)
                    onPutBack()
                }.heightIn(min = 48.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
    )
}

private val CardHeight = 150.dp
private const val CARD_WIDTH = 0.88f
private const val PEEKING = 2
private val PEEK_STEP = 6.dp
private const val PEEK_TILT = 2.5f
private const val MAX_TILT = 14f
private const val STAMP_FROM = 0.15f
private const val STAMP_TILT = 8f
private const val SHADOW_ALPHA = 0.4f
private const val HOT_FILL_ALPHA = 0.18f
private const val LINE_ALPHA = 0.7f
