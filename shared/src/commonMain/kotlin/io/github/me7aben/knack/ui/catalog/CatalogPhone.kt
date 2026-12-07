package io.github.me7aben.knack.ui.catalog

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_offline
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/** From this width the phone layout counts as roomy (a tablet held upright): centered, larger cards. */
internal val RoomyCatalogMinWidth = 600.dp
private val RoomyCatalogMaxWidth = 680.dp
private val RoomyCardWidth = 200.dp
private val CardWidth = 160.dp
private val ShelfArtHeight = 56.dp

/**
 * The catalog as one scrolling column: the header, then one shelf per section (Peru first), each a
 * row of kit cards that slides sideways, then the offline note. With the shelves instead of one long
 * grid, every section shows on the first screen.
 */
@Composable
internal fun PhoneCatalog(
    kits: List<KitCard>,
    onPractice: (KitCard) -> Unit,
    onExam: (KitCard) -> Unit,
    onJoinLive: () -> Unit,
    streakDays: Int?,
    liveClass: (@Composable () -> Unit)?,
    barAction: (@Composable () -> Unit)?,
    notice: (@Composable () -> Unit)?,
    roomy: Boolean,
) {
    val sections = kitSections(kits)
    val gutter = Modifier.padding(horizontal = Bench.Gutter)
    LazyColumn(
        modifier =
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .wrapContentWidth()
                .widthIn(max = RoomyCatalogMaxWidth),
        verticalArrangement = Arrangement.spacedBy(KitGap),
        contentPadding = PaddingValues(bottom = Bench.BuddySize + Bench.Gutter),
    ) {
        item { Box(gutter) { Header(streakDays, onJoinLive, liveClass, barAction) } }
        notice?.let { item { Box(gutter) { it() } } }
        if (kits.isEmpty()) item { Box(gutter) { EmptyCatalog() } }
        items(sections, key = { it.tag }) { section ->
            Shelf(section, if (roomy) RoomyCardWidth else CardWidth, onPractice, onExam)
        }
        item {
            Text(
                stringResource(Res.string.catalog_offline),
                style = KnackTheme.type.help,
                color = KnackTheme.bench.help,
                modifier = gutter.padding(top = 4.dp),
            )
        }
    }
}

/** A section title and its kits in a row that slides sideways, from edge to edge of the screen. */
@Composable
private fun Shelf(
    section: KitSection,
    cardWidth: Dp,
    onPractice: (KitCard) -> Unit,
    onExam: (KitCard) -> Unit,
) {
    Column(Modifier.fillMaxWidth().testTag(section.tag), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(section.title, Modifier.padding(horizontal = Bench.Gutter).padding(top = 4.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Bench.Gutter),
            horizontalArrangement = Arrangement.spacedBy(KitGap),
        ) {
            section.kits.forEach { kit ->
                Box(Modifier.width(cardWidth)) {
                    KitCardView(kit, { onPractice(kit) }, { onExam(kit) }, artHeight = ShelfArtHeight)
                }
            }
        }
    }
}
