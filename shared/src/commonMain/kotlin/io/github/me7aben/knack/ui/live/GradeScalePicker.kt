package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.grade_scale_letter
import io.github.me7aben.knack.resources.grade_scale_percent
import io.github.me7aben.knack.resources.grade_scale_twenty
import io.github.me7aben.knack.resources.settings_grade_scale
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.KnackTheme
import org.jetbrains.compose.resources.stringResource

/** The teacher's grade scale for the class (percent, 0–20 or A–F), on the cutting mat. */
@Composable
fun GradeScalePicker(
    scale: GradeScale,
    onChange: (GradeScale) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(Res.string.settings_grade_scale),
            style = KnackTheme.type.label,
            color = KnackTheme.bench.help,
        )
        BenchSegmented(
            listOf(
                GradeScale.Percent to stringResource(Res.string.grade_scale_percent),
                GradeScale.Twenty to stringResource(Res.string.grade_scale_twenty),
                GradeScale.Letter to stringResource(Res.string.grade_scale_letter),
            ),
            scale,
            onChange,
            Modifier.testTag("class-grade-scale"),
        )
    }
}
