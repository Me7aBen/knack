package io.github.me7aben.knack.ui.intro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.intro_caption
import io.github.me7aben.knack.resources.intro_start
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.rememberBuddyState
import io.github.me7aben.knack.ui.feedback.Feedback
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.practice.PracticeStepFrame
import io.github.me7aben.knack.ui.practice.StepActions
import io.github.me7aben.knack.ui.practice.StepHeader
import io.github.me7aben.knack.ui.practice.contentLanguage
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.prefersReducedMotion
import org.jetbrains.compose.resources.stringResource

/**
 * The intro before a practice: the model on a turntable to turn and its numbered points to open,
 * each with its name and what it is for. Every point must be opened before [onStart] can be pressed,
 * so the intro is explored, never just read. It sits in the same frame as a practice step: close,
 * progress beads (one per point), sound, and the buddy, who cheers each new point.
 */
@Composable
fun IntroScreen(
    intro: Intro,
    feedback: Feedback,
    muted: Boolean,
    onMuteChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val language = contentLanguage()
    val buddy by rememberBuddyState(feedback)
    var tour by remember(intro) { mutableStateOf(IntroTour(intro.hotspots.map { it.id })) }
    val images = rememberTurntableImages(intro.model)
    val turntable = rememberTurntableState(prefersReducedMotion())
    val open: (String) -> Unit = { id ->
        val first = tour.isNew(id)
        tour = tour.open(id)
        feedback.play(
            when {
                !first -> FeedbackEvent.Tick
                tour.allSeen -> FeedbackEvent.StepComplete
                else -> FeedbackEvent.Correct
            },
        )
    }
    // From the list, the model also turns to show the point face on.
    val openFromList: (String) -> Unit = { id ->
        val here = turntable.position
        images.turntable
            ?.bestView(id, here)
            ?.takeIf { it != here }
            ?.let { turntable.turnBy(it - here) }
        open(id)
    }
    PracticeStepFrame(
        header =
            StepHeader(
                title = stringResource(IntroText.title(intro.model)),
                caption = intro.text?.forLanguage(language) ?: stringResource(Res.string.intro_caption),
                index = tour.seenCount,
                total = tour.ids.size,
            ),
        buddy = buddy,
        muted = muted,
        actions = StepActions(onClose = onClose, onMuteChange = onMuteChange),
        modifier = modifier.testTag("intro"),
        // The buddy leaves the corner and sits by the model, watching what the learner opens.
        buddyInCorner = false,
        footer = {
            BrassButton(
                stringResource(Res.string.intro_start),
                onStart,
                Modifier
                    .fillMaxWidth()
                    .wrapContentWidth()
                    .widthIn(min = 240.dp)
                    .testTag("intro-start"),
                enabled = tour.allSeen,
            )
        },
    ) {
        IntroBench(IntroParts(intro, images, turntable, tour, language, buddy), open, openFromList)
    }
}

/** What the bench of the intro shows, grouped so its layouts stay short. */
private class IntroParts(
    val intro: Intro,
    val images: TurntableImages,
    val turntable: TurntableState,
    val tour: IntroTour,
    val language: String,
    val buddy: BuddyState,
)

/**
 * The model and the card side by side on a wide bench, one above the other on a phone. On a phone the
 * model takes whatever height is left and never scrolls away; the card keeps a fixed height and only
 * its text scrolls, so opening a long point never pushes the model off the screen.
 */
@Composable
private fun IntroBench(
    parts: IntroParts,
    open: (String) -> Unit,
    openFromList: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        val viewer: @Composable (Modifier) -> Unit = {
            TurntableViewer(parts.intro, parts.images, parts.turntable, parts.tour, parts.language, open, it)
        }
        val panel: @Composable () -> Unit = {
            // The buddy peeks over the card's corner, beside the model and never on top of it.
            Box(Modifier.fillMaxWidth()) {
                IntroInfoCard(parts.intro, parts.tour, parts.language, Modifier.heightIn(max = CardMax))
                BenchBuddy(
                    parts.buddy,
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = -IntroBuddy * BUDDY_PEEK)
                        .size(IntroBuddy)
                        .testTag("intro-buddy"),
                    belly = null,
                    gaze = if (parts.tour.selected != null) BuddyLooksAtModel else null,
                )
            }
            IntroPointList(parts.intro, parts.tour, parts.language, openFromList)
        }
        if (width >= WideBench) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                viewer(Modifier.size(min(height, width * VIEWER_SHARE)))
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) { panel() }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                viewer(Modifier.weight(1f).aspectRatio(1f, matchHeightConstraintsFirst = true))
                panel()
            }
        }
    }
}

/** From the card's corner, up and to the left: where the model is. */
private val BuddyLooksAtModel = Offset(-0.8f, -0.6f)

/** How much of the buddy rises above the card's top edge. */
private const val BUDDY_PEEK = 0.72f

/** The buddy beside the model, smaller than in a practice corner. */
private val IntroBuddy = 72.dp

/** On a phone, the card's height; a longer explanation scrolls inside it. */
private val CardMax = 170.dp

/** From this width the card goes beside the model. */
private val WideBench = 600.dp

private const val VIEWER_SHARE = 0.55f
