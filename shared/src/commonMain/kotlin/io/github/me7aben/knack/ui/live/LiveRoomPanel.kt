package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alexzhirkevich.qrose.rememberQrCodePainter
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.bench_critical
import io.github.me7aben.knack.resources.bench_finished
import io.github.me7aben.knack.resources.bench_working
import io.github.me7aben.knack.resources.live_address
import io.github.me7aben.knack.resources.live_benches
import io.github.me7aben.knack.resources.live_class_label
import io.github.me7aben.knack.resources.live_log
import io.github.me7aben.knack.resources.live_menu_room
import io.github.me7aben.knack.resources.live_menu_teacher
import io.github.me7aben.knack.resources.live_more_can_join
import io.github.me7aben.knack.resources.live_no_network
import io.github.me7aben.knack.resources.live_phones_joined
import io.github.me7aben.knack.resources.live_ping_all
import io.github.me7aben.knack.resources.live_room_code
import io.github.me7aben.knack.resources.live_scan
import io.github.me7aben.knack.resources.live_waiting_students
import io.github.me7aben.knack.resources.live_window_title
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.SectionLabel
import io.github.me7aben.knack.ui.theme.drawBrassTarget
import org.jetbrains.compose.resources.stringResource

/** Someone in the teacher's room, as the panel shows them. */
@Immutable
data class RoomParticipant(
    val id: String,
    val name: String,
    val roundTripMillis: Long? = null,
    val progress: BenchProgress? = null,
)

/** What a student's bench says about the current practice. */
@Immutable
sealed interface BenchProgress {
    /** [done] of [steps] steps finished, with [errors] wrong answers so far. */
    data class Working(
        val done: Int,
        val steps: Int,
        val errors: Int,
    ) : BenchProgress

    /** Finished with [percent], or with a critical error (no grade). */
    data class Finished(
        val percent: Int,
        val critical: Boolean,
    ) : BenchProgress
}

private const val LOG_LINES = 12
private val BenchMinWidth = 168.dp

/**
 * Low enough for four rows of four benches in the room window; a long name on two lines or a third line (the round
 * trip) makes a bench taller.
 */
private val BenchHeight = 72.dp

/** The column at the right of the benches: the activity log and, before a class starts, the kits to pick from. */
private val SideWidth = 320.dp
private val CodeLetterSpacing = 4.sp

private val DeskPadding = 28.dp

/**
 * The teacher's view of the live room, on the cutting mat: the room code on a paper ticket with the
 * QR code of the join link, how many phones joined, one bench card per student (with the round trip
 * of their last answer) and a short activity log, grades written in [scale]. [side] goes under the log, in the
 * column at the right (the kit list), so it never takes height from the benches; [controls] is the row of buttons
 * at the bottom. Pure UI: the server that feeds it lives in the desktop app.
 */
@Composable
fun LiveRoomPanel(
    room: String,
    joinUri: String?,
    address: String?,
    participants: List<RoomParticipant>,
    log: List<RoomNote>,
    onPingAll: () -> Unit,
    modifier: Modifier = Modifier,
    scale: GradeScale = GradeScale.Percent,
    controls: @Composable RowScope.() -> Unit = {},
    side: @Composable ColumnScope.() -> Unit = {},
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(DeskPadding)) {
            RoomHeader(room, joinUri, address, participants.size)
            Spacer(Modifier.height(24.dp))
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel(stringResource(Res.string.live_benches))
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(BenchMinWidth),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(participants, key = { it.id }) { BenchCard(it, scale) }
                        item { EmptyBench(room, waiting = participants.isEmpty()) }
                    }
                }
                Column(Modifier.width(SideWidth).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    BenchPanel(Modifier.fillMaxWidth().weight(1f)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel(stringResource(Res.string.live_log))
                            // Newest at the bottom: when the panel is short, the oldest lines go out of view
                            // at the top.
                            Column(
                                Modifier.weight(1f).fillMaxWidth().clipToBounds(),
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
                            ) {
                                log.takeLast(LOG_LINES).forEach {
                                    Text(it.text(scale), style = KnackTheme.type.small, color = bench.help)
                                }
                            }
                        }
                    }
                    side()
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                BenchOutlinedButton(
                    stringResource(Res.string.live_ping_all),
                    onPingAll,
                    enabled = participants.isNotEmpty(),
                    modifier = Modifier.testTag("live-ping-all"),
                )
                Spacer(Modifier.weight(1f))
                controls()
            }
        }
    }
}

/** Where to join (address, ticket with the code and QR) and how many phones are in. */
@Composable
private fun RoomHeader(
    room: String,
    joinUri: String?,
    address: String?,
    count: Int,
) {
    val bench = KnackTheme.bench
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                stringResource(Res.string.live_class_label),
                style = KnackTheme.type.label,
                color = bench.brass,
            )
            Text(
                address?.let { "${stringResource(Res.string.live_address)}: $it" }
                    ?: stringResource(Res.string.live_no_network),
                style = KnackTheme.type.title,
                color = bench.title,
            )
        }
        RoomTicket(room, joinUri)
        Column(horizontalAlignment = Alignment.End) {
            Text(
                count.toString(),
                style = KnackTheme.type.title,
                color = bench.title,
                modifier = Modifier.testTag("live-count"),
            )
            Text(
                stringResource(Res.string.live_phones_joined),
                style = KnackTheme.type.help,
                color = bench.help,
            )
        }
    }
}

/** The room code on a paper ticket, with the QR code of the join link. */
@Composable
private fun RoomTicket(
    room: String,
    joinUri: String?,
) {
    val bench = KnackTheme.bench
    PaperCard {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (joinUri != null) {
                // White behind the code: phone cameras read dark-on-light best.
                Image(
                    rememberQrCodePainter(joinUri),
                    contentDescription = stringResource(Res.string.live_scan),
                    modifier = Modifier.background(Color.White).padding(6.dp).size(120.dp),
                )
            }
            Column {
                Text(
                    stringResource(Res.string.live_room_code),
                    style = KnackTheme.type.label,
                    color = bench.onPaperMuted,
                )
                Text(
                    room,
                    style = KnackTheme.type.grade.copy(letterSpacing = CodeLetterSpacing),
                    color = bench.brassShadow,
                    modifier = Modifier.testTag("live-room-code"),
                )
                if (joinUri != null) {
                    Text(
                        stringResource(Res.string.live_scan),
                        style = KnackTheme.type.smallBold,
                        color = bench.onPaper,
                    )
                }
            }
        }
    }
}

/** One student's bench: their name, how their practice goes and the round trip of their last answer. */
@Composable
private fun BenchCard(
    participant: RoomParticipant,
    scale: GradeScale,
) {
    val bench = KnackTheme.bench
    PaperCard(Modifier.fillMaxWidth().heightIn(min = BenchHeight).testTag("bench-${participant.name}")) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                participant.name,
                style = KnackTheme.type.bodyBold,
                color = bench.onPaper,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            participant.progress?.let { BenchProgressLine(it, scale) }
            // The round trip is only known after "Test with everyone"; until then there is nothing to show.
            participant.roundTripMillis?.let {
                Text("$it ms", style = KnackTheme.type.small, color = bench.onPaperMuted)
            }
        }
    }
}

@Composable
private fun BenchProgressLine(
    progress: BenchProgress,
    scale: GradeScale,
) {
    val bench = KnackTheme.bench
    val (text, color) =
        when (progress) {
            is BenchProgress.Working ->
                stringResource(Res.string.bench_working, progress.done, progress.steps, progress.errors) to
                    bench.onPaper
            is BenchProgress.Finished ->
                if (progress.critical) {
                    stringResource(Res.string.bench_critical) to KnackTheme.feedback.mistake
                } else {
                    stringResource(Res.string.bench_finished, scale.format(progress.percent)) to
                        bench.brassShadow
                }
        }
    Text(text, style = KnackTheme.type.smallBold, color = color, maxLines = 1)
}

/** A free bench, drawn as a dashed outline: where the next student will appear. */
@Composable
private fun EmptyBench(
    room: String,
    waiting: Boolean,
) {
    val outline = KnackTheme.bench.help
    Box(
        Modifier
            .fillMaxWidth()
            .height(BenchHeight)
            .drawBehind { drawBrassTarget(outline.copy(alpha = 0.6f), 14.dp.toPx(), halo = false) }
            .padding(12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (waiting) {
                stringResource(Res.string.live_waiting_students)
            } else {
                stringResource(Res.string.live_more_can_join, room)
            },
            style = KnackTheme.type.help,
            color = KnackTheme.bench.help,
            textAlign = TextAlign.Center,
        )
    }
}

/** Localized labels the desktop app needs around the panel (its menu and window title). */
object LiveRoomTexts {
    val menu: String
        @Composable get() = stringResource(Res.string.live_menu_teacher)

    val menuItem: String
        @Composable get() = stringResource(Res.string.live_menu_room)

    val windowTitle: String
        @Composable get() = stringResource(Res.string.live_window_title)
}
