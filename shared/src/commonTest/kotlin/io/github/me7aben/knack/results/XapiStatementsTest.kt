package io.github.me7aben.knack.results

import io.github.me7aben.knack.engine.PracticeEvent
import io.github.me7aben.knack.scoring.GradeScale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * xAPI output is part of the cross-platform contract: the golden below must come out byte for byte the
 * same on the JVM, Android and iOS targets.
 */
class XapiStatementsTest {
    private val state = ResultsFixtures.hintAndMistake()
    private val record = ResultRecord.from(state, "Lucía Quispe", GradeScale.Twenty)
    private val xapi = XapiStatements()
    private val statements = xapi.build(state.events, record)

    private val golden =
        """
        {"id":"a0786499-ce5c-5018-b6eb-d57e1d4b945c","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/attempted","display":{"en-US":"attempted"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:00.000Z"}
        {"id":"b82f1db2-a044-5b30-a093-c45eaae186f6","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/interacted","display":{"en-US":"interacted"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/order/hint","definition":{"type":"http://adlnet.gov/expapi/activities/interaction"}},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:04.000Z"}
        {"id":"5295029d-b8bd-5361-8cfe-da6646762ac3","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/answered","display":{"en-US":"answered"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/order","definition":{"type":"http://adlnet.gov/expapi/activities/cmi.interaction","interactionType":"other"}},"result":{"success":false,"extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/verdict":"Wrong","https://github.com/Me7aBen/knack/xapi/extensions/wrong-ids":["a","b","c"]}},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:09.500Z"}
        {"id":"a0f5fb06-22c4-5ee8-831d-89f12cef1547","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/answered","display":{"en-US":"answered"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/order","definition":{"type":"http://adlnet.gov/expapi/activities/cmi.interaction","interactionType":"other"}},"result":{"success":true,"extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/verdict":"Correct","https://github.com/Me7aBen/knack/xapi/extensions/wrong-ids":[]}},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:15.250Z"}
        {"id":"94ce00f0-79cf-53c0-9e54-2fafd7b81c12","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/completed","display":{"en-US":"completed"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/order","definition":{"type":"http://adlnet.gov/expapi/activities/cmi.interaction","interactionType":"other"}},"result":{"success":true,"completion":true},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:15.250Z"}
        {"id":"15063471-5d57-579a-941d-b3fb91f60ca8","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/answered","display":{"en-US":"answered"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/tap","definition":{"type":"http://adlnet.gov/expapi/activities/cmi.interaction","interactionType":"other"}},"result":{"success":true,"extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/verdict":"Correct","https://github.com/Me7aBen/knack/xapi/extensions/wrong-ids":[]}},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:21.000Z"}
        {"id":"c587869d-6e08-5be0-9b73-d177f7defbc5","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/completed","display":{"en-US":"completed"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b/steps/tap","definition":{"type":"http://adlnet.gov/expapi/activities/cmi.interaction","interactionType":"other"}},"result":{"success":true,"completion":true},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","contextActivities":{"parent":[{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}}]},"platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:21.000Z"}
        {"id":"09713c59-4267-5119-9be9-d73dbd47a513","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/completed","display":{"en-US":"completed"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}},"result":{"score":{"scaled":0.775,"raw":155,"min":0,"max":200},"success":true,"completion":true,"duration":"PT21S"},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:21.000Z"}
        {"id":"4bc9e267-e54f-5983-82d4-e46a1b9def92","actor":{"objectType":"Agent","name":"Lucía Quispe","account":{"homePage":"https://github.com/Me7aBen/knack/learners","name":"Lucía Quispe"}},"verb":{"id":"http://adlnet.gov/expapi/verbs/passed","display":{"en-US":"passed"}},"object":{"objectType":"Activity","id":"https://github.com/Me7aBen/knack/xapi/procedures/rj45-t568b","definition":{"name":{"en-US":"Crimp an RJ45 cable","es":"Ponchar un cable RJ45"},"type":"http://adlnet.gov/expapi/activities/assessment"}},"result":{"score":{"scaled":0.775,"raw":155,"min":0,"max":200},"success":true,"completion":true,"duration":"PT21S"},"context":{"registration":"3bc035fc-9f4c-5af1-ac85-cd13f4e097ba","platform":"Knack","language":"en-US","extensions":{"https://github.com/Me7aBen/knack/xapi/extensions/mode":"Practice","https://github.com/Me7aBen/knack/xapi/extensions/trace-hash":"8fb61410243f929d"}},"timestamp":"2026-11-23T14:00:21.000Z"}
        """.trimIndent()

    @Test
    fun matchesTheGolden() {
        assertEquals(golden, xapi.toJsonLines(statements))
    }

    @Test
    fun sameAttemptGivesTheSameIds() {
        val again = XapiStatements().build(ResultsFixtures.hintAndMistake().events, record)
        assertEquals(statements.map { it.id }, again.map { it.id })
        assertEquals(statements.size, statements.map { it.id }.toSet().size)
    }

    @Test
    fun otherLearnerOrAttemptGetsOtherIds() {
        val other = XapiStatements().build(state.events, record.copy(learner = "Ana"))
        assertTrue(statements.map { it.id }.intersect(other.map { it.id }.toSet()).isEmpty())
        val later = ResultsFixtures.hintAndMistake(start = ResultsFixtures.T0 + 60_000)
        val laterIds =
            xapi
                .build(
                    later.events,
                    ResultRecord.from(later, "Lucía Quispe", GradeScale.Twenty),
                ).map { it.id }
        assertTrue(statements.map { it.id }.intersect(laterIds.toSet()).isEmpty())
    }

    @Test
    fun everyStatementHasTheRequiredFields() {
        val iso = Regex("""\d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z""")
        val uuid = Regex("[0-9a-f]{8}-[0-9a-f]{4}-5[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}")
        for (element in Json.parseToJsonElement(xapi.toJson(statements)).jsonArray) {
            val s = element.jsonObject
            assertTrue(uuid.matches(s.string("id")), "id is a UUID v5")
            val actor = s.obj("actor")
            assertEquals("Agent", actor.string("objectType"))
            assertEquals("Lucía Quispe", actor.obj("account").string("name"))
            assertNotNull(actor.obj("account")["homePage"])
            assertFalse("mbox" in actor || "mbox_sha1sum" in actor || "openid" in actor, "no personal identifiers")
            assertTrue(s.obj("verb").string("id").startsWith("http://adlnet.gov/expapi/verbs/"))
            assertTrue(s.obj("object").string("id").startsWith("https://"))
            assertTrue(iso.matches(s.string("timestamp")), "timestamp is ISO 8601 UTC")
        }
    }

    @Test
    fun eventsMapToTheExpectedVerbs() {
        assertEquals(
            listOf(
                "attempted",
                "interacted",
                "answered",
                "answered",
                "completed",
                "answered",
                "completed",
                "completed",
                "passed",
            ),
            statements.map { it.verb.display.getValue("en-US") },
        )
    }

    @Test
    fun finishCarriesTheScore() {
        val result = assertNotNull(statements.last().result)
        val score = assertNotNull(result.score)
        assertEquals(0.775, score.scaled)
        assertEquals(155, score.raw)
        assertEquals(0, score.min)
        assertEquals(200, score.max)
        assertEquals(true, result.success)
        assertEquals("PT21S", result.duration)
    }

    @Test
    fun failedAttemptEndsWithFailed() {
        val failed = record.copy(passed = false)
        assertEquals(
            "failed",
            xapi
                .build(state.events, failed)
                .last()
                .verb.display
                .getValue("en-US"),
        )
    }

    @Test
    fun configurableIris() {
        val custom =
            XapiStatements(XapiConfig(baseIri = "https://lms.example.edu/knack", homePage = "https://lms.example.edu"))
        val first = custom.build(state.events, record).first()
        assertEquals("https://lms.example.edu/knack/procedures/rj45-t568b", first.`object`.id)
        assertEquals("https://lms.example.edu", first.actor.account.homePage)
    }

    @Test
    fun jsonReadsBack() {
        assertEquals(statements, xapi.fromJson(xapi.toJson(statements)))
    }

    @Test
    fun eventsOfAnotherAttemptAreRejected() {
        val other: List<PracticeEvent> = ResultsFixtures.clean().events
        assertFailsWith<IllegalArgumentException> { xapi.build(other, record) }
    }

    @Test
    fun scaledIsRoundedFromIntegers() {
        assertEquals(0.8571, scaledScore(600, 700))
        assertEquals(1.0, scaledScore(200, 200))
        assertEquals(0.0, scaledScore(0, 0))
    }

    @Test
    fun idsAreEscapedForIris() {
        assertEquals("a%20b%2Fc%C3%B1", iriSegment("a b/cñ"))
        assertEquals("rj45-t568b_v1.0~x", iriSegment("rj45-t568b_v1.0~x"))
    }

    private fun JsonObject.obj(key: String) = getValue(key).jsonObject

    private fun JsonObject.string(key: String) = getValue(key).jsonPrimitive.content
}
