package io.github.me7aben.knack.model

import kotlinx.serialization.Serializable

/**
 * A technical procedure written as data: the content of `procedure.json` inside an experience package.
 * Every step is an interaction; there is no read-only step type.
 */
@Serializable
data class Procedure(
    val schemaVersion: Int,
    val id: String,
    val title: LocalizedText,
    val summary: LocalizedText,
    val steps: List<Step>,
    /** Optional time target for the whole practice. Going over it costs points (see scoring). */
    val timeTargetSeconds: Int? = null,
    /** Optional exploration of a bundled 3D model, shown before a practice (not before an exam). */
    val intro: Intro? = null,
) {
    companion object {
        /** The only package format version this app can read. */
        const val SCHEMA_VERSION = 1
    }
}

/** Text in English, with optional Spanish and Quechua versions. */
@Serializable
data class LocalizedText(
    val en: String,
    val es: String? = null,
    /** Southern Quechua (Runasimi). Where a kit has no Quechua yet, a Quechua speaker in Peru reads Spanish. */
    val qu: String? = null,
) {
    /** The text for [language] ("en", "es" or "qu"); Quechua falls back to Spanish, everything to English. */
    fun forLanguage(language: String): String =
        when (language) {
            "qu" -> qu ?: es ?: en
            "es" -> es ?: en
            else -> en
        }
}

/** Something the learner can see, move or check: a tile to order, a piece to drag, a checklist item. */
@Serializable
data class Choice(
    val id: String,
    val label: LocalizedText,
    /** Optional image path inside the package (`images/...`). */
    val image: String? = null,
    /** Why this choice is wrong when it is misplaced, shown next to the mark. Mistakes are data too. */
    val explain: LocalizedText? = null,
)

/** A tappable area of the step image in normalized coordinates (0..1), independent of resolution. */
@Serializable
data class Zone(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    /** Why tapping here is wrong (or what is here), shown after a wrong tap. */
    val explain: LocalizedText? = null,
)

/**
 * A numbered point on the drawing of an explore step: where it is (its center, 0..1 of the drawing's
 * width and height), what it is called and what it teaches.
 */
@Serializable
data class ExplorePoint(
    val id: String,
    val label: LocalizedText,
    val explain: LocalizedText,
    val x: Float,
    val y: Float,
)
