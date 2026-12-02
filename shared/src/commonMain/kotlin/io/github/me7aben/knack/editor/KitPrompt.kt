package io.github.me7aben.knack.editor

/**
 * Making a kit with any chat assistant (Gemini, ChatGPT…), with no key in the app: [build] writes
 * instructions the teacher copies into the chat together with their manual, and [extractJson]
 * takes the kit back out of the reply. The editor then checks it like any kit, so a mistake of the
 * assistant shows up as a problem to fix, never as a broken kit on the phones.
 */
object KitPrompt {
    /** The instructions for the assistant, ending with the teacher's [material] (a manual, notes, a description). */
    fun build(material: String): String =
        buildString {
            append(INSTRUCTIONS.trimIndent())
            append("\n\n=== SOURCE MATERIAL ===\n")
            append(material.trim().ifEmpty { NO_MATERIAL })
            append("\n=== END ===\n")
        }

    /**
     * The JSON object in [reply]: from its first `{` to its last `}`, so code fences and any words
     * around it are dropped. Null when there is none.
     */
    fun extractJson(reply: String): String? {
        val start = reply.indexOf('{')
        val end = reply.lastIndexOf('}')
        return if (start < 0 || end <= start) null else reply.substring(start, end + 1)
    }

    private const val NO_MATERIAL = "(No material given: ask me which procedure to turn into a kit before writing it.)"

    private const val INSTRUCTIONS = """
        You turn a technical procedure into a practice kit for Knack, an app where students practice
        hands-on procedures on a drawn workbench before doing them for real. Read the source material at
        the end and reply with ONLY one JSON object (no explanations, no Markdown), following these rules.

        CONTENT RULES
        - Use only facts from the source material. Do not invent values, tools or steps.
        - 4 to 9 steps, in the real order of the procedure.
        - Every step is an action the student does: there are no steps that only show text.
        - Mark "critical": true only on steps where a mistake is a safety risk or ruins the work.
        - Each instruction is one short imperative sentence. A "hint" is optional: one sentence that
          explains the why, shown when the student asks for help.
        - Every text has English ("en") and Spanish ("es"), with the same meaning.
        - ids are short, lowercase, words joined by dashes ("strip-jacket"), unique inside the kit.

        STEP TYPES (use only these four)
        1. "checklist": things the student confirms before going on (tools, safety checks).
           Fields: "items": [ { "id", "label" } ]  (2 to 6 items)
        2. "order": put actions in the right order.
           Fields: "items": [ { "id", "label" } ]  (3 to 6 items), "correctOrder": [ ids in the right order ]
        3. "setValue": choose a number on a dial (a voltage, a length, a torque).
           Fields: "min", "max", "target", "tolerance" (accepted distance from target), "step" (dial
           increment), "unit" (e.g. "V", "mm"). min < target < max.
        4. "hold": press and hold, releasing at the right moment (squeeze a tool, hold a button).
           Fields: "fillMillis" (how long the gauge takes to fill, 2000 to 5000), "windowStart" and
           "windowEnd" (fractions from 0 to 1 of the gauge where releasing is correct, e.g. 0.6 and 0.85).

        Every step also has: "type", "id", "instruction": { "en", "es" }, and optionally
        "hint": { "en", "es" } and "critical".

        JSON SHAPE (an example with made-up content; write your own from the material)
        {
          "schemaVersion": 1,
          "id": "replace-fuse",
          "title": { "en": "Replace a fuse", "es": "Cambiar un fusible" },
          "summary": { "en": "Swap a blown fuse safely.", "es": "Cambia un fusible quemado con seguridad." },
          "steps": [
            {
              "type": "checklist", "id": "prepare",
              "instruction": { "en": "Get ready", "es": "Prepárate" },
              "critical": true,
              "items": [
                { "id": "power-off", "label": { "en": "Power switched off", "es": "Energía apagada" } },
                { "id": "same-rating", "label": { "en": "Fuse of the same rating", "es": "Fusible del mismo valor" } }
              ]
            },
            {
              "type": "order", "id": "swap",
              "instruction": { "en": "Put the swap in order", "es": "Ordena el cambio" },
              "hint": { "en": "Never touch the holder with power on.", "es": "Nunca toques el portafusible con energía." },
              "items": [
                { "id": "open", "label": { "en": "Open the holder", "es": "Abrir el portafusible" } },
                { "id": "remove", "label": { "en": "Remove the old fuse", "es": "Retirar el fusible viejo" } },
                { "id": "insert", "label": { "en": "Insert the new fuse", "es": "Colocar el fusible nuevo" } }
              ],
              "correctOrder": ["open", "remove", "insert"]
            },
            {
              "type": "setValue", "id": "rating",
              "instruction": { "en": "Choose the fuse rating", "es": "Elige el valor del fusible" },
              "min": 0, "max": 20, "target": 10, "tolerance": 0, "step": 1, "unit": "A"
            }
          ]
        }
    """
}
