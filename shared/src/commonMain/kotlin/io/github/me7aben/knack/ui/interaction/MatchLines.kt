package io.github.me7aben.knack.ui.interaction

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.theme.BenchColors
import io.github.me7aben.knack.ui.theme.FeedbackColors
import io.github.me7aben.knack.ui.theme.KnackTheme

/**
 * The pairs after joining [left] to [right]: a pair that already exists is undone; otherwise the
 * new pair replaces the old line of [left] and the line that already reached [right], so every
 * item has at most one line (one to one).
 */
internal fun joined(
    pairs: Map<String, String>,
    left: String,
    right: String,
): Map<String, String> =
    if (pairs[left] == right) {
        pairs - left
    } else {
        pairs.filterValues { it != right } + (left to right)
    }

/** The theme colors the lines are drawn with, read once in composition. */
internal class MatchColors(
    val bench: BenchColors,
    val feedback: FeedbackColors,
)

/** A line being drawn with the finger: from the left item [from] to [pointer], over [hovered]. */
internal data class LineDrag(
    val from: String,
    val pointer: Offset,
    val hovered: String?,
)

/** Where the items of a [MatchLines] are, in root coordinates, so the lines can be drawn between them. */
internal class MatchBoard {
    var origin by mutableStateOf(Offset.Zero)
    val lefts = mutableStateMapOf<String, Rect>()
    val rights = mutableStateMapOf<String, Rect>()
    var drag by mutableStateOf<LineDrag?>(null)

    /** The right item under [pointer] (board coordinates), or the closest one within [snap] pixels. */
    fun rightAt(
        pointer: Offset,
        snap: Float,
    ): String? = dropTargetAt(rights.mapValues { it.value.translate(-origin) }, pointer, snap)
}

/**
 * Two columns to match: the learner draws a line from an item on the left to its partner on the
 * right, by dragging from the left item, or by tapping it and then the right one. Lines are brass
 * on ink; joining a pair again undoes it, and each item keeps one line at most. Generic: the caller
 * owns [pairs] (left id to right id) and hears every change through [onPairsChange]. [marks] are by
 * left id: a wrong pair's line and left item take the mark's color.
 */
@Composable
fun MatchLines(
    left: List<DragPiece>,
    right: List<DropTarget>,
    pairs: Map<String, String>,
    onPairsChange: (Map<String, String>) -> Unit,
    modifier: Modifier = Modifier,
    marks: Map<String, Mark> = emptyMap(),
    enabled: Boolean = true,
) {
    VerdictFeedback(marks)
    val board = remember { MatchBoard() }
    var selected by remember { mutableStateOf<String?>(null) }
    val haptic = rememberHaptics()
    val feedback = rememberFeedback()
    val snap = with(LocalDensity.current) { SnapDistance.toPx() }
    val join: (String, String) -> Unit = { l, r ->
        haptic.perform(Haptic.Light)
        feedback.play(FeedbackEvent.Tick)
        onPairsChange(joined(pairs, l, r))
        selected = null
    }
    val colors = MatchColors(KnackTheme.bench, KnackTheme.feedback)
    Box(
        modifier
            .verticalScroll(rememberScrollState())
            .onGloballyPositioned { board.origin = it.positionInRoot() }
            .drawWithContent {
                drawContent()
                drawMatchLines(board, pairs, marks, colors)
            },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(ItemGap)) {
            // One row per pair, so an item and the one across from it are as tall as each other.
            repeat(maxOf(left.size, right.size)) { row ->
                Row(Modifier.height(IntrinsicSize.Min)) {
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        left.getOrNull(row)?.let { item ->
                            LeftItem(
                                item,
                                board,
                                pairs[item.id],
                                right,
                                selected = selected == item.id,
                                mark = marks[item.id] ?: Mark.None,
                                enabled = enabled,
                                onTap = { selected = if (selected == item.id) null else item.id },
                                onDragTo = { target -> join(item.id, target) },
                                snap = snap,
                            )
                        }
                    }
                    Spacer(Modifier.width(LineGap))
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        right.getOrNull(row)?.let { item ->
                            val owner = pairs.entries.firstOrNull { it.value == item.id }?.key
                            val hovered = board.drag?.hovered == item.id
                            RightItem(item, board, hovered, armed = selected != null, enabled = enabled) {
                                val from = selected
                                if (from == null) selected = owner else join(from, item.id)
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ItemGap = 8.dp

/** Room between the columns where the lines run. */
internal val LineGap = 44.dp
private val SnapDistance = 20.dp
