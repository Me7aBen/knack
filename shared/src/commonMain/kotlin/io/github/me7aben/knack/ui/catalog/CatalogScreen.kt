package io.github.me7aben.knack.ui.catalog

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_critical
import io.github.me7aben.knack.resources.catalog_empty
import io.github.me7aben.knack.resources.catalog_exam
import io.github.me7aben.knack.resources.catalog_from_teacher
import io.github.me7aben.knack.resources.catalog_join
import io.github.me7aben.knack.resources.catalog_practice
import io.github.me7aben.knack.resources.catalog_steps
import io.github.me7aben.knack.resources.catalog_streak
import io.github.me7aben.knack.resources.catalog_streak_short
import io.github.me7aben.knack.resources.catalog_title
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchChip
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.drawShield
import kotlinx.coroutines.delay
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

    /** A digital multimeter with its leads. */
    Multimeter,

    /** A solar panel under the sun. */
    Solar,

    /** A bicycle wheel. */
    Wheel,

    /** The dengue mosquito. */
    Mosquito,

    /** An emergency backpack. */
    Backpack,

    /** A phone with a suspicious message. */
    ScamPhone,
}

/** Which shelf of the catalog a kit sits on. */
enum class KitCategory {
    /** Everyday safety in Peru: dengue, earthquakes, scams. Shown first. */
    Peru,

    /** Workshop and technical skills. */
    Skills,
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
    val category: KitCategory = KitCategory.Skills,
)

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
        BoxWithConstraints(Modifier.fillMaxSize()) {
            // A wide screen (tablet, desktop window, XR panel) gets two panes instead of a stretched phone.
            if (maxWidth >= WideCatalogMinWidth) {
                WideCatalog(
                    kits,
                    onPractice,
                    onExam,
                    onJoinLive,
                    streakDays,
                    buddy,
                    liveClass,
                    showBuddy,
                    barAction,
                    notice,
                    thought,
                    onThoughtDismiss,
                )
                return@BoxWithConstraints
            }
            // On a tablet held upright the phone layout is centered, with larger cards.
            PhoneCatalog(
                kits,
                onPractice,
                onExam,
                onJoinLive,
                streakDays,
                liveClass,
                barAction,
                notice,
                roomy = maxWidth >= RoomyCatalogMinWidth,
            )
            // No belly sign here: signs answer engine events, and nothing happened yet.
            // The open join card needs the corner, so the buddy steps aside.
            if (showBuddy && liveClass == null) {
                // On a phone the thought floats over the scrolling kits, so it leaves on its own.
                if (thought != null) {
                    LaunchedEffect(thought) {
                        delay(PHONE_THOUGHT_MILLIS)
                        onThoughtDismiss()
                    }
                }
                BuddyWithThought(
                    buddy,
                    thought,
                    onThoughtDismiss,
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(start = Bench.Gutter, end = Bench.BuddyEnd, bottom = Bench.BuddyBottom),
                )
            }
        }
    }
}

@Composable
internal fun Header(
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
internal fun KitCardView(
    kit: KitCard,
    onPractice: () -> Unit,
    onExam: () -> Unit,
    artHeight: Dp = KitArtHeight,
    titleLines: Int = 3,
) {
    val bench = KnackTheme.bench
    PaperCard(Modifier.fillMaxWidth().testTag("kit-${kit.id}"), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box {
                Canvas(Modifier.fillMaxWidth().height(artHeight)) {
                    when (kit.art) {
                        KitArt.Connector -> drawConnectorArt(bench)
                        KitArt.Breadboard -> drawBreadboardArt(bench)
                        KitArt.Toolbox -> drawToolboxArt(bench)
                        KitArt.Multimeter -> drawMultimeterArt(bench)
                        KitArt.Solar -> drawSolarArt(bench)
                        KitArt.Wheel -> drawWheelArt(bench)
                        KitArt.Mosquito -> drawMosquitoArt(bench)
                        KitArt.Backpack -> drawBackpackArt(bench)
                        KitArt.ScamPhone -> drawScamPhoneArt(bench)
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
                minLines = titleLines,
                maxLines = titleLines,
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
internal fun EmptyCatalog() {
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
internal val KitGap = 12.dp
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

/** How long the buddy's thought stays over the phone catalog before it goes. */
private const val PHONE_THOUGHT_MILLIS = 8_000L
