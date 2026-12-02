package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.IntroDefaults
import io.github.me7aben.knack.editor.IntroEdits
import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_intro
import io.github.me7aben.knack.resources.editor_intro_explain
import io.github.me7aben.knack.resources.editor_intro_help
import io.github.me7aben.knack.resources.editor_intro_label
import io.github.me7aben.knack.resources.editor_intro_none
import io.github.me7aben.knack.resources.editor_intro_points
import io.github.me7aben.knack.resources.editor_intro_text
import io.github.me7aben.knack.ui.intro.IntroText
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.BenchSwitch
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.stringResource

/** The focus of the step editor while the teacher works on the intro card (steps count from 0). */
internal const val INTRO_FOCUS = -1

/**
 * The kit's intro, above the steps: no model or one of the app's models and, with a model, the
 * sentence above it and each of its points, included or not, with its name and what it is for.
 */
@Composable
internal fun IntroCard(
    procedure: Procedure,
    language: String,
    onChange: (Procedure) -> Unit,
    focused: Boolean,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    val intro = procedure.intro
    PaperCard(modifier.fillMaxWidth().testTag("editor-intro"), outline = if (focused) bench.brass else bench.ink) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(Res.string.editor_intro), style = KnackTheme.type.bodyBold, color = bench.onPaper)
            Note(stringResource(Res.string.editor_intro_help))
            val none = stringResource(Res.string.editor_intro_none)
            BenchSegmented(
                listOf<Pair<String?, String>>(null to none) +
                    IntroModels.names.map {
                        it to (
                            IntroText.modelName(it)?.let { name ->
                                stringResource(name)
                            } ?: it
                        )
                    },
                intro?.model,
                { onChange(IntroEdits.setModel(procedure, it)) },
                optionTag = { "editor-intro-model-${it ?: "none"}" },
            )
            if (intro != null) IntroDetails(procedure, intro, language, onChange)
        }
    }
}

@Composable
private fun IntroDetails(
    procedure: Procedure,
    intro: Intro,
    language: String,
    onChange: (Procedure) -> Unit,
) {
    EditorField(
        intro.text?.forLanguage(language).orEmpty(),
        { onChange(IntroEdits.setText(procedure, language, it)) },
        stringResource(Res.string.editor_intro_text),
        Modifier.fillMaxWidth().testTag("editor-intro-text"),
        singleLine = false,
    )
    val range = IntroModels.hotspotCount
    SectionLabel(stringResource(Res.string.editor_intro_points, range.first, range.last), Modifier.padding(top = 4.dp))
    IntroModels.hotspots[intro.model].orEmpty().forEach { id ->
        PointFields(procedure, intro, id, language, onChange)
    }
}

/** One point of the model: a switch to include it and, when included, its two texts. */
@Composable
private fun PointFields(
    procedure: Procedure,
    intro: Intro,
    id: String,
    language: String,
    onChange: (Procedure) -> Unit,
) {
    val bench = KnackTheme.bench
    val hotspot = intro.hotspots.firstOrNull { it.id == id }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BenchSwitch(
            hotspot != null,
            { onChange(IntroEdits.include(procedure, id, it)) },
            Modifier.testTag("editor-intro-$id"),
        )
        Text(
            IntroDefaults.label(id).forLanguage(language),
            style = KnackTheme.type.bodyBold,
            color = if (hotspot != null) bench.onPaper else bench.onPaperMuted,
        )
    }
    if (hotspot == null) return
    EditorField(
        hotspot.label.forLanguage(language),
        { onChange(IntroEdits.setLabel(procedure, id, language, it)) },
        stringResource(Res.string.editor_intro_label),
        Modifier.fillMaxWidth().testTag("editor-intro-$id-label"),
    )
    EditorField(
        hotspot.explain.forLanguage(language),
        { onChange(IntroEdits.setExplain(procedure, id, language, it)) },
        stringResource(Res.string.editor_intro_explain),
        Modifier.fillMaxWidth().testTag("editor-intro-$id-explain"),
        singleLine = false,
    )
}
