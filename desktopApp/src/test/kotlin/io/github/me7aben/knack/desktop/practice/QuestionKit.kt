package io.github.me7aben.knack.desktop.practice

import io.github.me7aben.knack.model.Choice
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.model.Procedure
import io.github.me7aben.knack.model.Scenes
import io.github.me7aben.knack.model.Step

/** A small bilingual kit with one step of each question control, for the UI tests only. */
object QuestionKit {
    private val explains =
        mapOf(
            "wet-hands" to LocalizedText("Water carries current to you.", "El agua te conduce la corriente."),
            "power-off" to
                LocalizedText(
                    "With the power off nothing can shock you.",
                    "Sin energía nada te puede dar una descarga.",
                ),
            "bare-wire" to LocalizedText("A bare wire can be live.", "Un cable pelado puede tener tensión."),
            "dry-gloves" to
                LocalizedText("Dry insulated gloves protect you.", "Los guantes secos y aislantes te protegen."),
            "crimper" to
                LocalizedText("The crimper seats the plug on the cable.", "La crimpadora fija el conector al cable."),
            "tester" to LocalizedText("The tester checks every pin.", "El probador revisa cada pin."),
            "stripper" to LocalizedText("The stripper removes the jacket.", "El pelacables quita la cubierta."),
            "bigger" to
                LocalizedText(
                    "A bigger fuse lets the cable overheat.",
                    "Un fusible mayor deja que el cable se recaliente.",
                ),
            "wire" to
                LocalizedText(
                    "A wire never blows: nothing protects the circuit.",
                    "Un cable nunca se funde: nada protege el circuito.",
                ),
        )

    fun explain(
        id: String,
        language: String,
    ): String = explains.getValue(id).forLanguage(language)

    private fun item(
        id: String,
        en: String,
        es: String,
    ) = Choice(id, LocalizedText(en, es), explain = explains[id])

    private val swipe =
        Step.DragToTarget(
            id = "swipe",
            instruction = LocalizedText("Safe or dangerous?", "¿Seguro o peligroso?"),
            pieces =
                listOf(
                    item("wet-hands", "Touch the board with wet hands", "Tocar el tablero con las manos mojadas"),
                    item("power-off", "Switch the power off first", "Cortar la energía primero"),
                    item("bare-wire", "Hold a bare wire", "Sujetar un cable pelado"),
                    item("dry-gloves", "Wear dry insulated gloves", "Usar guantes secos y aislantes"),
                ),
            targets =
                listOf(
                    Choice("danger", LocalizedText("Danger", "Peligro")),
                    Choice("safe", LocalizedText("Safe", "Seguro")),
                ),
            placement =
                mapOf(
                    "wet-hands" to "danger",
                    "power-off" to "safe",
                    "bare-wire" to "danger",
                    "dry-gloves" to "safe",
                ),
            scene = Scenes.SWIPE,
        )

    private val match =
        Step.DragToTarget(
            id = "match",
            instruction = LocalizedText("Match each tool with its use", "Une cada herramienta con su uso"),
            pieces =
                listOf(
                    item("crimper", "Crimper", "Crimpadora"),
                    item("tester", "Cable tester", "Probador de cables"),
                    item("stripper", "Stripper", "Pelacables"),
                ),
            targets =
                listOf(
                    Choice("seat-plug", LocalizedText("Seat the plug", "Fijar el conector")),
                    Choice("check-pins", LocalizedText("Check the pins", "Revisar los pines")),
                    Choice("remove-jacket", LocalizedText("Remove the jacket", "Quitar la cubierta")),
                ),
            placement = mapOf("crimper" to "seat-plug", "tester" to "check-pins", "stripper" to "remove-jacket"),
            scene = Scenes.MATCH,
            critical = false,
        )

    private val choose =
        Step.Choose(
            id = "choose",
            instruction = LocalizedText("Which fuse do you fit?", "¿Qué fusible colocas?"),
            options =
                listOf(
                    item("same", "One of the same rating", "Uno del mismo valor"),
                    item("bigger", "A bigger one, to be safe", "Uno mayor, por si acaso"),
                    item("wire", "A piece of wire", "Un trozo de cable"),
                ),
            correctOptionIds = setOf("same"),
            hint = LocalizedText("The fuse protects the cable.", "El fusible protege el cable."),
        )

    private val steps = listOf(swipe, match, choose).associateBy { it.id }

    fun procedure(ids: List<String>) =
        Procedure(
            schemaVersion = Procedure.SCHEMA_VERSION,
            id = "questions",
            title = LocalizedText("Questions", "Preguntas"),
            summary = LocalizedText("One step of each question control", "Un paso de cada control de pregunta"),
            steps = ids.map(steps::getValue),
        )
}
