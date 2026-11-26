package io.github.me7aben.knack.ui.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_kits
import io.github.me7aben.knack.resources.catalog_offline
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/** From this width the phone layout counts as roomy (a tablet held upright): centered, larger cards. */
internal val RoomyCatalogMinWidth = 600.dp
private val RoomyCatalogMaxWidth = 680.dp
private val RoomyCardMinWidth = 220.dp
private val CardMinWidth = 150.dp

/** The catalog as one scrolling column: the header, then the kits in a grid, then the offline note. */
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
    LazyVerticalGrid(
        columns = GridCells.Adaptive(if (roomy) RoomyCardMinWidth else CardMinWidth),
        modifier =
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .padding(horizontal = Bench.Gutter)
                .wrapContentWidth()
                .widthIn(max = RoomyCatalogMaxWidth),
        horizontalArrangement = Arrangement.spacedBy(KitGap),
        verticalArrangement = Arrangement.spacedBy(KitGap),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Header(streakDays, onJoinLive, liveClass, barAction)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            SectionLabel(stringResource(Res.string.catalog_kits), Modifier.padding(top = 4.dp))
        }
        notice?.let { item(span = { GridItemSpan(maxLineSpan) }) { it() } }
        if (kits.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { EmptyCatalog() }
        }
        items(kits, key = { it.id }) { kit ->
            KitCardView(kit, onPractice = { onPractice(kit) }, onExam = { onExam(kit) })
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                stringResource(Res.string.catalog_offline),
                style = KnackTheme.type.help,
                color = KnackTheme.bench.help,
                modifier = Modifier.padding(top = 4.dp, bottom = Bench.BuddySize + Bench.Gutter),
            )
        }
    }
}
