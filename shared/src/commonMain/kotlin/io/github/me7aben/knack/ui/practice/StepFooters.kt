package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.hint_level
import io.github.me7aben.knack.resources.hint_next
import io.github.me7aben.knack.resources.next_step
import io.github.me7aben.knack.resources.see_result
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import org.jetbrains.compose.resources.stringResource

/**
 * A hint on paper under the bench: which rung of the ladder it is ("Hint 2 of 4 · focus"), the text,
 * brass bars for the rungs used, and what the next rung would be. With a single hint, pass
 * [rung] = null and it shows only the text.
 */
@Composable
fun HintCard(
    text: String,
    modifier: Modifier = Modifier,
    rung: HintRung? = null,
) {
    val bench = KnackTheme.bench
    val rungs = HintRung.entries
    PaperCard(modifier.widthIn(max = 560.dp).fillMaxWidth().testTag("hint-card")) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (rung != null) {
                Text(
                    stringResource(Res.string.hint_level, rung.ordinal + 1, rungs.size, stringResource(rung.label)),
                    style = KnackTheme.type.smallBold,
                    color = bench.brassText,
                )
            }
            Text(text, style = KnackTheme.type.bodyBold, color = bench.onPaper)
            if (rung != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (level in rungs) {
                        val reached = level.ordinal <= rung.ordinal
                        Box(
                            Modifier
                                .weight(1f)
                                .height(10.dp)
                                .background(
                                    if (reached) bench.brassButton else bench.ink.copy(alpha = 0.1f),
                                    CircleShape,
                                ),
                        )
                    }
                }
                rungs.getOrNull(rung.ordinal + 1)?.let {
                    Text(
                        stringResource(Res.string.hint_next, stringResource(it.label)),
                        style = KnackTheme.type.label,
                        color = bench.onPaperMuted,
                    )
                }
            }
        }
    }
}

/** The hand-off once a step is done: on to the next step, or to the result after the last one. */
@Composable
fun StepDoneButton(
    last: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BrassButton(
        stringResource(if (last) Res.string.see_result else Res.string.next_step),
        onClick,
        modifier.widthIn(min = 240.dp).testTag("step-done"),
    )
}
