package io.github.me7aben.knack.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_offline
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.BuddyThought
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/** From this width the catalog uses two panes: the welcome on the left, the kits on the right. */
internal val WideCatalogMinWidth = 840.dp

/** The welcome pane: as wide as a phone screen, so the join button and the live card keep their size. */
private val WelcomeWidth = 360.dp
private val WideCardMinWidth = 240.dp
private val WideCatalogMaxWidth = 1280.dp
private val WideArtHeight = 110.dp
private val PaneGap = 32.dp

/**
 * The catalog on a wide screen. The left pane greets, offers the live class and holds the buddy with
 * its thought; the right pane lays the kits out in larger cards, so the width is used instead of
 * leaving a phone column at the edge.
 */
@Composable
internal fun WideCatalog(
    kits: List<KitCard>,
    onPractice: (KitCard) -> Unit,
    onExam: (KitCard) -> Unit,
    onJoinLive: () -> Unit,
    streakDays: Int?,
    buddy: BuddyState,
    liveClass: (@Composable () -> Unit)?,
    showBuddy: Boolean,
    barAction: (@Composable () -> Unit)?,
    notice: (@Composable () -> Unit)?,
    thought: String?,
    onThoughtDismiss: () -> Unit,
) {
    val sections = kitSections(kits)
    Row(
        Modifier
            .fillMaxSize()
            .safeContentPadding()
            .padding(horizontal = Bench.Gutter)
            // On a very large screen the two panes stay together in the middle.
            .wrapContentWidth()
            .widthIn(max = WideCatalogMaxWidth)
            .testTag("catalog-wide"),
        horizontalArrangement = Arrangement.spacedBy(PaneGap),
    ) {
        Column(Modifier.width(WelcomeWidth).fillMaxHeight()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Header(streakDays, onJoinLive, liveClass, barAction)
                Text(
                    stringResource(Res.string.catalog_offline),
                    style = KnackTheme.type.help,
                    color = KnackTheme.bench.help,
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
            // The open join card needs the room, so the buddy steps aside while it is open.
            if (showBuddy && liveClass == null) {
                BuddyWithThought(buddy, thought, onThoughtDismiss, Modifier.padding(bottom = Bench.BuddyBottom))
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(WideCardMinWidth),
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(KitGap),
            verticalArrangement = Arrangement.spacedBy(KitGap),
        ) {
            notice?.let { item(span = { GridItemSpan(maxLineSpan) }) { it() } }
            if (kits.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { EmptyCatalog() }
            for ((index, section) in sections.withIndex()) {
                item(key = section.tag, span = { GridItemSpan(maxLineSpan) }) {
                    // The first title is level with the top bar of the welcome pane.
                    val top = if (index == 0) Bench.Gutter + 14.dp else 12.dp
                    SectionLabel(section.title, Modifier.padding(top = top).testTag(section.tag))
                }
                items(section.kits, key = { it.id }) { kit ->
                    KitCardView(kit, { onPractice(kit) }, { onExam(kit) }, artHeight = WideArtHeight, titleLines = 2)
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) { Column(Modifier.padding(bottom = Bench.Gutter)) {} }
        }
    }
}

/**
 * The buddy with its thought beside it, in the space kept free under the kits, so the thought never
 * covers a button.
 */
@Composable
internal fun BuddyWithThought(
    buddy: BuddyState,
    thought: String?,
    onThoughtDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        thought?.let {
            BuddyThought(
                it,
                onThoughtDismiss,
                Modifier.weight(1f, fill = false).padding(end = 4.dp).testTag("catalog-thought"),
            )
        }
        BenchBuddy(buddy, Modifier.size(Bench.BuddySize).testTag("catalog-buddy"), belly = null)
    }
}
