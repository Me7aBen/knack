package io.github.me7aben.knack.ui.intro

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * How far the model on the turntable has turned, in frames from the front (any number: it wraps
 * around). A drag turns it with the finger, letting go keeps it spinning a little and then it
 * settles on a whole frame. Without motion (reduced motion) it jumps straight to the frame.
 */
@Stable
internal class TurntableState(
    private val scope: CoroutineScope,
    private val reducedMotion: Boolean,
) {
    private val turn = Animatable(0f)

    /** Where a drag has taken it, kept apart so no move is lost while the picture catches up. */
    private var dragged = 0f

    /** True once the learner has turned it: the "drag to turn" hint goes away. */
    var touched by mutableStateOf(false)
        private set

    /** The frame on screen, counted from the front (not wrapped). */
    val position: Int get() = turn.value.roundToInt()

    /** Takes over from any animation, e.g. the hint, at the angle on screen. */
    fun grab() {
        touched = true
        dragged = turn.value
        scope.launch { turn.stop() }
    }

    fun dragBy(frames: Float) {
        dragged += frames
        val to = dragged
        scope.launch { turn.snapTo(to) }
    }

    /** Lets go at [velocity] frames per second: a little spin, then it settles on a whole frame. */
    fun release(velocity: Float) {
        scope.launch {
            if (!reducedMotion && velocity != 0f) {
                turn.animateDecay(velocity.coerceIn(-MAX_FLING, MAX_FLING), exponentialDecay(FRICTION))
            }
            settle(turn.value.roundToInt().toFloat())
        }
    }

    /** Turns [by] whole frames (negative: to the left), e.g. from a button or a screen reader. */
    fun turnBy(by: Int) {
        touched = true
        scope.launch { settle((position + by).toFloat()) }
    }

    /** A gentle swing either way, so the learner sees the model can turn. */
    suspend fun swingHint() {
        if (reducedMotion || touched) return
        turn.animateTo(HINT_SWING, tween(HINT_OUT_MILLIS))
        turn.animateTo(-HINT_SWING, tween(HINT_ACROSS_MILLIS))
        turn.animateTo(0f, tween(HINT_OUT_MILLIS))
    }

    private suspend fun settle(to: Float) {
        dragged = to
        if (reducedMotion) {
            turn.snapTo(to)
        } else {
            turn.animateTo(to, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow))
        }
    }

    private companion object {
        const val FRICTION = 3f
        const val MAX_FLING = 60f
        const val HINT_SWING = 3f
        const val HINT_OUT_MILLIS = 900
        const val HINT_ACROSS_MILLIS = 1_500
    }
}

@Composable
internal fun rememberTurntableState(reducedMotion: Boolean): TurntableState {
    val scope = rememberCoroutineScope()
    return remember(scope, reducedMotion) { TurntableState(scope, reducedMotion) }
}
