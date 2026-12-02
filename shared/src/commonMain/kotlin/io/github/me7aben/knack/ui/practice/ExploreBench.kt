package io.github.me7aben.knack.ui.practice

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Step
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.explore_all_seen
import io.github.me7aben.knack.resources.explore_pick
import io.github.me7aben.knack.resources.intro_seen
import io.github.me7aben.knack.ui.feedback.FeedbackEvent
import io.github.me7aben.knack.ui.feedback.Haptic
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.feedback.rememberHaptics
import io.github.me7aben.knack.ui.intro.HotspotMarker
import io.github.me7aben.knack.ui.intro.MarkerTouch
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import org.jetbrains.compose.resources.stringResource

/**
 * The card under the drawing keeps one height, so the drawing and its markers never move; a long
 * explanation scrolls inside it.
 */
private val CardHeight = 156.dp

/** A drawing with no art of its own keeps this shape. */
private const val PLAIN_RATIO = 4f / 3f

/**
 * An explore step: the kit's drawing with a numbered marker on each point, and a card that explains
 * the open one. Nothing is wrong here; the footer button moves on once every point has been opened.
 */
@Composable
internal fun ExploreBench(
    session: PracticeSession,
    step: Step.Explore,
    kit: BundledKit,
    language: String,
) {
    val tour = (session.displayedDraft as Draft.Explored).tour
    val haptic = rememberHaptics()
    val feedback = rememberFeedback()
    val open: (String) -> Unit = { id ->
        if (tour.isNew(id)) {
            haptic.perform(Haptic.Light)
            feedback.play(FeedbackEvent.Tick)
        }
        session.edit(Draft.Explored(tour.open(id)))
    }
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ExploreDrawing(step, kit, tour, language, open, Modifier.weight(1f, fill = false))
        ExploreCard(step, tour, language, Modifier.height(CardHeight))
    }
}

@Composable
private fun ExploreDrawing(
    step: Step.Explore,
    kit: BundledKit,
    tour: IntroTour,
    language: String,
    onOpen: (String) -> Unit,
    modifier: Modifier,
) {
    val art = kit.stepArt(step)
    val ratio = art?.intrinsicSize?.let { it.width / it.height } ?: PLAIN_RATIO
    val shape = RoundedCornerShape(12.dp)
    BoxWithConstraints(
        modifier
            .aspectRatio(ratio, matchHeightConstraintsFirst = true)
            .clip(shape)
            .border(InkWidth, KnackTheme.bench.ink, shape)
            .testTag("explore-drawing"),
    ) {
        Image(
            art ?: ColorPainter(Color.Transparent),
            null,
            Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        step.points.forEach { point ->
            HotspotMarker(
                number = tour.numberOf(point.id),
                label = point.label.forLanguage(language),
                seen = point.id in tour.seen,
                selected = point.id == tour.selected,
                onClick = { onOpen(point.id) },
                modifier =
                    Modifier
                        .offset(maxWidth * point.x - MarkerTouch / 2, maxHeight * point.y - MarkerTouch / 2)
                        .testTag("explore-point-${point.id}"),
            )
        }
    }
}

@Composable
private fun ExploreCard(
    step: Step.Explore,
    tour: IntroTour,
    language: String,
    modifier: Modifier,
) {
    val bench = KnackTheme.bench
    PaperCard(modifier.fillMaxWidth().testTag("explore-card")) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                if (tour.allSeen) {
                    stringResource(Res.string.explore_all_seen)
                } else {
                    stringResource(Res.string.intro_seen, tour.seenCount, tour.ids.size)
                },
                style = KnackTheme.type.smallBold,
                color = if (tour.allSeen) bench.brassText else bench.onPaperMuted,
                modifier = Modifier.testTag("explore-progress"),
            )
            AnimatedContent(tour.selected, transitionSpec = { fadeIn() togetherWith fadeOut() }) { id ->
                val point = step.points.firstOrNull { it.id == id }
                // The explanation is read out when it changes.
                Box(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
                    if (point == null) {
                        Text(
                            stringResource(Res.string.explore_pick),
                            style = KnackTheme.type.body,
                            color = bench.onPaper,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${tour.numberOf(point.id)}. ${point.label.forLanguage(language)}",
                                style = KnackTheme.type.bodyBold,
                                color = bench.onPaper,
                            )
                            Text(
                                point.explain.forLanguage(language),
                                style = KnackTheme.type.body,
                                color = bench.onPaper,
                                modifier = Modifier.testTag("explore-explain"),
                            )
                        }
                    }
                }
            }
        }
    }
}
