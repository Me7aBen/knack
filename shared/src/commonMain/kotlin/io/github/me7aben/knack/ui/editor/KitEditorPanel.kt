package io.github.me7aben.knack.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.editor.DraftCheck
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.editor_help
import io.github.me7aben.knack.resources.editor_kits
import io.github.me7aben.knack.resources.editor_menu
import io.github.me7aben.knack.resources.editor_new
import io.github.me7aben.knack.resources.editor_no_kits
import io.github.me7aben.knack.resources.editor_problems
import io.github.me7aben.knack.resources.editor_ready
import io.github.me7aben.knack.resources.editor_save
import io.github.me7aben.knack.resources.editor_save_failed
import io.github.me7aben.knack.resources.editor_saved
import io.github.me7aben.knack.resources.editor_title
import io.github.me7aben.knack.resources.editor_window
import io.github.me7aben.knack.ui.practice.contentLanguage
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import io.github.me7aben.knack.ui.theme.SectionLabel
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** A kit in the teacher's folder, as the editor lists it. */
@Immutable
data class EditorKit(
    val id: String,
    val title: String,
    val ready: Boolean,
)

private val ListWidth = 260.dp
private val CheckWidth = 340.dp
private val DeskPadding = 28.dp
private const val SHOWN_PROBLEMS = 12

/**
 * The teacher's kit editor: the kits in their folder, the `procedure.json` being written, and what
 * the phones would make of it ([check]): the steps, or every problem with its step. Saving is only
 * possible for a kit that is ready. [note] is a line under the title (e.g. where it was saved).
 */
@Composable
fun KitEditorPanel(
    kits: List<EditorKit>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onNew: () -> Unit,
    text: String,
    onTextChange: (String) -> Unit,
    check: DraftCheck,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(DeskPadding), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.editor_title), style = KnackTheme.type.display, color = bench.title)
                    Text(
                        note ?: stringResource(Res.string.editor_help),
                        style = KnackTheme.type.help,
                        color = bench.help,
                    )
                }
                BenchOutlinedButton(stringResource(Res.string.editor_new), onNew, Modifier.testTag("editor-new"))
                BrassButton(
                    stringResource(Res.string.editor_save),
                    onSave,
                    enabled = check is DraftCheck.Ready,
                    modifier = Modifier.testTag("editor-save"),
                )
            }
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                BenchPanel(Modifier.width(ListWidth)) { KitList(kits, selectedId, onSelect) }
                PaperCard(Modifier.weight(1f).fillMaxSize()) {
                    BasicTextField(
                        text,
                        onTextChange,
                        textStyle =
                            KnackTheme.type.small.copy(
                                fontFamily = FontFamily.Monospace,
                                color = bench.onPaper,
                            ),
                        cursorBrush = SolidColor(bench.onPaper),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(16.dp)
                                .testTag("editor-text"),
                    )
                }
                BenchPanel(Modifier.width(CheckWidth)) { CheckView(check) }
            }
        }
    }
}

@Composable
private fun KitList(
    kits: List<EditorKit>,
    selectedId: String?,
    onSelect: (String) -> Unit,
) {
    val bench = KnackTheme.bench
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(stringResource(Res.string.editor_kits))
        if (kits.isEmpty()) {
            Text(
                stringResource(Res.string.editor_no_kits),
                style = KnackTheme.type.help,
                color = bench.help,
            )
        }
        kits.forEach { kit ->
            val selected = kit.id == selectedId
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button) { onSelect(kit.id) }
                    .padding(vertical = 6.dp)
                    .testTag("editor-kit-${kit.id}"),
            ) {
                Text(
                    kit.title,
                    style = KnackTheme.type.button,
                    color = if (selected) bench.brassButton else bench.title,
                    maxLines = 2,
                )
                Text(
                    if (kit.ready) kit.id else "${kit.id} · ⚠",
                    style = KnackTheme.type.small,
                    color = if (kit.ready) bench.help else KnackTheme.feedback.mistake,
                )
            }
        }
    }
}

/** What the phones would see: the steps of a ready kit, or the problems to fix. */
@Composable
private fun CheckView(check: DraftCheck) {
    val bench = KnackTheme.bench
    val language = contentLanguage()
    Column(
        Modifier.verticalScroll(rememberScrollState()).testTag("editor-check"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (check) {
            is DraftCheck.Ready -> {
                val steps = check.procedure.steps
                SectionLabel(pluralStringResource(Res.plurals.editor_ready, steps.size, steps.size))
                Text(check.procedure.title.forLanguage(language), style = KnackTheme.type.bodyBold, color = bench.title)
                steps.forEachIndexed { index, step ->
                    Text(
                        "${index + 1}. ${step.instruction.forLanguage(language)}" + if (step.critical) " ⚠" else "",
                        style = KnackTheme.type.small,
                        color = bench.title,
                    )
                }
            }
            is DraftCheck.Problems -> {
                SectionLabel(pluralStringResource(Res.plurals.editor_problems, check.errors.size, check.errors.size))
                check.errors.take(SHOWN_PROBLEMS).forEach { error ->
                    Text(
                        listOfNotNull(error.stepId, error.localized()).joinToString(" · "),
                        style = KnackTheme.type.small,
                        color = KnackTheme.feedback.mistake,
                    )
                }
            }
        }
    }
}

/** Localized labels the desktop app needs around the editor (its menu item, window title, notes). */
object KitEditorTexts {
    val menuItem: String
        @Composable get() = stringResource(Res.string.editor_menu)

    val windowTitle: String
        @Composable get() = stringResource(Res.string.editor_window)

    @Composable
    fun saved(path: String): String = stringResource(Res.string.editor_saved, path)

    @Composable
    fun saveFailed(reason: String): String = stringResource(Res.string.editor_save_failed, reason)
}
