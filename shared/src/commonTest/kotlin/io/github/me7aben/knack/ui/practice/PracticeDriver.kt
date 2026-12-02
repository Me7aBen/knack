package io.github.me7aben.knack.ui.practice

import io.github.me7aben.knack.engine.Answer
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Step

/** The right answer for any step, read from the step itself. */
fun rightAnswer(step: Step): Answer =
    when (step) {
        is Step.Order -> Answer.Ordered(step.correctOrder)
        is Step.TapZone -> Answer.Tapped(step.correctZoneIds.first())
        is Step.TapSequence -> Answer.TappedSequence(step.correctSequence)
        is Step.DragToTarget -> Answer.Placed(step.placement)
        is Step.SetValue -> Answer.Value(step.target)
        is Step.Hold -> Answer.Released((step.windowStart + step.windowEnd) / 2)
        is Step.Checklist -> Answer.Checked(step.items.mapTo(mutableSetOf()) { it.id })
        is Step.Choose -> Answer.Chosen(step.correctOptionIds.first())
        is Step.Explore -> Answer.Explored(step.points.mapTo(mutableSetOf()) { it.id })
    }

/** Answers like the screen: gestures submit at once, the rest go through the draft and the check button. */
fun PracticeSession.answer(answer: Answer) {
    val step = step!!
    if (StepBinding.answersOnGesture(step)) {
        submit(step.id, answer)
        return
    }
    edit(
        when (answer) {
            is Answer.Ordered -> Draft.Ordered(answer.itemIds)
            is Answer.Value -> Draft.Value(answer.value)
            is Answer.Checked -> Draft.Checked(answer.itemIds)
            is Answer.Placed -> Draft.Placed(answer.pieceToTarget)
            is Answer.Chosen -> Draft.Chosen(answer.optionId)
            is Answer.Explored -> {
                val tour = IntroTour((step as Step.Explore).points.map { it.id })
                Draft.Explored(answer.pointIds.fold(tour) { opened, id -> opened.open(id) })
            }
            else -> error("not a draft answer: $answer")
        },
    )
    submitDraft(step.id)
}

fun PracticeSession.answerRight() = answer(rightAnswer(step!!))
