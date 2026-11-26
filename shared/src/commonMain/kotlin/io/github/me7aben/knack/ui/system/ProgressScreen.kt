package io.github.me7aben.knack.ui.system

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.day_fri
import io.github.me7aben.knack.resources.day_mon
import io.github.me7aben.knack.resources.day_sat
import io.github.me7aben.knack.resources.day_sun
import io.github.me7aben.knack.resources.day_thu
import io.github.me7aben.knack.resources.day_tue
import io.github.me7aben.knack.resources.day_wed
import io.github.me7aben.knack.resources.progress_best
import io.github.me7aben.knack.resources.progress_kits
import io.github.me7aben.knack.resources.progress_none
import io.github.me7aben.knack.resources.progress_note
import io.github.me7aben.knack.resources.progress_streak
import io.github.me7aben.knack.resources.progress_title
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import io.github.me7aben.knack.ui.theme.drawCheck
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private val Weekdays =
    listOf(
        Res.string.day_mon,
        Res.string.day_tue,
        Res.string.day_wed,
        Res.string.day_thu,
        Res.string.day_fri,
        Res.string.day_sat,
        Res.string.day_sun,
    )
private const val DAYS_IN_WEEK = 7
private const val FULL_PERCENT = 100f
private const val DIVIDER_ALPHA = 0.1f
private val MeterWidth = 100.dp

/**
 * The learner's own progress: the streak with this week's days (Monday first) and the best exam
 * grade per kit, shown in [scale]. Only what the learner did, never a ranking.
 */
@Composable
fun ProgressScreen(
    streakDays: Int,
    bestStreak: Int,
    week: List<Boolean>,
    kits: List<KitProgress>,
    modifier: Modifier = Modifier,
    scale: GradeScale = GradeScale.Twenty,
    showBuddy: Boolean = true,
) {
    require(week.size == DAYS_IN_WEEK) { "The week has $DAYS_IN_WEEK days, Monday first" }
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Bench.Gutter,
                    end = Bench.Gutter,
                    top = Bench.Gutter,
                    bottom =
                        Bench.BuddySize + Bench.Gutter,
                ).wrapContentWidth()
                // Centered and no wider than a phone held sideways: on a tablet the rows keep their labels
                // near their controls.
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Bench.CardGap),
        ) {
            Text(
                stringResource(Res.string.progress_title),
                style = KnackTheme.type.bar,
                color = bench.title,
                modifier = Modifier.heightIn(min = Bench.BarHeight).wrapContentHeight(),
            )
            BenchPanel(Modifier.fillMaxWidth()) { Streak(streakDays, bestStreak, week) }
            BenchPanel(Modifier.fillMaxWidth()) {
                Column {
                    SectionLabel(stringResource(Res.string.progress_kits), Modifier.padding(bottom = 4.dp))
                    if (kits.isEmpty()) {
                        Text(
                            stringResource(Res.string.progress_none),
                            style = KnackTheme.type.help,
                            color = bench.help,
                        )
                    }
                    kits.forEachIndexed { i, kit ->
                        if (i > 0) HorizontalDivider(color = bench.title.copy(alpha = DIVIDER_ALPHA))
                        KitRow(kit, scale)
                    }
                }
            }
            BenchPanel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.progress_note), style = KnackTheme.type.help, color = bench.help)
            }
        }
        if (showBuddy) {
            BenchBuddy(
                BuddyState(Mood.Happy),
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom)
                    .size(Bench.BuddySize),
                belly = null,
            )
        }
    }
}

@Composable
private fun Streak(
    streakDays: Int,
    bestStreak: Int,
    week: List<Boolean>,
) {
    val bench = KnackTheme.bench
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                streakDays.toString(),
                style = KnackTheme.type.figure,
                color = bench.brassButton,
                modifier = Modifier.alignByBaseline().testTag("progress-streak"),
            )
            Text(
                pluralStringResource(Res.plurals.progress_streak, streakDays),
                style = KnackTheme.type.bodyBold,
                color = bench.title,
                modifier = Modifier.alignByBaseline(),
            )
            Text(
                stringResource(Res.string.progress_best, bestStreak),
                style = KnackTheme.type.small,
                color = bench.help,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f).alignByBaseline(),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            week.forEachIndexed { i, done ->
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val shape = RoundedCornerShape(12.dp)
                    Canvas(
                        Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .background(if (done) bench.brassButton else bench.title.copy(alpha = 0.08f), shape)
                            .border(2.dp, if (done) bench.ink else bench.cardLine, shape)
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                    ) { if (done) drawCheck(bench.ink) else drawCircle(bench.title, 1.5.dp.toPx()) }
                    Text(stringResource(Weekdays[i]), style = KnackTheme.type.small, color = bench.help)
                }
            }
        }
    }
}

@Composable
private fun KitRow(
    kit: KitProgress,
    scale: GradeScale,
) {
    val bench = KnackTheme.bench
    Row(
        Modifier.fillMaxWidth().padding(vertical = 9.dp).testTag("progress-${kit.id}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            kit.title,
            style = KnackTheme.type.caption,
            color = bench.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(Modifier.width(MeterWidth).height(14.dp).background(bench.title.copy(alpha = 0.1f), CircleShape)) {
            kit.bestPercent?.let {
                Box(
                    Modifier
                        .fillMaxWidth(it / FULL_PERCENT)
                        .height(14.dp)
                        .background(bench.brassButton, CircleShape),
                )
            }
        }
        Text(
            kit.bestPercent?.let(scale::format) ?: "—",
            style = KnackTheme.type.small,
            color = bench.help,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp),
        )
    }
}
