package io.github.me7aben.knack.ui.result

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.close_label
import io.github.me7aben.knack.resources.result_back
import io.github.me7aben.knack.resources.result_critical
import io.github.me7aben.knack.resources.result_critical_explain
import io.github.me7aben.knack.resources.result_critical_failed
import io.github.me7aben.knack.resources.result_hint
import io.github.me7aben.knack.resources.result_history
import io.github.me7aben.knack.resources.result_not_done
import io.github.me7aben.knack.resources.result_not_passed
import io.github.me7aben.knack.resources.result_overtime
import io.github.me7aben.knack.resources.result_passed
import io.github.me7aben.knack.resources.result_practice_again
import io.github.me7aben.knack.resources.result_practice_step
import io.github.me7aben.knack.resources.result_step
import io.github.me7aben.knack.resources.result_tag
import io.github.me7aben.knack.resources.result_wrong
import io.github.me7aben.knack.resources.what_happened
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.StepScore
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchChip
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CriticalBadge
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.SectionLabel
import io.github.me7aben.knack.ui.theme.drawBulb
import io.github.me7aben.knack.ui.theme.drawCheck
import io.github.me7aben.knack.ui.theme.drawCross
import io.github.me7aben.knack.ui.theme.drawShield
import io.github.me7aben.knack.ui.theme.drawWarningTriangle
import org.jetbrains.compose.resources.stringResource

internal const val TAG_TILT_DEGREES = -3f
private val PassedInk = Color(0xFF1E7A46)

/**
 * The end of a practice: an inspection tag with the grade in [scale], what happened step by step
 * (each deduction named, so a grade is never a mystery) and the way to try again. With a critical
 * error the tag says so and shows no grade. [stepTitles] are in step order, like [Score.steps].
 */
@Composable
fun ResultScreen(
    procedureTitle: String,
    score: Score,
    stepTitles: List<String>,
    onPracticeAgain: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scale: GradeScale = GradeScale.Twenty,
    criticalNote: CriticalNote? = null,
    drillNumber: Int? = null,
) {
    val critical = score.criticalErrors > 0
    val buddy =
        when {
            critical -> BuddyState(Mood.Worried, alarmed = true)
            score.passed -> BuddyState(Mood.Celebrating)
            else -> BuddyState(Mood.Worried)
        }
    val note = criticalNote?.takeIf { critical }
    CuttingMat(modifier.fillMaxSize()) {
        // The steps scroll in their own area; the buttons and the buddy live in a bar under it, so
        // the bar never covers a step, whatever the screen height.
        Column(Modifier.fillMaxSize().safeContentPadding()) {
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("result-scroll")
                    .verticalScroll(rememberScrollState())
                    .padding(start = Bench.Gutter, end = Bench.Gutter, top = Bench.Gutter, bottom = Bench.Gutter),
            ) {
                ResultHeader(procedureTitle, onBack)
                val tagPosition = Modifier.align(Alignment.CenterHorizontally).padding(top = 18.dp)
                // A one-step drill is not an attempt: it gets no grade, only the step it practiced.
                if (drillNumber !=
                    null
                ) {
                    DrillTag(drillNumber, tagPosition)
                } else {
                    InspectionTag(score, scale, tagPosition)
                }
                Box(Modifier.padding(top = 20.dp)) {
                    if (note !=
                        null
                    ) {
                        CriticalWhatHappened(note)
                    } else {
                        History(score, stepTitles, firstNumber = drillNumber ?: 1)
                    }
                }
            }
            ResultBar(buddy, note, onPracticeAgain, onBack)
        }
    }
}

@Composable
private fun ResultHeader(
    procedureTitle: String,
    onBack: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val close = KnackTheme.bench.title
        RoundBenchButton(onBack, stringResource(Res.string.close_label)) { drawCross(close) }
        Text(
            procedureTitle,
            style = KnackTheme.type.bodyBold,
            color = KnackTheme.bench.title,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Spacer(Modifier.size(Bench.BarHeight))
    }
}

/** The buddy in the bottom bar: big enough to read its mood, small enough to leave the steps room. */
private val BarBuddySize = 104.dp
internal val TagWidth = 260.dp

/**
 * What went wrong on the critical step of an exam. With it, the result explains that step instead
 * of listing every step, and the main button practices that step (the caller decides what that
 * opens).
 */
@Immutable
data class CriticalNote(
    val stepNumber: Int,
    val stepTitle: String,
    val what: String,
)

@Composable
private fun CriticalWhatHappened(note: CriticalNote) {
    val bench = KnackTheme.bench
    BenchPanel(Modifier.widthIn(max = 640.dp).fillMaxWidth().testTag("result-what-happened")) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(stringResource(Res.string.what_happened))
            Text(
                "${stringResource(Res.string.result_step, note.stepNumber)} · ${note.stepTitle}",
                style = KnackTheme.type.body,
                color = bench.title,
            )
            Text(note.what, style = KnackTheme.type.help, color = bench.help)
        }
    }
}

@Composable
private fun InspectionTag(
    score: Score,
    scale: GradeScale,
    modifier: Modifier = Modifier,
) {
    val feedback = KnackTheme.feedback
    val bench = KnackTheme.bench
    val critical = score.criticalErrors > 0
    PaperCard(
        modifier.width(TagWidth).rotate(TAG_TILT_DEGREES).testTag("result-tag"),
        outline = if (critical) feedback.critical else bench.ink,
    ) {
        Column(
            Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(Res.string.result_tag),
                style = KnackTheme.type.label,
                color = bench.onPaper,
            )
            if (critical) {
                Text(
                    stringResource(Res.string.result_not_passed),
                    style = KnackTheme.type.display,
                    color = feedback.critical,
                )
                CriticalBadge(stringResource(Res.string.result_critical_failed))
                Text(
                    stringResource(Res.string.result_critical_explain),
                    style = KnackTheme.type.help,
                    color = bench.onPaperMuted,
                )
            } else {
                Text(
                    gradeText(scale.format(score.percent)),
                    style = KnackTheme.type.grade,
                    color = bench.onPaper,
                    maxLines = 1,
                    modifier = Modifier.testTag("result-grade"),
                )
                val verdict =
                    stringResource(if (score.passed) Res.string.result_passed else Res.string.result_not_passed)
                Text(
                    "${score.percent}% · $verdict",
                    style = KnackTheme.type.bodyBold,
                    color = if (score.passed) PassedInk else feedback.critical,
                )
                if (score.overTime) {
                    Text(stringResource(Res.string.result_overtime), style = KnackTheme.type.help)
                }
            }
        }
    }
}

/** "17/20" with the scale part ("/20") small, like a grade written on a tag. */
@Composable
private fun gradeText(grade: String): AnnotatedString {
    val slash = grade.indexOf('/')
    val small = KnackTheme.type.title
    val muted = KnackTheme.bench.onPaperMuted
    return buildAnnotatedString {
        if (slash < 0) {
            append(grade)
        } else {
            append(grade.substring(0, slash))
            withStyle(
                SpanStyle(fontSize = small.fontSize, fontWeight = small.fontWeight, color = muted),
            ) { append(grade.substring(slash)) }
        }
    }
}

@Composable
private fun History(
    score: Score,
    stepTitles: List<String>,
    firstNumber: Int = 1,
) {
    BenchPanel(Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
        Column {
            SectionLabel(stringResource(Res.string.result_history), Modifier.padding(bottom = 4.dp))
            for ((i, step) in score.steps.withIndex()) {
                if (i > 0) HorizontalDivider(color = KnackTheme.bench.title.copy(alpha = 0.1f))
                StepRow(
                    firstNumber + i,
                    stepTitles.getOrNull(i) ?: stringResource(Res.string.result_step, firstNumber + i),
                    step,
                )
            }
        }
    }
}

@Composable
private fun StepRow(
    number: Int,
    title: String,
    step: StepScore,
) {
    val bench = KnackTheme.bench
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("result-step-$number"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StepSeal(step.deductions)
        // The title gets the row's full width (two lines before it is cut); the deductions go under it.
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "$number. $title",
                style = KnackTheme.type.body,
                color = bench.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("result-step-title-$number"),
            )
            if (step.deductions.isNotEmpty()) DeductionChips(step.deductions)
        }
    }
}

@Composable
private fun DeductionChips(deductions: List<Deduction>) {
    val feedback = KnackTheme.feedback
    val bench = KnackTheme.bench
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        deductions.distinct().forEach { deduction ->
            val count = deductions.count { it == deduction }
            val label = deductionLabel(deduction)
            BenchChip(
                if (count > 1) "$label × $count" else label,
                color =
                    when (deduction) {
                        Deduction.CriticalError -> feedback.critical
                        Deduction.WrongAnswer, Deduction.NotPassed -> feedback.mistake
                        Deduction.HintUsed -> bench.brass
                    },
            )
        }
    }
}

@Composable
private fun deductionLabel(deduction: Deduction): String =
    stringResource(
        when (deduction) {
            Deduction.WrongAnswer -> Res.string.result_wrong
            Deduction.HintUsed -> Res.string.result_hint
            Deduction.CriticalError -> Res.string.result_critical
            Deduction.NotPassed -> Res.string.result_not_done
        },
    )

/** A round seal per step: a check if clean, a bulb after a hint, a triangle after a mistake, a shield if critical. */
@Composable
private fun StepSeal(deductions: List<Deduction>) {
    val feedback = KnackTheme.feedback
    val bench = KnackTheme.bench
    val (fill, kind) =
        when {
            Deduction.CriticalError in deductions -> feedback.critical to Seal.Critical
            Deduction.WrongAnswer in deductions || Deduction.NotPassed in deductions -> bench.panel to Seal.Mistake
            Deduction.HintUsed in deductions -> bench.panel to Seal.Hint
            else -> feedback.correct to Seal.Clean
        }
    Box(Modifier.size(28.dp).background(bench.ink, CircleShape).padding(2.dp)) {
        Canvas(Modifier.matchParentSize().background(fill, CircleShape).padding(5.dp)) {
            when (kind) {
                Seal.Clean -> drawCheck(Color.White)
                Seal.Critical -> drawShield(Color.White, feedback.critical)
                Seal.Mistake -> drawWarningTriangle(center, size.minDimension, feedback.mistake, bench.ink)
                Seal.Hint -> drawBulb(center, size.minDimension, bench.brassButton, bench.ink)
            }
        }
    }
}

private enum class Seal { Clean, Critical, Mistake, Hint }

/** The bar under the steps: practice again (or the failed step) and back, with the buddy beside them. */
@Composable
private fun ResultBar(
    buddy: BuddyState,
    note: CriticalNote?,
    onPracticeAgain: () -> Unit,
    onBack: () -> Unit,
) {
    HorizontalDivider(color = KnackTheme.bench.ink.copy(alpha = 0.25f))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Bench.Gutter, end = Bench.BuddyEnd, top = 12.dp, bottom = 12.dp)
            .testTag("result-bar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(
            Modifier.weight(1f).widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BrassButton(
                if (note != null) {
                    stringResource(Res.string.result_practice_step, note.stepNumber)
                } else {
                    stringResource(Res.string.result_practice_again)
                },
                onPracticeAgain,
                Modifier.fillMaxWidth().testTag("result-again"),
            )
            BenchOutlinedButton(
                stringResource(Res.string.result_back),
                onBack,
                Modifier.fillMaxWidth().testTag("result-back"),
            )
        }
        BenchBuddy(buddy, Modifier.size(BarBuddySize), belly = null)
    }
}
