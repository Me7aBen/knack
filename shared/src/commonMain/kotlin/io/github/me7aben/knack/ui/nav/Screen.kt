package io.github.me7aben.knack.ui.nav

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeState

/** Where the app is. Plain data, so navigation is a list of these and needs no library. */
sealed interface Screen {
    /** The tabs: catalog, progress and settings. */
    data object Home : Screen

    /**
     * A practice of the kit [kitId]. [attempt] tells retries apart, so "practice again" starts
     * a fresh session instead of reusing the finished one. [withIntro] is false for "practice
     * again": the kit's intro shows on the way in, not on every retry.
     */
    data class Practice(
        val kitId: String,
        val mode: Mode,
        val attempt: Int = 0,
        /** Only this step, as a short drill (e.g. the critical step that ended the attempt). */
        val onlyStep: String? = null,
        val withIntro: Boolean = true,
    ) : Screen

    /**
     * The result of a finished practice; [state] is the engine state it ended with. After a one-step
     * drill, [onlyStep] is that step and [drillNumber] its number in the whole kit.
     */
    data class Result(
        val kitId: String,
        val mode: Mode,
        val attempt: Int,
        val state: PracticeState,
        val onlyStep: String? = null,
        val drillNumber: Int? = null,
    ) : Screen
}

/** The back stack: the last entry is on screen and the first one is always [Screen.Home]. */
@Stable
class BackStack {
    private val entries = mutableStateListOf<Screen>(Screen.Home)

    val current: Screen get() = entries.last()

    val size: Int get() = entries.size

    fun push(screen: Screen) {
        entries += screen
    }

    /** Goes back one screen. Returns false on [Screen.Home], where there is nothing to go back to. */
    fun pop(): Boolean {
        if (entries.size == 1) return false
        entries.removeAt(entries.lastIndex)
        return true
    }

    /** Swaps the screen on top, e.g. a finished practice for its result. */
    fun replaceTop(screen: Screen) {
        if (entries.size == 1) push(screen) else entries[entries.lastIndex] = screen
    }

    /** Back to [Screen.Home], dropping everything above it. */
    fun reset() {
        while (entries.size > 1) entries.removeAt(entries.lastIndex)
    }
}
