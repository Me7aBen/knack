package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.model.IntroRules
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.ProcedureValidator
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_preview_fix
import io.github.me7aben.knack.resources.editor_preview_intro
import io.github.me7aben.knack.resources.editor_preview_intro_fix
import io.github.me7aben.knack.resources.editor_preview_title
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.feedback.rememberFeedback
import io.github.me7aben.knack.ui.intro.IntroScreen
import io.github.me7aben.knack.ui.kit.BundledKit
import io.github.me7aben.knack.ui.practice.PracticeScreen
import io.github.me7aben.knack.ui.practice.PracticeSession
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource
import kotlin.time.TimeSource

/**
 * The step at [index] as a phone will show it, live: the same practice screen, on a kit cut down to
 * that step, drawn at phone size and scaled into the panel. It can be tried by hand. Any edit of the
 * step starts it again. A step the phones would still reject shows what to fix instead, so the
 * preview never runs a broken step. At [INTRO_FOCUS] it shows the kit's intro the same way.
 */
@Composable
internal fun StepPreview(
    procedure: Procedure,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val intro = procedure.intro
    if (index == INTRO_FOCUS && intro != null) {
        IntroPreview(intro, modifier)
        return
    }
    val shown = index.coerceAtLeast(0)
    val bench = KnackTheme.bench
    val step = procedure.steps.getOrNull(shown) ?: return
    // The intro is checked on its own card: a half-written intro does not stop a step's preview.
    val single = remember(procedure, shown) { procedure.copy(steps = listOf(step), intro = null) }
    val ready = remember(single) { ProcedureValidator.validate(single).isEmpty() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SectionLabel(
            stringResource(Res.string.editor_preview_title, shown + 1),
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )
        if (!ready) {
            Text(stringResource(Res.string.editor_preview_fix), style = KnackTheme.type.small, color = bench.help)
            return@Column
        }
        PhoneFrame(Modifier.weight(1f, fill = false)) { PreviewPractice(single) }
    }
}

/** The intro as a phone shows it before the practice; any edit starts it again. */
@Composable
private fun IntroPreview(
    intro: Intro,
    modifier: Modifier,
) {
    val ready = remember(intro) { IntroRules.check(intro).isEmpty() }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SectionLabel(stringResource(Res.string.editor_preview_intro), Modifier.fillMaxWidth().padding(bottom = 8.dp))
        if (!ready) {
            Text(
                stringResource(Res.string.editor_preview_intro_fix),
                style = KnackTheme.type.small,
                color = KnackTheme.bench.help,
            )
            return@Column
        }
        PhoneFrame(Modifier.weight(1f, fill = false)) {
            key(intro) {
                IntroScreen(intro, rememberFeedback(), muted = true, onMuteChange = {}, onClose = {}, onStart = {})
            }
        }
    }
}

/** A practice of [procedure] that never ends: when the step is done it waits for the next edit. */
@Composable
private fun PreviewPractice(procedure: Procedure) {
    val feedback = rememberFeedback()
    val kit = remember(procedure.id) { BundledKit(folder = "preview/${procedure.id}", art = KitArt.Toolbox) }
    val session =
        remember(procedure) {
            val origin = TimeSource.Monotonic.markNow()
            PracticeSession(procedure, Mode.Practice, { origin.elapsedNow().inWholeMilliseconds }, feedback)
        }
    PracticeScreen(
        session = session,
        kit = kit,
        feedback = feedback,
        muted = true,
        onMuteChange = {},
        onClose = {},
        onFinished = {},
    )
}

/**
 * [content] laid out as on a phone [PHONE_WIDTH_DP] wide and shrunk to fit: the density is scaled,
 * so every size inside keeps its phone proportions.
 */
@Composable
private fun PhoneFrame(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    BoxWithConstraints(
        modifier
            // As tall as the room allows, never wider than the panel.
            .aspectRatio(PHONE_ASPECT, matchHeightConstraintsFirst = true)
            .clip(shape)
            .border(3.dp, KnackTheme.bench.ink, shape)
            .testTag("editor-preview"),
        contentAlignment = Alignment.Center,
    ) {
        val outer = LocalDensity.current
        val scale = maxWidth.value / PHONE_WIDTH_DP
        CompositionLocalProvider(LocalDensity provides Density(outer.density * scale, outer.fontScale)) {
            Box(Modifier.fillMaxSize()) { content() }
        }
    }
}

private const val PHONE_WIDTH_DP = 390f
private const val PHONE_ASPECT = 390f / 780f
