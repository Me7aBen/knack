package io.github.me7aben.knack.ui.practice

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.engine.Check
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.critical_title
import io.github.me7aben.knack.resources.critical_why
import io.github.me7aben.knack.resources.feedback_continue
import io.github.me7aben.knack.resources.feedback_correct_1
import io.github.me7aben.knack.resources.feedback_correct_2
import io.github.me7aben.knack.resources.feedback_correct_3
import io.github.me7aben.knack.resources.feedback_correct_4
import io.github.me7aben.knack.resources.feedback_kit_done
import io.github.me7aben.knack.resources.feedback_kit_done_body
import io.github.me7aben.knack.resources.feedback_retry
import io.github.me7aben.knack.resources.feedback_saved
import io.github.me7aben.knack.resources.feedback_saved_body
import io.github.me7aben.knack.resources.feedback_streak
import io.github.me7aben.knack.resources.mistake_choose
import io.github.me7aben.knack.resources.mistake_do_choose
import io.github.me7aben.knack.resources.mistake_do_hold
import io.github.me7aben.knack.resources.mistake_do_items
import io.github.me7aben.knack.resources.mistake_do_match
import io.github.me7aben.knack.resources.mistake_do_ruler
import io.github.me7aben.knack.resources.mistake_do_swipe
import io.github.me7aben.knack.resources.mistake_do_tap
import io.github.me7aben.knack.resources.mistake_do_value
import io.github.me7aben.knack.resources.mistake_hold_early
import io.github.me7aben.knack.resources.mistake_hold_late
import io.github.me7aben.knack.resources.mistake_list_and
import io.github.me7aben.knack.resources.mistake_missing
import io.github.me7aben.knack.resources.mistake_missing_many
import io.github.me7aben.knack.resources.mistake_not_quite
import io.github.me7aben.knack.resources.mistake_pieces
import io.github.me7aben.knack.resources.mistake_pieces_many
import io.github.me7aben.knack.resources.mistake_positions
import io.github.me7aben.knack.resources.mistake_swapped
import io.github.me7aben.knack.resources.mistake_too_high
import io.github.me7aben.knack.resources.mistake_too_low
import io.github.me7aben.knack.resources.mistake_wrong_spot
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Right answers in a row that earn the combo line. */
const val STREAK_FOR_COMBO = 3

private val CorrectLines =
    listOf(
        Res.string.feedback_correct_1,
        Res.string.feedback_correct_2,
        Res.string.feedback_correct_3,
        Res.string.feedback_correct_4,
    )

/** Which "well done" line a step gets: picked from its index, never at random, so runs are repeatable. */
fun correctLineIndex(stepIndex: Int): Int = stepIndex.mod(CorrectLines.size)

/** The panel for the session's last answer, or the closing "kit completed", or null while working. */
@Composable
internal fun panelTextFor(
    session: PracticeSession,
    step: Step,
    language: String,
): PanelText? =
    when (val feedback = session.stepFeedback) {
        is StepFeedback.Correct ->
            PanelText(
                PanelTone.Correct,
                stringResource(CorrectLines[correctLineIndex(session.displayedIndex)]),
                feedback.streak.takeIf { it >= STREAK_FOR_COMBO }?.let {
                    stringResource(
                        Res.string.feedback_streak,
                        it,
                    )
                },
                stringResource(Res.string.feedback_continue),
            )
        is StepFeedback.Saved ->
            PanelText(
                PanelTone.Neutral,
                stringResource(Res.string.feedback_saved),
                stringResource(Res.string.feedback_saved_body),
                stringResource(Res.string.feedback_continue),
            )
        is StepFeedback.Mistake -> {
            val (title, detail) = mistakeLines(step, session.state.lastCheck, language)
            PanelText(
                PanelTone.Mistake,
                title,
                listOfNotNull(detail, stringResource(doThis(step))).joinToString("\n"),
                stringResource(Res.string.feedback_retry),
            )
        }
        is StepFeedback.Critical ->
            PanelText(
                PanelTone.Critical,
                stringResource(Res.string.critical_title),
                StepBinding.mistakeFor(step, session.state.lastCheck)?.explain?.forLanguage(language)
                    ?: step.hint?.forLanguage(language)
                    ?: stringResource(Res.string.critical_why),
                stringResource(Res.string.feedback_retry),
            )
        null ->
            if (session.completed) {
                PanelText(
                    PanelTone.Done,
                    stringResource(Res.string.feedback_kit_done),
                    stringResource(Res.string.feedback_kit_done_body),
                    null,
                )
            } else {
                null
            }
    }

/**
 * What was wrong, said with the step's own data: a short title (the package's explanation when it
 * has one, else the swapped or misplaced positions, the items left unchecked, the misplaced pieces,
 * too low or too high, released too early or too late) and, for a long list, the list as detail.
 */
@Composable
private fun mistakeLines(
    step: Step,
    check: Check?,
    language: String,
): Pair<String, String?> {
    val mistake = StepBinding.mistakeFor(step, check)
    val wrong = check?.wrongIds.orEmpty()
    val delta = mistake?.delta ?: 0.0
    val explained = mistake?.explain?.forLanguage(language)
    return when {
        explained != null -> explained to null
        step is Step.Order -> positions(step.correctOrder, wrong) to null
        step is Step.Checklist ->
            listed(
                step.items
                    .filter {
                        it.id in wrong
                    }.map { it.label.forLanguage(language) },
                Res.string.mistake_missing,
                Res.string.mistake_missing_many,
            )
        step is Step.DragToTarget ->
            listed(
                step.pieces
                    .filter {
                        it.id in wrong
                    }.map { it.label.forLanguage(language) },
                Res.string.mistake_pieces,
                Res.string.mistake_pieces_many,
            )
        step is Step.SetValue ->
            stringResource(
                if (delta <
                    0
                ) {
                    Res.string.mistake_too_low
                } else {
                    Res.string.mistake_too_high
                },
            ) to
                null
        step is Step.Hold ->
            stringResource(
                if (delta <
                    0
                ) {
                    Res.string.mistake_hold_early
                } else {
                    Res.string.mistake_hold_late
                },
            ) to
                null
        step is Step.Choose -> stringResource(Res.string.mistake_choose) to null
        else -> stringResource(Res.string.mistake_wrong_spot) to null
    }
}

/** Up to two names go in the title; more become a count, with the names as detail. */
@Composable
private fun listed(
    names: List<String>,
    few: StringResource,
    many: StringResource,
): Pair<String, String?> =
    when {
        names.isEmpty() -> stringResource(Res.string.mistake_not_quite) to null
        names.size <= FEW_IN_TITLE -> stringResource(few, labels(names)) to null
        else -> stringResource(many, names.size) to labels(names)
    }

private const val FEW_IN_TITLE = 2

/** "Positions 3 and 6 are swapped" for two, else "Check positions 2, 3 and 5" (1-based). */
@Composable
private fun positions(
    correctOrder: List<String>,
    wrong: Set<String>,
): String {
    val numbers = wrong.map { correctOrder.indexOf(it) + 1 }.filter { it > 0 }.sorted()
    return when (numbers.size) {
        0 -> stringResource(Res.string.mistake_not_quite)
        2 -> stringResource(Res.string.mistake_swapped, numbers[0], numbers[1])
        else -> stringResource(Res.string.mistake_positions, labels(numbers.map(Int::toString)))
    }
}

/** "a, b and c", in the current language. */
@Composable
private fun labels(items: List<String>): String {
    val and = stringResource(Res.string.mistake_list_and)
    return when (items.size) {
        0 -> ""
        1 -> items.single()
        else -> "${items.dropLast(1).joinToString(", ")} $and ${items.last()}"
    }
}

private fun doThis(step: Step): StringResource =
    when (step) {
        // A step drawn as a scene (a cable on a ruler) is set with the cutter, not a dial.
        is Step.SetValue -> if (step.scene != null) Res.string.mistake_do_ruler else Res.string.mistake_do_value
        is Step.Hold -> Res.string.mistake_do_hold
        is Step.TapZone, is Step.TapSequence -> Res.string.mistake_do_tap
        is Step.DragToTarget ->
            when (step.scene) {
                Scenes.SWIPE -> Res.string.mistake_do_swipe
                Scenes.MATCH -> Res.string.mistake_do_match
                else -> Res.string.mistake_do_items
            }
        is Step.Choose -> Res.string.mistake_do_choose
        is Step.Order, is Step.Checklist, is Step.Explore -> Res.string.mistake_do_items
    }
