package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IntroRulesTest {
    private fun point(
        id: String,
        label: String = "Name of $id",
        explain: String = "What $id is for.",
        es: String? = "Para qué sirve $id.",
    ) = IntroHotspot(id, LocalizedText(label, "Nombre de $id"), LocalizedText(explain, es))

    private val intro = Intro(IntroModels.MULTIMETER, listOf(point("socket_com"), point("socket_vohm"), point("dial")))

    private fun procedure(intro: Intro?) =
        Procedure(
            schemaVersion = Procedure.SCHEMA_VERSION,
            id = "meter",
            title = Fixtures.text("Meter"),
            summary = Fixtures.text("Use a meter"),
            steps = listOf(Fixtures.order),
            intro = intro,
        )

    private fun codes(intro: Intro) = ProcedureValidator.validate(procedure(intro)).map { it.code }

    @Test
    fun aGoodIntroAndNoIntroArePassed() {
        assertEquals(emptyList(), ProcedureValidator.validate(procedure(intro)))
        assertEquals(emptyList(), ProcedureValidator.validate(procedure(null)))
    }

    @Test
    fun theModelMustBeOneOfTheApp() {
        val errors = ProcedureValidator.validate(procedure(intro.copy(model = "oscilloscope")))
        assertEquals(listOf(ValidationCode.UnknownIntroModel), errors.map { it.code })
        assertEquals(listOf("oscilloscope", IntroModels.names.joinToString()), errors.single().args)
        assertNull(errors.single().stepId, "an intro problem belongs to no step")
    }

    @Test
    fun pointsMustBeTheModelsOwnAndNamedOnce() {
        val strange = intro.copy(hotspots = intro.hotspots + point("trigger") + point("knob"))
        val error = ProcedureValidator.validate(procedure(strange)).single()
        assertEquals(ValidationCode.UnknownHotspotIds, error.code)
        assertEquals(listOf("trigger, knob", IntroModels.MULTIMETER), error.args)
        assertEquals(
            listOf(ValidationCode.DuplicateHotspotIds),
            codes(intro.copy(hotspots = intro.hotspots + point("dial"))),
        )
    }

    @Test
    fun anIntroHasTwoToEightPoints() {
        val one = ProcedureValidator.validate(procedure(intro.copy(hotspots = listOf(point("dial"))))).single()
        assertEquals(ValidationCode.IntroHotspotCount, one.code)
        assertEquals(listOf("2", "8", "1"), one.args)
        val all = IntroModels.hotspots.getValue(IntroModels.MULTIMETER).map { point(it) }
        assertEquals(emptyList(), codes(intro.copy(hotspots = all)), "every point of the multimeter is fine")
        assertTrue(ValidationCode.IntroHotspotCount in codes(intro.copy(hotspots = all + point("dial"))))
    }

    @Test
    fun noTextOfTheIntroIsBlank() {
        val blankName = intro.copy(hotspots = listOf(point("dial", label = " "), point("off")))
        val blankSpanish = intro.copy(hotspots = listOf(point("dial"), point("off", es = "")))
        val blankText = intro.copy(text = LocalizedText(""))
        assertEquals(listOf("dial"), ProcedureValidator.validate(procedure(blankName)).single().args)
        assertEquals(listOf("off"), ProcedureValidator.validate(procedure(blankSpanish)).single().args)
        assertEquals(listOf("text"), ProcedureValidator.validate(procedure(blankText)).single().args)
        assertEquals(listOf(ValidationCode.EmptyIntroText), codes(blankText))
        assertEquals(emptyList(), codes(intro.copy(hotspots = listOf(point("dial", es = null), point("off")))))
    }

    @Test
    fun theIntroIsReadFromJsonAndIsOptional() {
        val json = Json { ignoreUnknownKeys = true }
        val text =
            """
            {"model": "multimeter", "text": {"en": "Look"},
             "hotspots": [{"id": "dial", "label": {"en": "Dial", "es": "Selector"},
                           "explain": {"en": "Picks the range."}}]}
            """.trimIndent()
        val read = json.decodeFromString<Intro>(text)
        assertEquals(
            "Selector",
            read.hotspots
                .single()
                .label
                .forLanguage("es"),
        )
        assertEquals("Look", read.text?.en)
        val encoded = json.encodeToString(Procedure.serializer(), procedure(null))
        assertTrue("intro" !in encoded, "a kit without an intro does not write one")
    }
}
