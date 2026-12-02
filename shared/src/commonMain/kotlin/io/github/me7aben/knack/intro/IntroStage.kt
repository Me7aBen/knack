package io.github.me7aben.knack.intro

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The intro on screen, for a platform that can show its model in another way: an Android XR headset
 * puts the real 3D model in the room next to the app's panel. The intro [show]s its model's name
 * while it is open and [hide]s it when it closes.
 */
class IntroStage {
    private val current = MutableStateFlow<String?>(null)

    /** The model of the intro on screen, or null when there is none. */
    val model: StateFlow<String?> = current.asStateFlow()

    fun show(model: String) {
        current.value = model
    }

    /** Clears [model] if it is still the one showing; a newer intro stays. */
    fun hide(model: String) {
        current.compareAndSet(model, null)
    }
}

/** The app's stage, read by the Android app to place the model in an XR headset's room. */
val IntroShowing = IntroStage()
