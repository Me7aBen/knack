package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.history.localNow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.awt.AWTException
import java.awt.Color
import java.awt.GraphicsEnvironment
import java.awt.RenderingHints
import java.awt.SystemTray
import java.awt.TrayIcon
import java.awt.image.BufferedImage

/**
 * The desktop reminder: while the app runs, a timer shows a message from the system tray icon at the
 * chosen time each day. Where there is no tray (headless, some Linux desktops) it stays silent.
 */
private object TrayReminderScheduler : ReminderScheduler {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timer: Job? = null
    private var icon: TrayIcon? = null

    // The tray needs no permission; where there is no tray the reminder stays silent.
    override fun requestPermission(onResult: (granted: Boolean) -> Unit) = onResult(true)

    @Synchronized
    override fun schedule(
        time: ReminderTime,
        note: ReminderNote,
    ) {
        timer?.cancel()
        timer =
            scope.launch {
                while (true) {
                    val now = localNow()
                    delay(time.nextAfter(now) - now.epochMillis)
                    show(note)
                }
            }
    }

    @Synchronized
    override fun cancel() {
        timer?.cancel()
        timer = null
        icon?.let { runCatching { SystemTray.getSystemTray().remove(it) } }
        icon = null
    }

    @Synchronized
    private fun show(note: ReminderNote) {
        if (GraphicsEnvironment.isHeadless() || !SystemTray.isSupported()) return
        val tray =
            icon ?: try {
                TrayIcon(trayImage(), "Knack").also {
                    it.isImageAutoSize = true
                    SystemTray.getSystemTray().add(it)
                    icon = it
                }
            } catch (_: AWTException) {
                return
            }
        tray.displayMessage(note.title, note.body, TrayIcon.MessageType.NONE)
    }

    /** A brass dot with an ink ring, like the buttons of the bench. */
    private fun trayImage(): BufferedImage =
        BufferedImage(TRAY_SIZE, TRAY_SIZE, BufferedImage.TYPE_INT_ARGB).apply {
            val g = createGraphics()
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.color = Color(BRASS)
            g.fillOval(1, 1, TRAY_SIZE - 2, TRAY_SIZE - 2)
            g.color = Color(INK)
            g.drawOval(1, 1, TRAY_SIZE - 2, TRAY_SIZE - 2)
            g.dispose()
        }

    private const val TRAY_SIZE = 32
    private const val BRASS = 0xF0B03C
    private const val INK = 0x1E2327
}

@Composable
internal actual fun rememberReminderScheduler(): ReminderScheduler = TrayReminderScheduler
