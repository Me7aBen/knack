package io.github.me7aben.knack.ui.live

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.room_answered
import io.github.me7aben.knack.resources.room_checked_everyone
import io.github.me7aben.knack.resources.room_closed
import io.github.me7aben.knack.resources.room_finished
import io.github.me7aben.knack.resources.room_finished_critical
import io.github.me7aben.knack.resources.room_joined
import io.github.me7aben.knack.resources.room_left
import io.github.me7aben.knack.resources.room_opened
import io.github.me7aben.knack.resources.room_sent
import io.github.me7aben.knack.resources.room_sent_everyone
import io.github.me7aben.knack.resources.room_started
import io.github.me7aben.knack.resources.room_started_exam
import io.github.me7aben.knack.scoring.GradeScale
import org.jetbrains.compose.resources.stringResource

/** One line of the teacher's activity log, worded by the screen in the app's language. */
@Immutable
sealed interface RoomNote {
    data class Opened(
        val room: String,
        val port: Int,
    ) : RoomNote

    data object Closed : RoomNote

    data object CheckedEveryone : RoomNote

    data class Joined(
        val name: String,
    ) : RoomNote

    data class Left(
        val name: String,
    ) : RoomNote

    /** A message passed from one phone to another, or to everyone when [to] is null. */
    data class Relayed(
        val from: String,
        val to: String?,
        val type: String,
    ) : RoomNote

    data class Answered(
        val name: String,
        val millis: Long,
    ) : RoomNote

    /** The teacher asked the class to open the procedure [title]. */
    data class Started(
        val title: String,
        val mode: Mode,
    ) : RoomNote

    /** [name] finished with [percent], or with a critical error (and then no grade). */
    data class Finished(
        val name: String,
        val percent: Int,
        val critical: Boolean,
    ) : RoomNote
}

/** The note as a short sentence, with grades in [scale]. */
@Composable
internal fun RoomNote.text(scale: GradeScale = GradeScale.Percent): String =
    when (this) {
        is RoomNote.Opened -> stringResource(Res.string.room_opened, room)
        RoomNote.Closed -> stringResource(Res.string.room_closed)
        RoomNote.CheckedEveryone -> stringResource(Res.string.room_checked_everyone)
        is RoomNote.Joined -> stringResource(Res.string.room_joined, name)
        is RoomNote.Left -> stringResource(Res.string.room_left, name)
        is RoomNote.Relayed ->
            if (to == null) {
                stringResource(Res.string.room_sent_everyone, from)
            } else {
                stringResource(Res.string.room_sent, from, to)
            }
        is RoomNote.Answered -> stringResource(Res.string.room_answered, name, millis)
        is RoomNote.Started ->
            stringResource(if (mode == Mode.Exam) Res.string.room_started_exam else Res.string.room_started, title)
        is RoomNote.Finished ->
            if (critical) {
                stringResource(Res.string.room_finished_critical, name)
            } else {
                stringResource(Res.string.room_finished, name, scale.format(percent))
            }
    }
