package io.github.me7aben.knack.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.class_errors_at
import io.github.me7aben.knack.resources.class_export_failed
import io.github.me7aben.knack.resources.class_exported
import io.github.me7aben.knack.resources.class_mistake_detail
import io.github.me7aben.knack.resources.class_mistake_title
import io.github.me7aben.knack.resources.class_room
import io.github.me7aben.knack.results.ClassSummary
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.practice.contentLanguage
import org.jetbrains.compose.resources.stringResource

private const val TEACH_NOTES = 3

/**
 * The end of a live class from what the phones sent: [summary] of [procedure], worded in the app's
 * language with grades (each learner's and the average) in [scale], the teacher's choice; with
 * [onScaleChange] the teacher can switch it here. Exports keep their own format. [note] is a line
 * under the title, e.g. where the export went.
 */
@Composable
fun ClassCloseScreen(
    classTitle: String,
    procedure: Procedure,
    summary: ClassSummary,
    scale: GradeScale,
    onExport: () -> Unit,
    onNewClass: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    onScaleChange: ((GradeScale) -> Unit)? = null,
) {
    val language = contentLanguage()
    val stepTitle = { index: Int ->
        procedure.steps
            .getOrNull(index)
            ?.instruction
            ?.forLanguage(language)
            .orEmpty()
    }
    ClassClosePanel(
        classTitle = classTitle,
        procedureTitle = procedure.title.forLanguage(language),
        rows =
            summary.lines.map { line ->
                ClassGradeRow(
                    name = line.learner,
                    errors =
                        line.firstMistakeStep?.let { stringResource(Res.string.class_errors_at, line.errors, it + 1) }
                            ?: line.errors.toString(),
                    hints = line.hints,
                    grade = if (line.criticalStep == null) scale.format(line.percent) else null,
                    criticalStep = line.criticalStep?.plus(1),
                )
            },
        glance =
            ClassGlance(
                average = summary.averagePercent?.let(scale::format) ?: "—",
                passed = "${summary.passed}/${summary.learners}",
                criticals = summary.criticals,
            ),
        teachNext =
            summary.mistakes.take(TEACH_NOTES).map { mistake ->
                TeachNote(
                    stringResource(Res.string.class_mistake_title, mistake.stepIndex + 1, stepTitle(mistake.stepIndex)),
                    stringResource(Res.string.class_mistake_detail, mistake.learners, summary.learners),
                )
            },
        onExport = onExport,
        onNewClass = onNewClass,
        modifier = modifier,
        note = note,
        scaleControl = onScaleChange?.let { change -> { GradeScalePicker(scale, change) } },
    )
}

/** Localized lines the desktop app needs around the class screens. */
object ClassTexts {
    @Composable
    fun classTitle(room: String): String = stringResource(Res.string.class_room, room)

    @Composable
    fun exported(folder: String): String = stringResource(Res.string.class_exported, folder)

    @Composable
    fun exportFailed(reason: String): String = stringResource(Res.string.class_export_failed, reason)
}
