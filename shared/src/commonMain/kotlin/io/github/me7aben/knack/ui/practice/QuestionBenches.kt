package io.github.me7aben.knack.ui.practice

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.ui.interaction.AnswerCards
import io.github.me7aben.knack.ui.interaction.DragToTarget
import io.github.me7aben.knack.ui.interaction.MatchLines
import io.github.me7aben.knack.ui.interaction.SwipeCards

/** A drag-to-target step: on the breadboard, as swipe cards, as lines to match, or in bins. */
@Composable
internal fun DragTargetBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) = when (step.scene) {
    Scenes.BREADBOARD -> BreadboardBench(session, step, language)
    Scenes.SWIPE -> SwipeBench(session, step, language)
    Scenes.MATCH -> MatchBench(session, step, language)
    else -> DragBench(session, step, language)
}

@Composable
private fun DragBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) {
    val placed = (session.displayedDraft as Draft.Placed).pieceToTarget
    DragToTarget(
        pieces = StepItems.dragPieces(step, language),
        targets = StepItems.dropTargets(step, language),
        placement = placed,
        onDrop = { piece, target ->
            session.edit(Draft.Placed(if (target == null) placed - piece else placed + (piece to target)))
        },
        modifier = Modifier.fillMaxWidth(),
        marks = session.marks,
    )
}

/** Statement cards swiped into two piles; the check button submits once every card is sorted. */
@Composable
private fun SwipeBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) {
    val placed = (session.displayedDraft as Draft.Placed).pieceToTarget
    SwipeCards(
        cards = StepItems.dragPieces(step, language),
        piles = StepItems.dropTargets(step, language),
        placement = placed,
        onSort = { card, pile ->
            session.edit(Draft.Placed(if (pile == null) placed - card else placed + (card to pile)))
        },
        modifier = Modifier.fillMaxSize().testTag("step-swipe"),
        marks = session.marks,
    )
}

/** Two columns joined by lines; the check button submits once every left item has its line. */
@Composable
private fun MatchBench(
    session: PracticeSession,
    step: Step.DragToTarget,
    language: String,
) {
    MatchLines(
        left = StepItems.dragPieces(step, language),
        right = StepItems.matchTargets(step, language),
        pairs = (session.displayedDraft as Draft.Placed).pieceToTarget,
        onPairsChange = { session.edit(Draft.Placed(it)) },
        modifier = Modifier.fillMaxWidth().testTag("step-match"),
        marks = session.marks,
    )
}

/** A question with answer cards; the check button submits the picked one. */
@Composable
internal fun ChooseBench(
    session: PracticeSession,
    step: Step.Choose,
    language: String,
) {
    AnswerCards(
        options = StepItems.answerOptions(step, language),
        selected = (session.displayedDraft as Draft.Chosen).optionId,
        onSelect = { session.edit(Draft.Chosen(it)) },
        modifier = Modifier.fillMaxWidth().testTag("step-choose"),
        marks = session.marks,
    )
}
