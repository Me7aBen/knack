package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.Intro
import io.github.me7aben.knack.model.IntroHotspot
import io.github.me7aben.knack.model.Procedure

/**
 * Edits of the kit's intro, as the intro card makes them. Texts are edited in one language at a
 * time; the other one is kept. Edits of a kit without an intro change nothing, except [setModel].
 */
object IntroEdits {
    /**
     * No intro when [model] is null; otherwise an intro of [model], starting with its usual points
     * and their default words. Picking the model the kit already has keeps everything.
     */
    fun setModel(
        procedure: Procedure,
        model: String?,
    ): Procedure =
        when (model) {
            null -> procedure.copy(intro = null)
            procedure.intro?.model -> procedure
            else -> procedure.copy(intro = Intro(model, IntroDefaults.starting(model)))
        }

    /** The sentence above the model; a blank one removes it. */
    fun setText(
        procedure: Procedure,
        language: String,
        value: String,
    ): Procedure =
        procedure.withIntro { intro ->
            intro.copy(text = if (value.isBlank()) null else (intro.text ?: text(value)).with(language, value))
        }

    /** Adds point [id] at the end, with its default words, or takes it out. */
    fun include(
        procedure: Procedure,
        id: String,
        on: Boolean,
    ): Procedure =
        procedure.withIntro { intro ->
            when {
                on && intro.hotspot(id) != null -> intro
                on -> intro.copy(hotspots = intro.hotspots + IntroDefaults.hotspot(id))
                else -> intro.copy(hotspots = intro.hotspots.filterNot { it.id == id })
            }
        }

    fun setLabel(
        procedure: Procedure,
        id: String,
        language: String,
        value: String,
    ): Procedure = procedure.withHotspot(id) { it.copy(label = it.label.with(language, value)) }

    fun setExplain(
        procedure: Procedure,
        id: String,
        language: String,
        value: String,
    ): Procedure = procedure.withHotspot(id) { it.copy(explain = it.explain.with(language, value)) }

    private fun Intro.hotspot(id: String): IntroHotspot? = hotspots.firstOrNull { it.id == id }

    private fun Procedure.withIntro(change: (Intro) -> Intro): Procedure =
        intro?.let { copy(intro = change(it)) } ?: this

    private fun Procedure.withHotspot(
        id: String,
        change: (IntroHotspot) -> IntroHotspot,
    ): Procedure =
        withIntro { intro -> intro.copy(hotspots = intro.hotspots.map { if (it.id == id) change(it) else it }) }
}
