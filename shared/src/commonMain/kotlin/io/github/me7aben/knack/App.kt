package io.github.me7aben.knack

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.KitShelf
import io.github.me7aben.knack.history.ProgressSummary
import io.github.me7aben.knack.history.StreakNote
import io.github.me7aben.knack.history.localNow
import io.github.me7aben.knack.history.rememberAttemptHistory
import io.github.me7aben.knack.history.rememberKitShelf
import io.github.me7aben.knack.live.ClassProgress
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.live.ClassStart
import io.github.me7aben.knack.live.IncomingLinks
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.live.LiveStatus
import io.github.me7aben.knack.live.TeacherCatalog
import io.github.me7aben.knack.live.TeacherKitSync
import io.github.me7aben.knack.live.classStart
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.buddy_streak_done
import io.github.me7aben.knack.resources.buddy_streak_keep
import io.github.me7aben.knack.resources.buddy_streak_restart
import io.github.me7aben.knack.resources.buddy_streak_start
import io.github.me7aben.knack.resources.nav_practice
import io.github.me7aben.knack.resources.nav_progress
import io.github.me7aben.knack.resources.nav_settings
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.feedback.ProvideFeedback
import io.github.me7aben.knack.ui.feedback.SoundToggle
import io.github.me7aben.knack.ui.feedback.rememberSettingsStore
import io.github.me7aben.knack.ui.feedback.rememberSoundMuted
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.kit.isFromTeacher
import io.github.me7aben.knack.ui.kit.toKitState
import io.github.me7aben.knack.ui.live.JoinLiveCard
import io.github.me7aben.knack.ui.live.ReceiveJoinLinks
import io.github.me7aben.knack.ui.nav.BackStack
import io.github.me7aben.knack.ui.nav.KitNotices
import io.github.me7aben.knack.ui.nav.PracticeRoute
import io.github.me7aben.knack.ui.nav.ResultRoute
import io.github.me7aben.knack.ui.nav.Screen
import io.github.me7aben.knack.ui.nav.SystemBack
import io.github.me7aben.knack.ui.nav.card
import io.github.me7aben.knack.ui.system.AppSettings
import io.github.me7aben.knack.ui.system.AppSettingsState
import io.github.me7aben.knack.ui.system.DailyReminder
import io.github.me7aben.knack.ui.system.FirstRunScreen
import io.github.me7aben.knack.ui.system.KitProgress
import io.github.me7aben.knack.ui.system.ProgressScreen
import io.github.me7aben.knack.ui.system.ProvideAppLanguage
import io.github.me7aben.knack.ui.system.SettingsScreen
import io.github.me7aben.knack.ui.system.StoredSettings
import io.github.me7aben.knack.ui.system.rememberReminderScheduler
import io.github.me7aben.knack.ui.theme.BenchNavBar
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.NavItem
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private enum class Tab { Practice, Progress, Settings }

/** On this device the learner has no name: the history is theirs alone. */
private const val LOCAL_LEARNER = ""

/**
 * Root composable shared by every platform: the bundled kits, the back stack and the screens.
 * [history] is where finished attempts go and [shelf] where kits from a teacher are kept; the
 * device's own database unless a test passes others.
 */
@Composable
fun App(
    history: AttemptHistory = rememberAttemptHistory(),
    shelf: KitShelf = rememberKitShelf(),
) {
    val store = rememberSettingsStore()
    val (soundMuted, setSoundMuted) = rememberSoundMuted(store)
    val reminders = rememberReminderScheduler()
    val app = remember(store, reminders) { AppSettingsState(StoredSettings(store), reminders) }
    val settings = app.settings
    val backStack = remember { BackStack() }
    // Above the language switch, so changing the language keeps the open tab.
    val tab = rememberSaveable { mutableStateOf(Tab.Practice) }
    // Lives as long as the app, so a save outlives the practice screen that asked for it.
    val appScope = rememberCoroutineScope()
    val kits = rememberKits(shelf)
    val ready = kits.orEmpty().filterIsInstance<KitState.Ready>()
    // The live class outlives the screens: joining in the catalog stays joined during a practice.
    val liveClient = remember(appScope) { LiveClient(appScope) }
    DisposableEffect(liveClient) { onDispose { liveClient.leave() } }
    val sync = remember(shelf) { TeacherKitSync(TeacherCatalog(), shelf) { localNow().epochMillis } }
    FollowTheTeacher(liveClient, ready, backStack, sync)
    // A join link that opened the app (the teacher's QR code) goes to the catalog's join card.
    val incomingLink by IncomingLinks.pending.collectAsState()
    LaunchedEffect(incomingLink) { if (incomingLink != null && backStack.current != Screen.Home) backStack.reset() }
    val streakSeen = remember { mutableStateOf<Pair<StreakNote, Int>?>(null) }
    // The system back gesture: close the practice or result, then go back to the first tab; on the
    // catalog it is left to the system, which leaves the app.
    SystemBack(enabled = app.firstRunDone && (backStack.size > 1 || tab.value != Tab.Practice)) {
        if (!backStack.pop()) tab.value = Tab.Practice
    }
    ProvideAppLanguage(settings.language) {
        DailyReminder(settings, reminders)
        KnackTheme {
            ProvideFeedback(muted = soundMuted, vibrate = settings.vibration) {
                if (!app.firstRunDone) {
                    FirstRunScreen(onStart = app::finishFirstRun)
                } else {
                    when (val screen = backStack.current) {
                        Screen.Home ->
                            Home(
                                kits,
                                tab,
                                app,
                                soundMuted,
                                setSoundMuted,
                                backStack,
                                history,
                                liveClient,
                                streakSeen,
                            )
                        is Screen.Practice ->
                            Attempt(
                                screen,
                                ready,
                                soundMuted,
                                setSoundMuted,
                                backStack,
                                settings.gradeScale,
                                liveClient,
                            ) {
                                appScope.launch { history.save(it, localNow()) }
                            }
                        is Screen.Result -> ResultRoute(screen, settings.gradeScale, backStack)
                    }
                }
            }
        }
    }
}

/**
 * A practice of one kit. A finished attempt goes to [save] and, in a live class, to the teacher;
 * a one-step drill does neither.
 */
@Composable
private fun Attempt(
    screen: Screen.Practice,
    ready: List<KitState.Ready>,
    soundMuted: Boolean,
    setSoundMuted: (Boolean) -> Unit,
    backStack: BackStack,
    gradeScale: GradeScale,
    liveClient: LiveClient,
    save: (ResultRecord) -> Unit,
) {
    val kit = ready.firstOrNull { it.kit.id == screen.kitId }
    if (kit == null) {
        LaunchedEffect(screen) { backStack.reset() }
        return
    }
    PracticeRoute(
        screen,
        kit,
        soundMuted,
        setSoundMuted,
        backStack,
        onFinished = { state ->
            if (screen.onlyStep != null) return@PracticeRoute
            val record = ResultRecord.from(state, LOCAL_LEARNER, gradeScale)
            save(record)
            liveClient.name?.let { name ->
                val shared = record.copy(learner = name)
                liveClient.sendResult(ClassResult.of(state, shared))
            }
        },
        onProgress = { state ->
            if (liveClient.name != null) liveClient.send(ClassProgress.of(state).toEnvelope())
        },
    )
}

/** The join card on the catalog while [show], filled from [link] when a QR code opened the app. */
private fun liveCard(
    show: Boolean,
    client: LiveClient,
    link: JoinLink?,
    onClose: () -> Unit,
): (@Composable () -> Unit)? =
    if (show) {
        { JoinLiveCard(client, Modifier.widthIn(max = 520.dp), link, onClose) }
    } else {
        null
    }

/** The tabs: the catalog of bundled kits, progress and settings. */
@Composable
private fun Home(
    kits: List<KitState>?,
    tabState: MutableState<Tab>,
    app: AppSettingsState,
    soundMuted: Boolean,
    setSoundMuted: (Boolean) -> Unit,
    backStack: BackStack,
    history: AttemptHistory,
    liveClient: LiveClient,
    streakSeen: MutableState<Pair<StreakNote, Int>?>,
) {
    val settings = app.settings
    var tab by tabState
    var showLive by remember { mutableStateOf(false) }
    var joinLink by remember { mutableStateOf<JoinLink?>(null) }
    ReceiveJoinLinks {
        tab = Tab.Practice
        showLive = true
        joinLink = it
    }
    val ready = kits.orEmpty().filterIsInstance<KitState.Ready>()
    // Null until the database answers, so the buddy never comments on an empty history by mistake.
    val attempts by history.attempts.collectAsState(initial = null)
    val summary = remember(attempts) { attempts?.let { ProgressSummary.of(it, localNow()) } }
    val streak = summary?.let { StreakNote.of(it, localNow()) to it.streakDays }
    Column(Modifier.fillMaxSize()) {
        val screen = Modifier.weight(1f)
        when (tab) {
            Tab.Practice ->
                CatalogScreen(
                    kits = ready.map { it.card() },
                    onPractice = { backStack.push(Screen.Practice(it.id, Mode.Practice)) },
                    onExam = { backStack.push(Screen.Practice(it.id, Mode.Exam)) },
                    onJoinLive = { showLive = !showLive },
                    modifier = screen,
                    showBuddy = settings.showCharacter,
                    barAction = { SoundToggle(soundMuted, setSoundMuted) },
                    // Optional: practice never depends on the teacher's server.
                    liveClass =
                        liveCard(showLive, liveClient, joinLink) {
                            showLive = false
                            joinLink = null
                        },
                    notice = { KitNotices(kits) },
                    streakDays = summary?.streakDays?.takeIf { it > 0 },
                    buddy = BuddyState(streak?.first?.mood() ?: Mood.Happy),
                    // Once per change: the same streak is not repeated each time the catalog comes back.
                    thought = streak?.takeIf { it != streakSeen.value }?.let { (note, days) -> note.text(days) },
                    onThoughtDismiss = { streakSeen.value = streak },
                )
            Tab.Progress -> ProgressTab(summary ?: ProgressSummary.Empty, ready, settings, screen)
            Tab.Settings ->
                SettingsTab(app, soundMuted, setSoundMuted, screen) {
                    // The teacher's kits come with the live class: open its card on the catalog.
                    tab = Tab.Practice
                    showLive = true
                }
        }
        BenchNavBar(
            listOf(
                NavItem(Tab.Practice, stringResource(Res.string.nav_practice)),
                NavItem(Tab.Progress, stringResource(Res.string.nav_progress)),
                NavItem(Tab.Settings, stringResource(Res.string.nav_settings)),
            ),
            selected = tab,
            onSelect = { tab = it },
        )
    }
}

/** Progress: the streak, the week and the best exam grade of each kit. */
@Composable
private fun ProgressTab(
    summary: ProgressSummary,
    ready: List<KitState.Ready>,
    settings: AppSettings,
    modifier: Modifier,
) {
    val cards = ready.map { it.card() }
    ProgressScreen(
        streakDays = summary.streakDays,
        bestStreak = summary.bestStreak,
        week = summary.week,
        kits =
            ready.zip(
                cards,
            ) { kit, card -> KitProgress(card.id, card.title, summary.bestExamPercent[kit.procedure.id]) },
        modifier = modifier,
        scale = settings.gradeScale,
        showBuddy = settings.showCharacter,
    )
}

/**
 * Every kit on this device, or null while the bundled ones load: the bundled kits first, then the
 * ones from teachers in [shelf]. A bundled id always wins.
 */
@Composable
private fun rememberKits(shelf: KitShelf): List<KitState>? {
    var bundled by remember { mutableStateOf<List<KitState>?>(null) }
    LaunchedEffect(Unit) { bundled = BundledKits.all.map { BundledKits.load(it) } }
    val saved by shelf.kits.collectAsState(initial = emptyList())
    return remember(bundled, saved) {
        bundled?.let { own ->
            own +
                saved.filter { s -> own.none { it.kit.id == s.procedureId } }.map { it.toKitState() }
        }
    }
}

/**
 * Opens the kit the teacher starts in the live class, downloading it first if this device does not
 * have it, and brings the teacher's kits when joining a room. Each start is followed once: a phone
 * that reconnects gets the same start again and keeps its practice.
 */
@Composable
private fun FollowTheTeacher(
    liveClient: LiveClient,
    ready: List<KitState.Ready>,
    backStack: BackStack,
    sync: TeacherKitSync,
) {
    val currentReady by rememberUpdatedState(ready)
    var followed by remember { mutableStateOf<ClassStart?>(null) }
    // A start for a kit this device does not have waits here until the download shows up in [ready].
    var pending by remember { mutableStateOf<ClassStart?>(null) }
    LaunchedEffect(liveClient) {
        liveClient.messages.collect { message ->
            val start = message.envelope.classStart()
            val link = liveClient.link
            if (start != null && start != followed) {
                pending = start
                if (currentReady.none { it.procedure.id == start.procedureId } && link != null) {
                    sync.sync(
                        link,
                        bundledIds = currentReady.filterNot { it.isFromTeacher }.map { it.procedure.id }.toSet(),
                    )
                }
            }
        }
    }
    LaunchedEffect(pending, ready) {
        val start = pending ?: return@LaunchedEffect
        val kit = ready.firstOrNull { it.procedure.id == start.procedureId } ?: return@LaunchedEffect
        followed = start
        pending = null
        backStack.reset()
        backStack.push(Screen.Practice(kit.kit.id, start.mode, attempt = start.round))
    }
    // Joining a room brings the teacher's kits, so they stay on the device after the class.
    LaunchedEffect(liveClient) {
        liveClient.status.collect { status ->
            val link = liveClient.link
            if (status is LiveStatus.Connected && link != null) {
                sync.sync(
                    link,
                    bundledIds = currentReady.filterNot { it.isFromTeacher }.map { it.procedure.id }.toSet(),
                )
            }
        }
    }
}

private fun StreakNote.mood(): Mood =
    when (this) {
        StreakNote.Start -> Mood.Happy
        StreakNote.Restart -> Mood.Calm
        StreakNote.KeepItAlive -> Mood.Hinting
        StreakNote.DoneToday -> Mood.Celebrating
    }

@Composable
private fun StreakNote.text(days: Int): String =
    when (this) {
        StreakNote.Start -> stringResource(Res.string.buddy_streak_start)
        StreakNote.Restart -> stringResource(Res.string.buddy_streak_restart)
        StreakNote.KeepItAlive -> pluralStringResource(Res.plurals.buddy_streak_keep, days, days)
        StreakNote.DoneToday -> pluralStringResource(Res.plurals.buddy_streak_done, days, days)
    }

/** Settings, with Sound bound to the persisted mute of the feedback layer. */
@Composable
private fun SettingsTab(
    app: AppSettingsState,
    soundMuted: Boolean,
    setSoundMuted: (Boolean) -> Unit,
    modifier: Modifier,
    onTeacherKits: () -> Unit,
) {
    SettingsScreen(
        app.settings.copy(sound = !soundMuted),
        {
            if (it.sound == soundMuted) setSoundMuted(!it.sound)
            app.change(it)
        },
        onTeacherKits = onTeacherKits,
        modifier = modifier,
        notificationsBlocked = app.notificationsBlocked,
    )
}
