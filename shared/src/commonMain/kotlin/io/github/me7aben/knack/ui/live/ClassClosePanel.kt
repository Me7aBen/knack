package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.class_average
import io.github.me7aben.knack.resources.class_critical_at
import io.github.me7aben.knack.resources.class_criticals
import io.github.me7aben.knack.resources.class_errors
import io.github.me7aben.knack.resources.class_export
import io.github.me7aben.knack.resources.class_finished
import io.github.me7aben.knack.resources.class_glance
import io.github.me7aben.knack.resources.class_grade
import io.github.me7aben.knack.resources.class_grades
import io.github.me7aben.knack.resources.class_hints
import io.github.me7aben.knack.resources.class_more
import io.github.me7aben.knack.resources.class_new
import io.github.me7aben.knack.resources.class_no_grade
import io.github.me7aben.knack.resources.class_passed
import io.github.me7aben.knack.resources.class_student
import io.github.me7aben.knack.resources.class_teach_next
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CriticalBadge
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/** One student's exam in the class summary. [grade] is null after a critical error. */
@Immutable
data class ClassGradeRow(
    val name: String,
    val errors: String,
    val hints: Int,
    val grade: String?,
    val criticalStep: Int? = null,
)

/** Something to teach differently next time, e.g. the most common mistake. */
@Immutable
data class TeachNote(
    val title: String,
    val detail: String,
)

/** The class at a glance: average grade, how many passed, how many critical errors. */
@Immutable
data class ClassGlance(
    val average: String,
    val passed: String,
    val criticals: Int,
)

private const val SHOWN_ROWS = 6
private val NumberColumn = 40.dp
private val DeskPadding = 28.dp
private const val GRADES_WEIGHT = 1.2f
private val SmallColumn = 72.dp

/**
 * The teacher's screen when a live class ends: the exam grades (critical errors show "no grade"),
 * the class at a glance, what to teach next time, and export / new class. [note] is a line under the
 * title (where the export went); [scaleControl], if any, sits beside the buttons. Pure UI.
 */
@Composable
fun ClassClosePanel(
    classTitle: String,
    procedureTitle: String,
    rows: List<ClassGradeRow>,
    glance: ClassGlance,
    teachNext: List<TeachNote>,
    onExport: () -> Unit,
    onNewClass: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    scaleControl: (@Composable () -> Unit)? = null,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(DeskPadding)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(Res.string.class_finished, classTitle),
                        style = KnackTheme.type.label,
                        color = bench.brass,
                    )
                    Text(procedureTitle, style = KnackTheme.type.display, color = bench.title)
                }
                scaleControl?.invoke()
                BenchOutlinedButton(stringResource(Res.string.class_export), onExport, Modifier.testTag("class-export"))
                BrassButton(stringResource(Res.string.class_new), onNewClass, Modifier.testTag("class-new"))
            }
            note?.let {
                Text(it, style = KnackTheme.type.help, color = bench.help, modifier = Modifier.testTag("class-note"))
            }
            Spacer(Modifier.padding(top = 24.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), modifier = Modifier.weight(1f)) {
                BenchPanel(Modifier.weight(GRADES_WEIGHT)) { GradesTable(rows) }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    BenchPanel(Modifier.fillMaxWidth()) { Glance(glance) }
                    BenchPanel(Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionLabel(stringResource(Res.string.class_teach_next))
                            for (tip in teachNext) {
                                Column {
                                    Text(tip.title, style = KnackTheme.type.button, color = bench.title)
                                    Text(tip.detail, style = KnackTheme.type.help, color = bench.help)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GradesTable(rows: List<ClassGradeRow>) {
    val bench = KnackTheme.bench
    val graded = rows.filter { it.grade != null }.take(SHOWN_ROWS)
    val failed = rows.filter { it.grade == null }
    val hidden = rows.size - graded.size - failed.size
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SectionLabel(stringResource(Res.string.class_grades))
        TableRow(
            "#",
            stringResource(Res.string.class_student),
            {
                Text(
                    stringResource(Res.string.class_errors),
                    style = KnackTheme.type.smallBold,
                    color = bench.help,
                )
            },
            stringResource(Res.string.class_hints),
            stringResource(Res.string.class_grade),
            header = true,
        )
        for ((i, row) in graded.withIndex()) {
            TableRow(
                (i + 1).toString(),
                row.name,
                { Text(row.errors, style = KnackTheme.type.body, color = bench.title) },
                row.hints.toString(),
                row.grade.orEmpty(),
            )
        }
        if (hidden > 0) {
            Text(
                stringResource(Res.string.class_more, hidden),
                style = KnackTheme.type.help,
                color = bench.help,
            )
        }
        for (row in failed) {
            TableRow(
                "—",
                row.name,
                { CriticalBadge(stringResource(Res.string.class_critical_at, row.criticalStep ?: 0)) },
                row.hints.toString(),
                stringResource(Res.string.class_no_grade),
                gradeColor = KnackTheme.feedback.mistake,
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun TableRow(
    number: String,
    name: String,
    errors: @Composable () -> Unit,
    hints: String,
    grade: String,
    header: Boolean = false,
    gradeColor: Color = KnackTheme.bench.title,
) {
    val bench = KnackTheme.bench
    val style = if (header) KnackTheme.type.label else KnackTheme.type.body
    val color = if (header) bench.help else bench.title
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(number, style = style, color = color, modifier = Modifier.width(NumberColumn))
        Text(name, style = style, color = color, modifier = Modifier.weight(1f))
        Row(Modifier.weight(1f)) { errors() }
        Text(hints, style = style, color = color, modifier = Modifier.width(SmallColumn))
        Text(
            grade,
            style = if (header) style else KnackTheme.type.bodyBold,
            color = if (header) color else gradeColor,
            textAlign = TextAlign.End,
            modifier = Modifier.width(SmallColumn + NumberColumn),
        )
    }
}

@Composable
private fun Glance(glance: ClassGlance) {
    val bench = KnackTheme.bench
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(stringResource(Res.string.class_glance))
        Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
            Figure(glance.average, stringResource(Res.string.class_average), bench.title)
            Figure(glance.passed, stringResource(Res.string.class_passed), bench.title)
            Figure(
                glance.criticals.toString(),
                stringResource(Res.string.class_criticals),
                if (glance.criticals > 0) KnackTheme.feedback.mistake else bench.title,
            )
        }
    }
}

@Composable
private fun Figure(
    value: String,
    label: String,
    color: Color,
) {
    Column {
        Text(value, style = KnackTheme.type.figure, color = color)
        Text(label, style = KnackTheme.type.help, color = KnackTheme.bench.help)
    }
}
