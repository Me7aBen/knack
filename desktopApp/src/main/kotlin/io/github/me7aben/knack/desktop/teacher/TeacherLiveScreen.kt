package io.github.me7aben.knack.desktop.teacher

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.desktop.live.LiveServer
import io.github.me7aben.knack.desktop.live.Participant
import io.github.me7aben.knack.desktop.live.localNetworkAddresses
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.TeacherKit
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.results.ClassSummary
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.live.BenchProgress
import io.github.me7aben.knack.ui.live.ClassCloseScreen
import io.github.me7aben.knack.ui.live.ClassControls
import io.github.me7aben.knack.ui.live.ClassKit
import io.github.me7aben.knack.ui.live.ClassKitList
import io.github.me7aben.knack.ui.live.ClassTexts
import io.github.me7aben.knack.ui.live.GradeScalePicker
import io.github.me7aben.knack.ui.live.LiveRoomPanel
import io.github.me7aben.knack.ui.live.RoomParticipant
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import java.io.IOException

/**
 * The teacher's live room: opens the server while it is on screen and closes it when it leaves, so
 * nothing listens on the network unless the teacher asked for it. The teacher starts a kit on every
 * phone, follows each bench, then ends the class to see the grades and export them for the LMS.
 * The kits are the bundled ones plus the teacher's own from [folder], which phones download from
 * the room. [exportFolder] gives the folder for a procedure id; tests pass a temporary one, and
 * their own [newServer] (given the catalog to serve) on a free port. Grades show in [scale] until the
 * teacher picks another one in the room or at the end; the exported files do not depend on it.
 */
@Composable
fun TeacherLiveScreen(
    modifier: Modifier = Modifier,
    scale: GradeScale = GradeScale.Percent,
    exportFolder: (String) -> File = { ClassExport.defaultFolder(it) },
    folder: TeacherKitFolder = remember { TeacherKitFolder() },
    newServer: (catalog: () -> List<TeacherKit>) -> LiveServer = { LiveServer(catalog = it) },
) {
    val own by folder.kits.collectAsState()
    val server = remember { newServer { folder.kits.value } }
    var port by remember { mutableStateOf<Int?>(null) }
    var bundled by remember { mutableStateOf<List<Procedure>>(emptyList()) }
    var closed by remember { mutableStateOf(false) }
    var chosenScale by remember(scale) { mutableStateOf(scale) }
    val results by server.liveClass.results.collectAsState()
    val current by server.liveClass.current.collectAsState()

    LaunchedEffect(server) {
        port =
            try {
                server.start()
            } catch (_: IOException) {
                null // Port busy or no network: the panel still shows the code, without a join link.
            }
    }
    LaunchedEffect(Unit) {
        bundled =
            BundledKits.all
                .map { BundledKits.load(it) }
                .filterIsInstance<KitState.Ready>()
                .map { it.procedure }
        folder.refresh()
    }
    // The teacher's kits after the bundled ones; a bundled id always wins, as on the phones.
    val kits = bundled + own.map { it.procedure }.filter { kit -> bundled.none { it.id == kit.id } }
    DisposableEffect(server) { onDispose { server.close() } }

    KnackTheme {
        Surface(modifier.fillMaxSize()) {
            val shownId = current?.procedureId ?: results.lastOrNull()?.record?.procedureId
            val procedure = kits.firstOrNull { it.id == shownId }
            if (closed && procedure != null) {
                ClassEnd(
                    server,
                    procedure,
                    results,
                    ScaleChoice(chosenScale) { chosenScale = it },
                    exportFolder,
                    onNewClass = { closed = false },
                )
            } else {
                Room(server, port, kits, ScaleChoice(chosenScale) { chosenScale = it }, onEnd = { closed = true })
            }
        }
    }
}

/** The room while the class runs: who is in, how each bench goes, and the class controls. */
@Composable
private fun Room(
    server: LiveServer,
    port: Int?,
    kits: List<Procedure>,
    scale: ScaleChoice,
    onEnd: () -> Unit,
) {
    val address = remember { localNetworkAddresses().firstOrNull() }
    val participants by server.participants.collectAsState()
    val log by server.log.collectAsState()
    val results by server.liveClass.results.collectAsState()
    val current by server.liveClass.current.collectAsState()
    val language = Locale.current.language
    val classKits = kits.map { ClassKit(it.id, it.title.forLanguage(language)) }
    var selected by remember { mutableStateOf<String?>(null) }
    val chosen = selected ?: classKits.firstOrNull()?.procedureId
    val running =
        current?.let { start ->
            classKits.firstOrNull { it.procedureId == start.procedureId }?.let { it to start.mode }
        }
    LiveRoomPanel(
        room = server.room.digits,
        joinUri = if (address != null && port != null) JoinLink(address, port, server.room).toUri() else null,
        address = address?.let { host -> port?.let { "$host:$it" } },
        participants = participants.map { it.toRoomParticipant() },
        log = log,
        onPingAll = server::pingAll,
        scale = scale.current,
        controls = {
            GradeScalePicker(scale.current, scale.onChange, Modifier.padding(end = 8.dp))
            ClassControls(
                kits = classKits,
                selected = chosen,
                onSelect = { selected = it },
                onStart = { mode ->
                    classKits.firstOrNull { it.procedureId == chosen }?.let { kit ->
                        server.liveClass.start(kit.procedureId, mode, kit.title)
                    }
                },
                results = results.size,
                onEnd = onEnd,
                running = running,
                kitsInline = false,
            )
        },
        side = {
            // Before the class starts, the kits sit under the activity log, beside the benches.
            if (running == null && chosen != null && classKits.isNotEmpty()) {
                ClassKitList(classKits, chosen, { selected = it }, Modifier.fillMaxWidth())
            }
        },
    )
}

/** The class at the end: grades, what to teach next time, and the export for the LMS. */
@Composable
private fun ClassEnd(
    server: LiveServer,
    procedure: Procedure,
    results: List<ClassResult>,
    scale: ScaleChoice,
    exportFolder: (String) -> File,
    onNewClass: () -> Unit,
) {
    var export by remember { mutableStateOf<Result<File>?>(null) }
    ClassCloseScreen(
        classTitle = ClassTexts.classTitle(server.room.digits),
        procedure = procedure,
        summary = ClassSummary.of(results.map { it.record }, procedure),
        scale = scale.current,
        onScaleChange = scale.onChange,
        onExport = {
            export =
                try {
                    val folder = exportFolder(procedure.id)
                    ClassExport.write(results, folder)
                    Result.success(folder)
                } catch (e: IOException) {
                    Result.failure(e)
                }
        },
        onNewClass = {
            server.liveClass.newClass()
            onNewClass()
        },
        note = export?.fold({ ClassTexts.exported(it.path) }, { ClassTexts.exportFailed(it.message.orEmpty()) }),
    )
}

/** The grade scale on screen and how the teacher changes it. */
private class ScaleChoice(
    val current: GradeScale,
    val onChange: (GradeScale) -> Unit,
)

private fun Participant.toRoomParticipant(): RoomParticipant =
    RoomParticipant(
        id = id,
        name = name,
        roundTripMillis = roundTripMillis,
        progress =
            progress?.let { BenchProgress.Working(it.done, it.steps, it.errors) }
                ?: lastResult?.let { BenchProgress.Finished(it.percent, it.criticalErrors > 0) },
    )
