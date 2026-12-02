package io.github.me7aben.knack.model

import kotlinx.serialization.Serializable

/**
 * A short exploration before a practice: the learner turns a 3D [model] bundled with the app (one of
 * [IntroModels]) and taps each of its [hotspots] to learn what it is. It is not a read-only step: the
 * practice only starts once every point has been tapped. [text] is an optional sentence above it.
 */
@Serializable
data class Intro(
    val model: String,
    val hotspots: List<IntroHotspot>,
    val text: LocalizedText? = null,
)

/** A marked point: [id] is one of the model's points, [label] names it and [explain] says what it is for. */
@Serializable
data class IntroHotspot(
    val id: String,
    val label: LocalizedText,
    val explain: LocalizedText,
)
