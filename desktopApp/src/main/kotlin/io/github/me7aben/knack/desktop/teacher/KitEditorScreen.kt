package io.github.me7aben.knack.desktop.teacher

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.intl.Locale
import io.github.me7aben.knack.editor.DraftCheck
import io.github.me7aben.knack.editor.KitDraft
import io.github.me7aben.knack.ui.editor.EditorKit
import io.github.me7aben.knack.ui.editor.KitEditorPanel
import io.github.me7aben.knack.ui.editor.KitEditorTexts
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.awt.Toolkit
import java.awt.datatransfer.StringSelection
import java.io.File

/**
 * The teacher's kit editor window: pick a kit from [folder] or start from the template, edit its
 * `procedure.json` with the phones' own check beside it, and save it into the folder.
 */
@Composable
fun KitEditorScreen(
    folder: TeacherKitFolder,
    modifier: Modifier = Modifier,
    copy: (String) -> Unit = ::copyToClipboard,
) {
    var files by remember { mutableStateOf(folder.files()) }
    var selectedId by remember { mutableStateOf(files.firstOrNull()?.id) }
    var text by remember { mutableStateOf(files.firstOrNull()?.text ?: KitDraft.template) }
    var saved by remember { mutableStateOf<Result<File>?>(null) }
    val check = remember(text) { KitDraft.check(text) }
    val language = Locale.current.language
    KnackTheme {
        Surface(modifier) {
            KitEditorPanel(
                kits =
                    files.map { file ->
                        val ready = KitDraft.check(file.text) as? DraftCheck.Ready
                        EditorKit(file.id, ready?.procedure?.title?.forLanguage(language) ?: file.id, ready != null)
                    },
                selectedId = selectedId,
                onSelect = { id ->
                    files.firstOrNull { it.id == id }?.let {
                        selectedId = id
                        text = it.text
                        saved = null
                    }
                },
                onNew = {
                    selectedId = null
                    text = KitDraft.template
                    saved = null
                },
                text = text,
                onTextChange = {
                    text = it
                    saved = null
                },
                check = check,
                onSave = {
                    saved = folder.save(text)
                    files = folder.files()
                    (check as? DraftCheck.Ready)?.let { selectedId = it.procedure.id }
                },
                onCopy = copy,
                note =
                    saved?.fold(
                        { KitEditorTexts.saved(it.parent) },
                        { KitEditorTexts.saveFailed(it.message.orEmpty()) },
                    ),
            )
        }
    }
}

/** Puts [text] on the system clipboard, ready to paste in a chat with an assistant. */
private fun copyToClipboard(text: String) {
    Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(text), null)
}
