package io.github.me7aben.knack.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.FrameWindowScope
import androidx.compose.ui.window.MenuBar
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import io.github.me7aben.knack.App
import io.github.me7aben.knack.desktop.teacher.KitEditorScreen
import io.github.me7aben.knack.desktop.teacher.TeacherKitFolder
import io.github.me7aben.knack.desktop.teacher.TeacherLiveScreen
import io.github.me7aben.knack.ui.editor.KitEditorTexts
import io.github.me7aben.knack.ui.live.LiveRoomTexts
import org.jetbrains.skia.Image

/** Set `KNACK_LIVE_ROOM=1` to open the live class room at launch (handy for demos and tests). */
private const val OPEN_ROOM_ENV = "KNACK_LIVE_ROOM"

/** Set `KNACK_KIT_EDITOR=1` to open the kit editor at launch. */
private const val OPEN_EDITOR_ENV = "KNACK_KIT_EDITOR"

/**
 * The Teacher menu. Every window carries it: on macOS the menu bar belongs to the window in front,
 * so with only the main window having it, the menu vanished while the room was in front.
 */
@Composable
private fun FrameWindowScope.TeacherMenu(
    roomOpen: Boolean,
    onRoomOpen: (Boolean) -> Unit,
    editorOpen: Boolean,
    onEditorOpen: (Boolean) -> Unit,
) {
    MenuBar {
        Menu(LiveRoomTexts.menu) {
            CheckboxItem(LiveRoomTexts.menuItem, checked = roomOpen, onCheckedChange = onRoomOpen)
            CheckboxItem(KitEditorTexts.menuItem, checked = editorOpen, onCheckedChange = onEditorOpen)
        }
    }
}

/** The app icon of every window (the packaged app takes its own from `icons/`). */
private val KnackIcon: Painter by lazy {
    val bytes = checkNotNull(TeacherKitFolder::class.java.getResourceAsStream("/knack-icon.png")).use { it.readBytes() }
    BitmapPainter(Image.makeFromEncoded(bytes).toComposeImageBitmap())
}

fun main() =
    application {
        // The room (and its server) only exists while the teacher keeps it open (decision 22).
        var roomOpen by remember { mutableStateOf(System.getenv(OPEN_ROOM_ENV) == "1") }
        var editorOpen by remember { mutableStateOf(System.getenv(OPEN_EDITOR_ENV) == "1") }
        // One folder for both windows: a kit saved in the editor is offered by the room right away.
        val folder = remember { TeacherKitFolder() }
        Window(onCloseRequest = ::exitApplication, title = "Knack", icon = KnackIcon) {
            TeacherMenu(roomOpen, { roomOpen = it }, editorOpen, { editorOpen = it })
            App()
        }
        if (roomOpen) {
            Window(
                onCloseRequest = { roomOpen = false },
                title = LiveRoomTexts.windowTitle,
                icon = KnackIcon,
                state = rememberWindowState(width = 1180.dp, height = 720.dp),
            ) {
                TeacherMenu(roomOpen, { roomOpen = it }, editorOpen, { editorOpen = it })
                TeacherLiveScreen(folder = folder)
            }
        }
        if (editorOpen) {
            Window(
                onCloseRequest = { editorOpen = false },
                title = KitEditorTexts.windowTitle,
                icon = KnackIcon,
                state = rememberWindowState(width = 1280.dp, height = 760.dp),
            ) {
                TeacherMenu(roomOpen, { roomOpen = it }, editorOpen, { editorOpen = it })
                KitEditorScreen(folder)
            }
        }
    }
