package io.github.me7aben.knack.ui.intro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.intro.IntroTour
import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.intro_all_seen
import io.github.me7aben.knack.resources.intro_pick
import io.github.me7aben.knack.resources.intro_seen
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import org.jetbrains.compose.resources.stringResource

private const val CARD_FADE = 32

/** What the open point is and what it is for, with how many points have been seen. */
@Composable
internal fun IntroInfoCard(
    intro: Intro,
    tour: IntroTour,
    language: String,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    val scroll = rememberScrollState()
    val paper = bench.paper
    PaperCard(modifier.fillMaxWidth().testTag("intro-card")) {
        // A long explanation scrolls inside the card; its bottom fades while there is more to read.
        Column(
            Modifier
                .drawWithContent {
                    drawContent()
                    if (scroll.canScrollForward) {
                        val fade = CARD_FADE.dp.toPx()
                        drawRect(
                            Brush.verticalGradient(listOf(paper.copy(alpha = 0f), paper), startY = size.height - fade),
                            topLeft = Offset(0f, size.height - fade),
                        )
                    }
                }.verticalScroll(scroll)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                if (tour.allSeen) {
                    stringResource(Res.string.intro_all_seen)
                } else {
                    stringResource(Res.string.intro_seen, tour.seenCount, tour.ids.size)
                },
                style = KnackTheme.type.smallBold,
                color = if (tour.allSeen) bench.brassText else bench.onPaperMuted,
                modifier = Modifier.testTag("intro-progress"),
            )
            AnimatedContent(tour.selected, transitionSpec = { fadeIn() togetherWith fadeOut() }) { id ->
                val open = intro.hotspots.firstOrNull { it.id == id }
                // The explanation is read out when it changes.
                Column(
                    Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (open == null) {
                        Text(stringResource(Res.string.intro_pick), style = KnackTheme.type.body, color = bench.onPaper)
                    } else {
                        Text(
                            "${tour.numberOf(open.id)}. ${open.label.forLanguage(language)}",
                            style = KnackTheme.type.bodyBold,
                            color = bench.onPaper,
                            modifier = Modifier.testTag("intro-label"),
                        )
                        Text(
                            open.explain.forLanguage(language),
                            style = KnackTheme.type.body,
                            color = bench.onPaper,
                            modifier = Modifier.testTag("intro-explain"),
                        )
                    }
                }
            }
        }
    }
}

/** Every point as a numbered button: the way to each one without turning the model, e.g. with a screen reader. */
@Composable
internal fun IntroPointList(
    intro: Intro,
    tour: IntroTour,
    language: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier.testTag("intro-points"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        intro.hotspots.forEach { hotspot ->
            HotspotMarker(
                number = tour.numberOf(hotspot.id),
                label = hotspot.label.forLanguage(language),
                seen = hotspot.id in tour.seen,
                selected = hotspot.id == tour.selected,
                onClick = { onOpen(hotspot.id) },
                modifier = Modifier.testTag("intro-point-${hotspot.id}"),
            )
        }
    }
}
