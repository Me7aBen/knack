package io.github.me7aben.knack.ui.catalog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_critical
import io.github.me7aben.knack.resources.catalog_empty
import io.github.me7aben.knack.resources.catalog_exam
import io.github.me7aben.knack.resources.catalog_from_teacher
import io.github.me7aben.knack.resources.catalog_join
import io.github.me7aben.knack.resources.catalog_kits
import io.github.me7aben.knack.resources.catalog_offline
import io.github.me7aben.knack.resources.catalog_practice
import io.github.me7aben.knack.resources.catalog_steps
import io.github.me7aben.knack.resources.catalog_streak
import io.github.me7aben.knack.resources.catalog_streak_short
import io.github.me7aben.knack.resources.catalog_title
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.BuddyThought
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchChip
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.SectionLabel
import io.github.me7aben.knack.ui.theme.drawShield
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** What the drawing on a kit card shows. */
enum class KitArt {
    /** A modular plug with its eight contacts. */
    Connector,

    /** A breadboard with a resistor and a lit LED. */
    Breadboard,

    /** A generic kit: a small toolbox. */
    Toolbox,
}

/** One kit on the catalog, as the screen shows it. */
@Immutable
data class KitCard(
    val id: String,
    val title: String,
    val steps: Int,
    val criticalSteps: Int = 0,
    val art: KitArt = KitArt.Toolbox,
    /** True for a kit downloaded from a teacher's class, not shipped with the app. */
    val fromTeacher: Boolean = false,
)

private val CardMinWidth = 150.dp

/**
 * The home screen: kits laid on the cutting mat as paper cards, each with Practice and Exam, and
 * the optional way into a live class. Stateless: the caller passes [kits] and handles the clicks.
 * [liveClass] is shown under the join button when the learner opens it; [barAction] sits at the end
 * of the top bar (e.g. the sound toggle). [notice] goes above the kits (e.g. kits still loading, or
 * a kit that could not be opened). [thought] rises from the buddy (e.g. about the streak) until
 * [onThoughtDismiss].
 */
@Composable
fun CatalogScreen(
    kits: List<KitCard>,
    onPractice: (KitCard) -> Unit,
    onExam: (KitCard) -> Unit,
    onJoinLive: () -> Unit,
    modifier: Modifier = Modifier,
    streakDays: Int? = null,
    buddy: BuddyState = BuddyState(Mood.Happy),
    liveClass: (@Composable () -> Unit)? = null,
    showBuddy: Boolean = true,
    barAction: (@Composable () -> Unit)? = null,
    notice: (@Composable () -> Unit)? = null,
    thought: String? = null,
    onThoughtDismiss: () -> Unit = {},
) {
    CuttingMat(modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CardMinWidth),
            modifier = Modifier.fillMaxSize().safeContentPadding().padding(horizontal = Bench.Gutter),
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
        // No belly sign here: signs answer engine events, and nothing happened yet.
        // The open join card needs the corner, so the buddy steps aside.
        if (showBuddy && liveClass == null) {
            // The thought sits beside the buddy, in the space kept free under the kits, so it never covers a button.
            Row(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = Bench.Gutter, end = Bench.BuddyEnd, bottom = Bench.BuddyBottom),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
    }
}

@Composable
private fun Header(
    streakDays: Int?,
    onJoinLive: () -> Unit,
    liveClass: (@Composable () -> Unit)?,
    barAction: (@Composable () -> Unit)?,
) {
    val bench = KnackTheme.bench
    Column(Modifier.padding(top = Bench.Gutter), verticalArrangement = Arrangement.spacedBy(Bench.TitleGap)) {
        Row(Modifier.height(Bench.BarHeight), verticalAlignment = Alignment.CenterVertically) {
            Text(
                APP_NAME,
                style = KnackTheme.type.bar,
                color = bench.title,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                streakDays?.let { StreakPill(it) }
                barAction?.invoke()
            }
        }
        Text(
            stringResource(Res.string.catalog_title),
            style = KnackTheme.type.title,
            color = bench.title,
        )
        JoinLiveTicket(onJoinLive)
        liveClass?.invoke()
    }
}

/** The streak as a short dark pill with a brass bolt ("⚡ 3 days"); screen readers hear it whole. */
@Composable
private fun StreakPill(days: Int) {
    val bench = KnackTheme.bench
    val whole = pluralStringResource(Res.plurals.catalog_streak, days, days)
    Row(
        Modifier
            .clearAndSetSemantics { contentDescription = whole }
            .testTag("catalog-streak")
            .background(bench.card, CircleShape)
            .border(2.dp, bench.cardLine, CircleShape)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("⚡", style = KnackTheme.type.label, color = bench.brassButton)
        Text(
            pluralStringResource(Res.plurals.catalog_streak_short, days, days),
            style = KnackTheme.type.label,
            color = bench.title,
        )
    }
}

/** The way into a live class: the main brass button with a QR mark. */
@Composable
private fun JoinLiveTicket(onClick: () -> Unit) {
    val bench = KnackTheme.bench
    BrassButton(
        stringResource(Res.string.catalog_join),
        onClick,
        Modifier.widthIn(max = 520.dp).fillMaxWidth().testTag("catalog-join"),
        leading = { Canvas(Modifier.size(22.dp)) { drawQrGlyph(bench.ink) } },
    )
}

@Composable
private fun KitCardView(
    kit: KitCard,
    onPractice: () -> Unit,
    onExam: () -> Unit,
) {
    val bench = KnackTheme.bench
    PaperCard(Modifier.fillMaxWidth().testTag("kit-${kit.id}"), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box {
                Canvas(Modifier.fillMaxWidth().height(KitArtHeight)) {
                    when (kit.art) {
                        KitArt.Connector -> drawConnectorArt(bench)
                        KitArt.Breadboard -> drawBreadboardArt(bench)
                        KitArt.Toolbox -> drawToolboxArt(bench)
                    }
                }
                if (kit.fromTeacher) {
                    BenchChip(
                        stringResource(Res.string.catalog_from_teacher),
                        Modifier.align(Alignment.TopEnd).testTag("kit-from-teacher"),
                        color = bench.brassButton,
                        filled = true,
                    )
                }
            }
            Text(
                kit.title,
                style = KnackTheme.type.captionBold,
                color = bench.onPaper,
                // Three lines fit the longest Spanish titles; the same minimum keeps the cards of a row level.
                minLines = 3,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
            KitCounts(kit)
            Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CardButton(stringResource(Res.string.catalog_practice), onPractice, filled = true)
                CardButton(stringResource(Res.string.catalog_exam), onExam, filled = false)
            }
        }
    }
}

@Composable
private fun EmptyCatalog() {
    PaperCard(Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
        Box(Modifier.padding(20.dp)) {
            Text(stringResource(Res.string.catalog_empty), style = KnackTheme.type.body)
        }
    }
    Spacer(Modifier.height(8.dp))
}

/** A 48 dp button inside a kit card: brass for practice, outlined for the exam. */
@Composable
private fun CardButton(
    text: String,
    onClick: () -> Unit,
    filled: Boolean,
) {
    val bench = KnackTheme.bench
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (filled) bench.brassButton else bench.paper)
            .border(2.dp, bench.ink, CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = KnackTheme.type.label, color = bench.ink)
    }
}

private const val APP_NAME = "Knack"
private val KitGap = 12.dp
private val KitArtHeight = 70.dp

/** How many steps the kit has and, when any, how many are critical. */
@Composable
private fun KitCounts(kit: KitCard) {
    val bench = KnackTheme.bench
    // On a narrow card "1 critical" moves to its own line whole instead of breaking in two.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            pluralStringResource(Res.plurals.catalog_steps, kit.steps, kit.steps),
            style = KnackTheme.type.small,
            color = bench.onPaperMuted,
            maxLines = 1,
        )
        if (kit.criticalSteps > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val red = KnackTheme.feedback.critical
                Canvas(Modifier.size(14.dp)) { drawShield(red, Color.White) }
                Text(
                    pluralStringResource(Res.plurals.catalog_critical, kit.criticalSteps, kit.criticalSteps),
                    style = KnackTheme.type.smallBold,
                    color = red,
                    maxLines = 1,
                )
            }
        }
    }
}
