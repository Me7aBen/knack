package io.github.me7aben.knack.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.buddy_say_again
import io.github.me7aben.knack.resources.close_label
import io.github.me7aben.knack.resources.critical_label
import io.github.me7aben.knack.resources.critical_paused
import io.github.me7aben.knack.resources.do_this
import io.github.me7aben.knack.resources.hint_direction
import io.github.me7aben.knack.resources.hint_focus
import io.github.me7aben.knack.resources.hint_label
import io.github.me7aben.knack.resources.hint_rule
import io.github.me7aben.knack.resources.hint_show
import io.github.me7aben.knack.resources.mute_label
import io.github.me7aben.knack.resources.step_counter
import io.github.me7aben.knack.resources.try_again
import io.github.me7aben.knack.resources.unmute_label
import io.github.me7aben.knack.resources.what_happened
import io.github.me7aben.knack.resources.why_it_matters
import io.github.me7aben.knack.ui.buddy.BellyGlyph
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddySpeech
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.BuddyThought
import io.github.me7aben.knack.ui.buddy.SayAgainBadge
import io.github.me7aben.knack.ui.buddy.SpeechState
import io.github.me7aben.knack.ui.buddy.bellyFor
import io.github.me7aben.knack.ui.buddy.rememberSpeechState
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CriticalBadge
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.HintButton
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import io.github.me7aben.knack.ui.theme.StepBeads
import io.github.me7aben.knack.ui.theme.drawCross
import io.github.me7aben.knack.ui.theme.drawSpeaker
import io.github.me7aben.knack.ui.theme.squashClickable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** What the top of a step says. [index] is 0-based; [criticalSteps] are 0-based indexes too. */
@Immutable
data class StepHeader(
    val title: String,
    val caption: String,
    val index: Int,
    val total: Int,
    val critical: Boolean = false,
    val criticalSteps: Set<Int> = emptySet(),
)

/**
 * What the frame shows over the step after a verdict. Every message says what happened and what to
 * do; a critical one also says why it matters, and pauses the bench until the learner retries.
 */
sealed interface StepNotice {
    data object None : StepNotice

    /** A common mistake: the title becomes [what], the caption [doThis], with a warning triangle. */
    data class Mistake(
        val what: String,
        val doThis: String,
    ) : StepNotice

    /** A critical mistake: the bench is replaced by the explanation and a retry button. */
    data class Critical(
        val title: String,
        val what: String,
        val why: String,
        val doThis: String,
    ) : StepNotice
}

/** An idea from the buddy, shown in its thought bubble (at most 60 characters). */
@Immutable
data class Thought(
    val text: String,
    val actionLabel: String? = null,
)

/** How much a hint gives away, from a nudge to the answer. */
enum class HintRung(
    internal val label: StringResource,
) {
    Direction(Res.string.hint_direction),
    Focus(Res.string.hint_focus),
    Rule(Res.string.hint_rule),
    Show(Res.string.hint_show),
}

/** Callbacks of the frame, grouped so call sites stay readable. */
@Immutable
data class StepActions(
    val onClose: () -> Unit,
    val onMuteChange: (Boolean) -> Unit,
    /** Null hides the hint button (exam mode, or no hint before the first try). */
    val onHint: (() -> Unit)? = null,
    /** False shows the hint button greyed out (the hint was used), so the corner keeps its layout. */
    val hintEnabled: Boolean = true,
    val onRetry: () -> Unit = {},
    val onThoughtDismiss: () -> Unit = {},
)

/**
 * The shared frame of a practice step, laid on the cutting mat: the top strip (close, step beads,
 * sound), the instruction in 28 sp with its caption, the bench area where the interaction lives,
 * the hint button bottom-left and the buddy bottom-right with its idea bubble.
 *
 * [notice] switches the frame to the mistake or critical state; [footer] goes under the bench (e.g.
 * the check button). [speech] is what the buddy says (a hint): a bubble overlaid to the buddy's
 * left that grows upward and fades out on its own, so the footer, the hint coin and the buddy never
 * move or resize; tapping the buddy says it again. [overlay] covers the step (the feedback panel
 * after an answer): the step stays visible behind it but takes no touches. Stateless otherwise:
 * the caller drives everything from the engine's events.
 */

@Composable
fun PracticeStepFrame(
    header: StepHeader,
    buddy: BuddyState,
    muted: Boolean,
    actions: StepActions,
    modifier: Modifier = Modifier,
    notice: StepNotice = StepNotice.None,
    thought: Thought? = null,
    belly: BellyGlyph? = bellyFor(buddy),
    gaze: Offset? = null,
    footer: (@Composable () -> Unit)? = null,
    speech: String? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    buddyInCorner: Boolean = true,
    bench: @Composable BoxScope.() -> Unit,
) {
    val critical = notice as? StepNotice.Critical
    val speechState = rememberSpeechState()
    var frame by remember { mutableStateOf<LayoutCoordinates?>(null) }
    CuttingMat(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { frame = it }
            .closesSpeechOutside(speechState) { frame },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .stepPadding(buddyInCorner)
                // On a tablet or a headset panel the step stays in a centered column: answers keep their
                // checkbox near their text and the drawn bench stays in reach.
                .wrapContentWidth()
                .widthIn(max = StepMaxWidth)
                .fillMaxWidth(),
        ) {
            TopStrip(header, muted, actions)
            AnimatedContent(notice, transitionSpec = { fadeIn() togetherWith fadeOut() }) { current ->
                Instruction(header, current)
            }
            Box(
                Modifier
                    .padding(top = BenchGap)
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("step-bench"),
            ) {
                if (critical != null) CriticalExplanation(critical) else bench()
            }
            footer?.let {
                Box(Modifier.padding(top = BenchGap)) { it() }
            }
        }
        StepCorners(
            critical != null,
            buddy.takeIf { buddyInCorner },
            actions,
            thought,
            belly,
            gaze,
            speech,
            speechState,
        )
        overlay?.let {
            // The step stays visible behind the overlay but frozen: touches stop here.
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown().consume()
                    }
                },
            )
            it()
        }
    }
}

/** Room kept under the bench for the hint coin and the character. */
private val BottomClearance = 104.dp

/** The frame's margins; without the buddy in the corner, the bench takes the room the corner kept free. */
private fun Modifier.stepPadding(buddyInCorner: Boolean) =
    padding(
        start = Bench.Gutter,
        end = Bench.Gutter,
        top = Bench.Gutter,
        bottom = if (buddyInCorner) BottomClearance else Bench.Gutter,
    )

/** A touch anywhere outside the buddy's bubble closes it; the touch still reaches the step. */
private fun Modifier.closesSpeechOutside(
    speech: SpeechState,
    frame: () -> LayoutCoordinates?,
) = pointerInput(speech) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        frame()?.let { speech.dismissOutside(it.localToWindow(down.position)) }
    }
}

private val BenchGap = 16.dp
private val StepMaxWidth = 760.dp

@Composable
private fun TopStrip(
    header: StepHeader,
    muted: Boolean,
    actions: StepActions,
) {
    val title = KnackTheme.bench.title
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        RoundBenchButton(actions.onClose, stringResource(Res.string.close_label), Modifier.testTag("step-close")) {
            drawCross(it)
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            StepBeads(
                header.total,
                header.index,
                Modifier.testTag("step-beads"),
                critical = header.criticalSteps,
                contentDescription = stringResource(Res.string.step_counter, header.index + 1, header.total),
            )
        }
        RoundBenchButton(
            { actions.onMuteChange(!muted) },
            stringResource(if (muted) Res.string.unmute_label else Res.string.mute_label),
            Modifier.testTag("step-mute"),
        ) { drawSpeaker(title, muted) }
    }
}

@Composable
private fun Instruction(
    header: StepHeader,
    notice: StepNotice,
) {
    val bench = KnackTheme.bench
    Column(Modifier.padding(top = Bench.TitleGap)) {
        NoticeBadge(header, notice)
        val title =
            when (notice) {
                StepNotice.None -> header.title
                is StepNotice.Mistake -> notice.what
                is StepNotice.Critical -> notice.title
            }
        Text(
            title,
            style = KnackTheme.type.title,
            color = bench.title,
            modifier = Modifier.testTag("step-title"),
        )
        val caption =
            when (notice) {
                StepNotice.None -> header.caption
                is StepNotice.Mistake -> notice.doThis
                is StepNotice.Critical -> null
            }
        caption?.let {
            Text(
                it,
                style = KnackTheme.type.caption,
                color = bench.help,
                modifier = Modifier.padding(top = 4.dp).testTag("step-caption"),
            )
        }
    }
}

/** A critical mistake in practice stops the bench: what happened, why it matters, what to do. */
@Composable
private fun CriticalExplanation(notice: StepNotice.Critical) {
    BenchPanel(Modifier.fillMaxWidth().widthIn(max = 560.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Explained(stringResource(Res.string.what_happened), notice.what)
            Explained(stringResource(Res.string.why_it_matters), notice.why)
            Explained(stringResource(Res.string.do_this), notice.doThis)
        }
    }
}

@Composable
private fun Explained(
    label: String,
    text: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = KnackTheme.type.label, color = KnackTheme.bench.help)
        Text(text, style = KnackTheme.type.reading, color = KnackTheme.bench.title)
    }
}

/** The bottom corners: the hint coin (or, while paused, the retry button) and the buddy with its thought. */
@Composable
private fun BoxScope.StepCorners(
    critical: Boolean,
    buddy: BuddyState?,
    actions: StepActions,
    thought: Thought?,
    belly: BellyGlyph?,
    gaze: Offset?,
    speech: String?,
    speechState: SpeechState,
) {
    // While a critical mistake pauses the bench, the only way on is to retry.
    if (critical) {
        BrassButton(
            stringResource(Res.string.try_again),
            actions.onRetry,
            Modifier
                .align(Alignment.BottomStart)
                .safeContentPadding()
                .padding(start = Bench.Gutter, end = Bench.BuddyLane + Bench.Gutter, bottom = Bench.ButtonBottom)
                .fillMaxWidth()
                .testTag("step-retry"),
        )
    } else {
        actions.onHint?.let {
            HintButton(
                stringResource(Res.string.hint_label),
                it,
                Modifier
                    .align(Alignment.BottomStart)
                    .safeContentPadding()
                    .padding(start = Bench.Gutter, bottom = Bench.HintBottom)
                    .testTag("step-hint"),
                enabled = actions.hintEnabled,
            )
        }
    }
    var replay by remember { mutableIntStateOf(0) }
    // A screen that shows the buddy elsewhere (the intro, beside the model) leaves the corner empty.
    if (buddy != null) {
        BenchBuddy(
            buddy,
            Modifier
                .align(Alignment.BottomEnd)
                .safeContentPadding()
                .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom)
                .size(Bench.BuddySize)
                .squashClickable(speech != null, stringResource(Res.string.buddy_say_again)) { replay++ }
                .testTag("step-buddy"),
            belly = belly,
            gaze = gaze,
        )
    }
    // The buddy's words float above the footer, over the content, with the tail pointing down at it.
    val speechLane =
        Modifier
            .align(
                Alignment.BottomEnd,
            ).safeContentPadding()
            .padding(start = SpeechStart, end = SpeechEnd, bottom = SpeechBottom)
    BuddySpeech(speech, replay, speechState, speechLane)
    SayAgainBadge(
        speech != null && !speechState.visible,
        Modifier.align(Alignment.BottomEnd).byBuddyHead(),
    ) { replay++ }
    AnimatedVisibility(thought != null, speechLane) {
        thought?.let { BuddyThought(it.text, actions.onThoughtDismiss, actionLabel = it.actionLabel) }
    }
}

/**
 * Where the buddy's bubble sits: just above the footer (the check button's row), over the buddy's
 * corner, growing upward over the step. It never covers the check button, the hint coin or the buddy.
 */
private val SpeechStart = Bench.Gutter
private val SpeechEnd = Bench.BuddyEnd + 8.dp
private val SpeechBottom = BottomClearance + Bench.ButtonHeight + Bench.ButtonLip + 10.dp

/** The "say it again" badge sits right above the buddy's head, in its own column: it covers no button. */
private val BadgeEnd = Bench.BuddyEnd + 4.dp
private val BadgeBottom = Bench.BuddyBottom + Bench.BuddySize + 2.dp

private fun Modifier.byBuddyHead(): Modifier = safeContentPadding().padding(end = BadgeEnd, bottom = BadgeBottom)

/** The red badge above the title: on a critical step, and louder while a critical mistake pauses it. */
@Composable
private fun NoticeBadge(
    header: StepHeader,
    notice: StepNotice,
) {
    val text =
        when {
            notice is StepNotice.Critical -> stringResource(Res.string.critical_paused)
            header.critical && notice == StepNotice.None -> stringResource(Res.string.critical_label)
            else -> return
        }
    val tag = if (notice is StepNotice.Critical) Modifier.testTag("step-critical-paused") else Modifier
    CriticalBadge(text, tag)
    Spacer(Modifier.height(12.dp))
}
