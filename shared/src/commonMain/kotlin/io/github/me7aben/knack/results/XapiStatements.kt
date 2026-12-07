package io.github.me7aben.knack.results

import io.github.me7aben.knack.engine.PracticeEvent
import io.github.me7aben.knack.engine.Verdict
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray

/**
 * Where xAPI identifiers live. Both IRIs belong to whoever runs the class: set them to the school's or
 * the LMS's address so statements from different tools do not mix. The defaults only keep exports valid.
 *
 * @property baseIri prefix of every activity and extension id, without a trailing slash.
 * @property homePage the system the learner accounts belong to (xAPI `actor.account.homePage`).
 * @property language the language tag of verb displays and of the English activity names.
 */
data class XapiConfig(
    val baseIri: String = "https://github.com/Me7aBen/knack/xapi",
    val homePage: String = "https://github.com/Me7aBen/knack/learners",
    val language: String = "en-US",
)

/**
 * Turns a practice trace into xAPI 1.0.3 statements (https://github.com/adlnet/xAPI-Spec/blob/master/xAPI-Data.md).
 * Pure and offline: it only builds JSON; sending it to an LRS is a separate step.
 *
 * Mapping, one statement per event unless noted (verbs are from the ADL vocabulary,
 * http://adlnet.gov/expapi/verbs/):
 * - `started` → `attempted` the procedure.
 * - `hint` → `interacted` with the step's hint activity (`…/steps/{step}/hint`); xAPI has no hint verb.
 * - `answered` → `answered` the step, `result.success` = the verdict was correct, and the verdict and
 *   wrong element ids as result extensions.
 * - `stepDone` → `completed` the step, `result.success` = the step passed.
 * - `finished` → two statements: `completed` the procedure with `result.score` (scaled, raw, min, max),
 *   `success` and `duration`, then `passed` or `failed` with the same result.
 *
 * Determinism: no random UUIDs and no clock. Statement ids are UUID v5 (see [Uuid5]) of
 * `"{traceHash}/{learner}/{index}"` in a namespace derived from [XapiConfig.baseIri]; the attempt's
 * `context.registration` is the UUID v5 of `"{traceHash}/{learner}"`. Exporting the same attempt twice
 * gives the same ids, so an LRS rejects the duplicate instead of counting it twice.
 *
 * The actor is an account (`homePage` + display name) with the display name; never an email or mbox.
 */
class XapiStatements(
    private val config: XapiConfig = XapiConfig(),
) {
    /**
     * The statements for [events], which must be the trace of [record] (checked through
     * [ResultRecord.traceHash]).
     */
    fun build(
        events: List<PracticeEvent>,
        record: ResultRecord,
    ): List<XapiStatement> {
        require(ResultRecord.traceHash(events) == record.traceHash) { "The events are not the trace of this record" }
        val attempt = Attempt(config, record)
        val startedAt = events.firstOrNull()?.atMillis ?: 0L
        return events
            .flatMap { event -> attempt.statementsFor(event, startedAt) }
            .mapIndexed { index, draft -> draft.copy(id = attempt.statementId(index)) }
    }

    /** [statements] as a pretty-printed JSON array, the body an LRS accepts on `POST /statements`. */
    fun toJson(statements: List<XapiStatement>): String =
        pretty.encodeToString(ListSerializer(XapiStatement.serializer()), statements)

    /** One compact statement per line (JSON Lines), like the engine's trace: easy to append and to diff. */
    fun toJsonLines(statements: List<XapiStatement>): String =
        statements.joinToString("\n") { compact.encodeToString(XapiStatement.serializer(), it) }

    /** Reads statements written by [toJson]. */
    fun fromJson(text: String): List<XapiStatement> =
        pretty.decodeFromString(ListSerializer(XapiStatement.serializer()), text)

    private companion object {
        val compact =
            Json {
                explicitNulls = false
                encodeDefaults = true
            }
        val pretty = Json(compact) { prettyPrint = true }
    }
}

/** Builds the statements of one attempt. */
private class Attempt(
    private val config: XapiConfig,
    private val record: ResultRecord,
) {
    private val namespace = Uuid5.of(Uuid5.NAMESPACE_URL, config.baseIri)
    private val registration = Uuid5.of(namespace, "${record.traceHash}/${record.learner}")
    private val actor = XapiActor(name = record.learner, account = XapiAccount(config.homePage, record.learner))
    private val procedure =
        XapiActivity(
            id = "${config.baseIri}/procedures/${iriSegment(record.procedureId)}",
            definition =
                XapiDefinition(
                    name = names(record.procedureTitle.en, record.procedureTitle.es),
                    type = ACTIVITY_ASSESSMENT,
                ),
        )

    fun statementId(index: Int): String = Uuid5.of(namespace, "${record.traceHash}/${record.learner}/$index")

    fun statementsFor(
        event: PracticeEvent,
        startedAt: Long,
    ): List<XapiStatement> =
        when (event) {
            is PracticeEvent.Started -> listOf(statement(VERB_ATTEMPTED, procedure, event.atMillis))
            is PracticeEvent.HintShown ->
                listOf(statement(VERB_INTERACTED, hint(event.stepId), event.atMillis, parent = true))
            is PracticeEvent.Answered -> listOf(answered(event))
            is PracticeEvent.StepDone ->
                listOf(
                    statement(
                        VERB_COMPLETED,
                        step(event.stepId),
                        event.atMillis,
                        result = XapiResult(success = event.passed, completion = true),
                        parent = true,
                    ),
                )
            is PracticeEvent.Finished -> {
                val result = finalResult(event.atMillis - startedAt)
                listOf(
                    statement(VERB_COMPLETED, procedure, event.atMillis, result),
                    statement(if (record.passed) VERB_PASSED else VERB_FAILED, procedure, event.atMillis, result),
                )
            }
        }

    private fun answered(event: PracticeEvent.Answered): XapiStatement =
        statement(
            VERB_ANSWERED,
            step(event.stepId),
            event.atMillis,
            result =
                XapiResult(
                    success = event.verdict == Verdict.Correct,
                    extensions =
                        mapOf(
                            extension("verdict") to JsonPrimitive(event.verdict.name),
                            extension("wrong-ids") to
                                buildJsonArray {
                                    for (wrongId in event.wrongIds) add(JsonPrimitive(wrongId))
                                },
                        ),
                ),
            parent = true,
        )

    private fun finalResult(durationMillis: Long) =
        XapiResult(
            score =
                XapiScore(
                    scaled = scaledScore(record.points, record.maxPoints),
                    raw = record.points,
                    min = 0,
                    max = record.maxPoints,
                ),
            success = record.passed,
            completion = record.completed,
            duration = IsoTime.duration(durationMillis),
        )

    private fun statement(
        verb: Pair<String, String>,
        activity: XapiActivity,
        atMillis: Long,
        result: XapiResult? = null,
        parent: Boolean = false,
    ) = XapiStatement(
        id = "",
        actor = actor,
        verb = XapiVerb(verb.first, mapOf(config.language to verb.second)),
        `object` = activity,
        result = result,
        context =
            XapiContext(
                registration = registration,
                contextActivities = if (parent) XapiContextActivities(parent = listOf(procedure)) else null,
                platform = PLATFORM,
                language = config.language,
                extensions =
                    mapOf(
                        extension("mode") to JsonPrimitive(record.mode.name),
                        extension("trace-hash") to JsonPrimitive(record.traceHash),
                    ),
            ),
        timestamp = IsoTime.utc(atMillis),
    )

    private fun step(stepId: String) =
        XapiActivity(
            id = "${procedure.id}/steps/${iriSegment(stepId)}",
            definition = XapiDefinition(type = ACTIVITY_INTERACTION, interactionType = "other"),
        )

    private fun hint(stepId: String) =
        XapiActivity(
            id = "${procedure.id}/steps/${iriSegment(stepId)}/hint",
            definition = XapiDefinition(type = ACTIVITY_HINT),
        )

    private fun extension(name: String) = "${config.baseIri}/extensions/$name"

    private fun names(
        en: String,
        es: String?,
    ): Map<String, String> =
        buildMap {
            put(config.language, en)
            if (es != null) put("es", es)
        }

    companion object {
        const val PLATFORM = "Knack"
        private const val ADL_VERBS = "http://adlnet.gov/expapi/verbs/"
        val VERB_ATTEMPTED = "${ADL_VERBS}attempted" to "attempted"
        val VERB_INTERACTED = "${ADL_VERBS}interacted" to "interacted"
        val VERB_ANSWERED = "${ADL_VERBS}answered" to "answered"
        val VERB_COMPLETED = "${ADL_VERBS}completed" to "completed"
        val VERB_PASSED = "${ADL_VERBS}passed" to "passed"
        val VERB_FAILED = "${ADL_VERBS}failed" to "failed"
        const val ACTIVITY_ASSESSMENT = "http://adlnet.gov/expapi/activities/assessment"
        const val ACTIVITY_INTERACTION = "http://adlnet.gov/expapi/activities/cmi.interaction"
        const val ACTIVITY_HINT = "http://adlnet.gov/expapi/activities/interaction"
    }
}

private const val SCALE = 10_000
private const val HEX = 16
private val UNRESERVED = (('a'..'z') + ('A'..'Z') + ('0'..'9') + "-._~".toList()).toSet()

/**
 * [points] / [max] rounded half up to four decimals, built from integers so every platform prints the
 * same number.
 */
internal fun scaledScore(
    points: Int,
    max: Int,
): Double = if (max <= 0) 0.0 else ((2L * points * SCALE + max) / (2L * max)).toDouble() / SCALE

/** Percent-encodes everything outside RFC 3986 "unreserved", so any id fits in an IRI path segment. */
internal fun iriSegment(id: String): String =
    id.encodeToByteArray().joinToString("") { byte ->
        val code = byte.toInt() and 0xff
        val c = code.toChar()
        if (c in UNRESERVED) {
            c.toString()
        } else {
            "%${code.toString(HEX).uppercase().padStart(2, '0')}"
        }
    }

/** An xAPI statement, with only the properties Knack writes. */
@Serializable
data class XapiStatement(
    val id: String,
    val actor: XapiActor,
    val verb: XapiVerb,
    val `object`: XapiActivity,
    val result: XapiResult? = null,
    val context: XapiContext? = null,
    /** ISO 8601, UTC, millisecond precision. */
    val timestamp: String,
)

@Serializable
data class XapiActor(
    val objectType: String = "Agent",
    val name: String,
    val account: XapiAccount,
)

@Serializable
data class XapiAccount(
    val homePage: String,
    val name: String,
)

@Serializable
data class XapiVerb(
    val id: String,
    val display: Map<String, String>,
)

@Serializable
data class XapiActivity(
    val objectType: String = "Activity",
    val id: String,
    val definition: XapiDefinition? = null,
)

@Serializable
data class XapiDefinition(
    val name: Map<String, String>? = null,
    val type: String,
    val interactionType: String? = null,
)

@Serializable
data class XapiResult(
    val score: XapiScore? = null,
    val success: Boolean? = null,
    val completion: Boolean? = null,
    val duration: String? = null,
    val extensions: Map<String, JsonElement>? = null,
)

@Serializable
data class XapiScore(
    val scaled: Double,
    val raw: Int,
    val min: Int,
    val max: Int,
)

@Serializable
data class XapiContext(
    val registration: String,
    val contextActivities: XapiContextActivities? = null,
    val platform: String,
    val language: String,
    val extensions: Map<String, JsonElement>,
)

@Serializable
data class XapiContextActivities(
    @SerialName("parent") val parent: List<XapiActivity>,
)
