package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Trace
import io.github.me7aben.knack.scoring.Scoring
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ProcedureTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun localizedTextFallsBackToEnglish() {
        val text = LocalizedText(en = "Crimp", es = "Ponchar")
        assertEquals("Ponchar", text.forLanguage("es"))
        assertEquals("Crimp", text.forLanguage("en"))
        assertEquals("Crimp", text.forLanguage("fr"))
        assertEquals("Crimp", LocalizedText(en = "Crimp").forLanguage("es"))
    }

    @Test
    fun quechuaFallsBackToSpanishThenEnglish() {
        assertEquals("Ch'uspi", LocalizedText(en = "Mosquito", es = "Zancudo", qu = "Ch'uspi").forLanguage("qu"))
        assertEquals("Zancudo", LocalizedText(en = "Mosquito", es = "Zancudo").forLanguage("qu"))
        assertEquals("Mosquito", LocalizedText(en = "Mosquito").forLanguage("qu"))
        assertEquals("Zancudo", LocalizedText(en = "Mosquito", es = "Zancudo", qu = "Ch'uspi").forLanguage("es"))
    }

    @Test
    fun everyStepTypeSurvivesAJsonRoundTrip() {
        val procedure = Fixtures.procedure()
        val decoded = json.decodeFromString<Procedure>(json.encodeToString(procedure))
        assertEquals(procedure, decoded)
    }

    @Test
    fun stepTypeComesFromTheTypeField() {
        val text =
            """
            {
              "schemaVersion": 1, "id": "p", "title": {"en": "P"}, "summary": {"en": "S"},
              "steps": [
                {"type": "checklist", "id": "c", "instruction": {"en": "Check"}, "critical": true,
                 "items": [{"id": "x", "label": {"en": "X"}}]}
              ]
            }
            """.trimIndent()
        val step = json.decodeFromString<Procedure>(text).steps.single()
        assertIs<Step.Checklist>(step)
        assertTrue(step.critical)
    }

    @Test
    fun packagesWithoutASceneLoadUnchanged() {
        val text =
            """
            {
              "schemaVersion": 1, "id": "p", "title": {"en": "P"}, "summary": {"en": "S"},
              "steps": [
                {"type": "order", "id": "o", "instruction": {"en": "Order"},
                 "items": [{"id": "a", "label": {"en": "A"}}, {"id": "b", "label": {"en": "B"}}],
                 "correctOrder": ["a", "b"]},
                {"type": "hold", "id": "h", "instruction": {"en": "Hold"},
                 "fillMillis": 1000, "windowStart": 0.5, "windowEnd": 0.8}
              ]
            }
            """.trimIndent()
        val steps = json.decodeFromString<Procedure>(text).steps
        assertEquals(null, assertIs<Step.Order>(steps[0]).scene)
        assertEquals(null, assertIs<Step.Hold>(steps[1]).scene)
    }

    @Test
    fun aSceneSurvivesAJsonRoundTrip() {
        val procedure = Fixtures.procedure(listOf(Fixtures.hold.copy(scene = Scenes.CRIMPER)))
        assertEquals(procedure, json.decodeFromString<Procedure>(json.encodeToString(procedure)))
    }

    @Test
    fun aSceneDoesNotChangeThePractice() {
        val plain = Fixtures.completeSample(Engine.newPractice(Fixtures.procedure()))
        val withScenes =
            Fixtures.procedure(
                Fixtures.allSteps.map {
                    when (it) {
                        is Step.Order -> it.copy(scene = Scenes.RJ45_PLUG)
                        is Step.Hold -> it.copy(scene = Scenes.CRIMPER)
                        else -> it
                    }
                },
            )
        val scened = Fixtures.completeSample(Engine.newPractice(withScenes))
        assertEquals(Trace.encode(plain.events), Trace.encode(scened.events), "same answers, same trace")
        assertEquals(Scoring.score(plain), Scoring.score(scened), "same score")
    }
}
