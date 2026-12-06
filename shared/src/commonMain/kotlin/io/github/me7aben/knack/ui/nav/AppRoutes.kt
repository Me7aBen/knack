package io.github.me7aben.knack.ui.nav

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeState
import io.github.me7aben.knack.intro.IntroShowing
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.critical_what
import io.github.me7aben.knack.resources.kit_broken_error
import io.github.me7aben.knack.resources.kit_broken_title
import io.github.me7aben.knack.resources.kit_loading
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.scoring.Scoring
import io.github.me7aben.knack.ui.catalog.KitCard
import io.github.me7aben.knack.ui.editor.localized
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.intro.IntroScreen
import io.github.me7aben.knack.ui.kit.KitState
import io.github.me7aben.knack.ui.kit.isFromTeacher
import io.github.me7aben.knack.ui.practice.PracticeScreen
import io.github.me7aben.knack.ui.practice.PracticeSession
import io.github.me7aben.knack.ui.practice.contentLanguage
import io.github.me7aben.knack.ui.result.CriticalNote
import io.github.me7aben.knack.ui.result.ResultScreen
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.flow.distinctUntilChangedBy
import org.jetbrains.compose.resources.stringResource
import kotlin.time.TimeSource

/** The catalog card of a ready kit. */
@Composable
internal fun KitState.Ready.card(): KitCard {
    val language = contentLanguage()
    return KitCard(
        id = kit.id,
        title = procedure.title.forLanguage(language),
        steps = procedure.steps.size,
        criticalSteps = procedure.steps.count { it.critical },
        art = kit.art,
        fromTeacher = isFromTeacher,
        category = kit.category,
    )
}

/** Shown on the catalog while the kits load, and for every kit that could not be opened. */
@Composable
fun KitNotices(kits: List<KitState>?) {
    val bench = KnackTheme.bench
    if (kits == null) {
        Text(stringResource(Res.string.kit_loading), style = KnackTheme.type.help, color = bench.help)
        return
    }
    kits.filterIsInstance<KitState.Broken>().forEach { broken ->
        BenchPanel(Modifier.fillMaxWidth().testTag("kit-broken")) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(Res.string.kit_broken_title, broken.kit.folder), style = KnackTheme.type.bodyBold)
                broken.errors.forEach { error ->
                    Text(
                        stringResource(Res.string.kit_broken_error, error.stepId ?: "—", error.localized()),
                        style = KnackTheme.type.help,
                        color = bench.help,
                    )
                }
            }
        }
    }
}

/**
 * A practice of a ready kit. The session lives as long as this [screen] (a retry is a new screen).
 * [onFinished] gets the final state once, before the result replaces the practice; [onProgress] gets
 * the state at the start and whenever a step ends or an answer is wrong.
 *
 * A kit with an intro shows it first, in practice mode only: not in an exam, a one-step drill or a
 * retry. The practice, and its clock, start when the learner leaves the intro.
 */
@Composable
internal fun PracticeRoute(
    screen: Screen.Practice,
    ready: KitState.Ready,
    muted: Boolean,
    onMuteChange: (Boolean) -> Unit,
    backStack: BackStack,
    modifier: Modifier = Modifier,
    onFinished: (PracticeState) -> Unit = {},
    onProgress: (PracticeState) -> Unit = {},
) {
    val intro = ready.procedure.intro?.takeIf { screen.showsIntro }
    var introDone by rememberSaveable(screen) { mutableStateOf(intro == null) }
    if (intro != null && !introDone) {
        val feedback = rememberFeedback()
        // A platform that can show the model in the room (an XR headset) follows this.
        DisposableEffect(intro.model) {
            IntroShowing.show(intro.model)
            onDispose { IntroShowing.hide(intro.model) }
        }
        IntroScreen(intro, feedback, muted, onMuteChange, { backStack.pop() }, { introDone = true }, modifier)
        return
    }
    PracticeSessionRoute(screen, ready, muted, onMuteChange, backStack, modifier, onFinished, onProgress)
}

/** Whether this practice starts with the kit's intro, if it has one. */
private val Screen.Practice.showsIntro: Boolean
    get() = mode == Mode.Practice && onlyStep == null && withIntro

@Composable
private fun PracticeSessionRoute(
    screen: Screen.Practice,
    ready: KitState.Ready,
    muted: Boolean,
    onMuteChange: (Boolean) -> Unit,
    backStack: BackStack,
    modifier: Modifier,
    onFinished: (PracticeState) -> Unit,
    onProgress: (PracticeState) -> Unit,
) {
    val feedback = rememberFeedback()
    val session =
        remember(screen) {
            val origin = TimeSource.Monotonic.markNow()
            // A drill is the same kit cut down to one step, so the engine and scoring stay untouched.
            val procedure =
                screen.onlyStep
                    ?.let { id ->
                        ready.procedure.copy(steps = ready.procedure.steps.filter { it.id == id })
                    }?.takeIf { it.steps.isNotEmpty() }
                    ?: ready.procedure
            PracticeSession(procedure, screen.mode, { origin.elapsedNow().inWholeMilliseconds }, feedback)
        }
    val currentOnProgress by rememberUpdatedState(onProgress)
    LaunchedEffect(session) {
        snapshotFlow { session.state }
            .distinctUntilChangedBy { it.results.size to it.currentErrors }
            .collect { currentOnProgress(it) }
    }
    PracticeScreen(
        session = session,
        kit = ready.kit,
        feedback = feedback,
        muted = muted,
        onMuteChange = onMuteChange,
        onClose = { backStack.pop() },
        onFinished = {
            onFinished(session.state)
            backStack.replaceTop(
                Screen.Result(
                    screen.kitId,
                    screen.mode,
                    screen.attempt,
                    session.state,
                    onlyStep = screen.onlyStep,
                    drillNumber =
                        screen.onlyStep?.let { id ->
                            ready.procedure.steps
                                .indexOfFirst { it.id == id }
                                .takeIf { it >= 0 }
                                ?.plus(1)
                        },
                ),
            )
        },
        modifier = modifier,
    )
}

/** The result of a finished practice: retry the same kit and mode, or go back to the catalog. */
@Composable
internal fun ResultRoute(
    screen: Screen.Result,
    scale: GradeScale,
    backStack: BackStack,
    modifier: Modifier = Modifier,
) {
    val language = contentLanguage()
    val procedure = screen.state.procedure
    ResultScreen(
        procedureTitle = procedure.title.forLanguage(language),
        score = Scoring.score(screen.state),
        stepTitles = procedure.steps.map { it.instruction.forLanguage(language) },
        // After a drill the button repeats that step; after a critical error it offers that step alone,
        // in practice mode, with hints.
        onPracticeAgain = {
            val again =
                screen.onlyStep?.let { Screen.Practice(screen.kitId, Mode.Practice, screen.attempt + 1, onlyStep = it) }
                    ?: criticalStepId(screen.state)
                        ?.let { Screen.Practice(screen.kitId, Mode.Practice, screen.attempt + 1, onlyStep = it) }
                    ?: Screen.Practice(screen.kitId, screen.mode, screen.attempt + 1, withIntro = false)
            backStack.replaceTop(again)
        },
        onBack = backStack::reset,
        modifier = modifier.testTag("result"),
        scale = scale,
        criticalNote = criticalNote(screen.state, procedure, language),
        drillNumber = screen.drillNumber,
    )
}

/** The step whose critical error ended [state], or null. */
private fun criticalStepId(state: PracticeState): String? = state.results.firstOrNull { it.criticalError }?.stepId

/** What the first critical mistake was, in the package's words when the step has a hint. */
@Composable
private fun criticalNote(
    state: PracticeState,
    procedure: Procedure,
    language: String,
): CriticalNote? {
    val index = state.results.indexOfFirst { it.criticalError }
    if (index < 0) return null
    val step = procedure.steps.first { it.id == state.results[index].stepId }
    val stepNumber = procedure.steps.indexOf(step) + 1
    return CriticalNote(
        stepNumber = stepNumber,
        stepTitle = step.instruction.forLanguage(language),
        what = step.hint?.forLanguage(language) ?: stringResource(Res.string.critical_what),
    )
}
