package io.github.me7aben.knack.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.result_drill_note
import io.github.me7aben.knack.resources.result_drill_title
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import org.jetbrains.compose.resources.stringResource

/** The tag of a one-step drill: which step was practiced, and that it does not count as an attempt. */
@Composable
internal fun DrillTag(
    stepNumber: Int,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    PaperCard(modifier.width(TagWidth).rotate(TAG_TILT_DEGREES).testTag("result-drill-tag"), outline = bench.ink) {
        Column(
            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(Res.string.result_drill_title, stepNumber),
                style = KnackTheme.type.title,
                color = bench.onPaper,
            )
            Text(stringResource(Res.string.result_drill_note), style = KnackTheme.type.help, color = bench.onPaperMuted)
        }
    }
}
