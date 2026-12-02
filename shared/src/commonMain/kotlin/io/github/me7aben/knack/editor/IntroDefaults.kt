package io.github.me7aben.knack.editor

import io.github.me7aben.knack.model.IntroHotspot
import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.model.LocalizedText

/**
 * Words to start from for each point of the bundled models, in English and Spanish: what the editor
 * fills in when a teacher picks a model or adds a point, ready to be rewritten for the kit.
 */
object IntroDefaults {
    /** The points an intro of [model] starts with: the ones most kits need. */
    fun starting(model: String): List<IntroHotspot> =
        IntroModels.hotspots[model]
            .orEmpty()
            .filter { it in Starting }
            .map(::hotspot)

    /** Point [id] with its default name and explanation (its id as the name if there are none). */
    fun hotspot(id: String): IntroHotspot =
        Words[id]?.let { (label, explain) -> IntroHotspot(id, label, explain) }
            ?: IntroHotspot(id, LocalizedText(id, id), LocalizedText(id, id))

    /** The default name of point [id], to tell the points apart in the editor. */
    fun label(id: String): LocalizedText = hotspot(id).label

    private val Starting = setOf("display", "dial", "off", "socket_10a", "socket_vohm", "socket_com")

    private fun t(
        en: String,
        es: String,
    ) = LocalizedText(en, es)

    private val Words: Map<String, Pair<LocalizedText, LocalizedText>> =
        mapOf(
            "display" to
                (
                    t("Display", "Pantalla") to
                        t(
                            "Shows the reading. A minus sign means the leads are the other way round.",
                            "Muestra la lectura. Un signo menos indica que las puntas están al revés.",
                        )
                ),
            "dial" to
                (
                    t("Dial", "Selector") to
                        t(
                            "Selects what the meter measures and its range.",
                            "Elige qué mide el multímetro y su escala.",
                        )
                ),
            "off" to
                (
                    t("OFF position", "Posición OFF") to
                        t(
                            "Switches the meter off. Store it in this position.",
                            "Apaga el multímetro. Guárdalo en esta posición.",
                        )
                ),
            "socket_10a" to
                (
                    t("10 A socket", "Borne 10 A") to
                        t(
                            "Only for high currents, with the meter in series.",
                            "Solo para corrientes altas, con el multímetro en serie.",
                        )
                ),
            "socket_vohm" to
                (
                    t("VΩmA socket", "Borne VΩmA") to
                        t(
                            "The red lead goes here for voltage, resistance and small currents.",
                            "Aquí va la punta roja para voltaje, resistencia y corrientes pequeñas.",
                        )
                ),
            "socket_com" to
                (
                    t("COM socket", "Borne COM") to
                        t(
                            "The common socket: the black lead always goes here.",
                            "El borne común: la punta negra va siempre aquí.",
                        )
                ),
            "probe_red" to
                (
                    t("Red lead", "Punta roja") to
                        t("Touches the positive side of what you measure.", "Toca el lado positivo de lo que mides.")
                ),
            "probe_black" to
                (
                    t("Black lead", "Punta negra") to
                        t("Touches the negative side, or ground.", "Toca el lado negativo, o tierra.")
                ),
        )
}
