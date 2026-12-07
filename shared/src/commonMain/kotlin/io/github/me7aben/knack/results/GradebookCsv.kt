package io.github.me7aben.knack.results

/** Which gradebook importer the CSV is written for. */
enum class GradebookFormat {
    /**
     * Canvas "Import grades in the Gradebook"
     * (https://community.instructure.com/t5/Instructor-Guide/How-do-I-import-grades-in-the-Gradebook/ta-p/807,
     * importer: https://github.com/instructure/canvas-lms/blob/master/lib/gradebook_importer.rb).
     *
     * Columns: `Student, ID, SIS User ID, SIS Login ID, Section`, then one column per assignment, plus an
     * optional `Points Possible` row. Canvas matches a row by `ID`, then `SIS User ID`, then
     * `SIS Login ID`, then the exact `Student` name. An assignment header `Name (123)` updates assignment
     * 123; a header without an id matches an assignment by exact title, or Canvas offers to create a new
     * one (not possible when multiple grading periods are on). The file must be UTF-8.
     */
    Canvas,

    /**
     * Moodle "Import grades: CSV file" (https://docs.moodle.org/503/en/Grade_import).
     *
     * Moodle needs a header row and then asks the teacher to map one column ("Map from") to a user field
     * ("Map to": user id, ID number, email or username), and each other column to an existing grade item
     * or a new one. Pick UTF-8 and the comma separator in the import form. Values must fit the grade
     * item's range: a new item defaults to 0–100, so [GradeValue.Percent] fits without changes.
     */
    Moodle,
}

/** What goes in the assignment column. */
enum class GradeValue {
    /** [ResultRecord.points], out of [ResultRecord.maxPoints] (written in the Canvas `Points Possible` row). */
    Points,

    /** [ResultRecord.percent], 0–100. */
    Percent,
}

/** Which attempt counts when a learner has several of the same procedure. */
enum class AttemptPolicy {
    /** Most points; on a tie, the one that finished last. */
    Best,

    /** The one that finished (or started) last. */
    Last,
}

/**
 * Practice results as a CSV a teacher imports into an LMS gradebook: one learner per row, one column per
 * procedure (an LMS assignment or grade item). Pure: it returns the text; saving it is up to the caller.
 *
 * What the teacher still has to do: Knack only knows the display name a learner joined with, never an LMS
 * account. Unless [rosterIds] maps each name to the LMS identifier, the identifier column stays empty and
 * the teacher maps the rows on import: in Canvas, either fill the `ID` (or SIS) column or make sure each
 * name is exactly the Canvas student name; in Moodle, fill the `Identifier` column with the ID number,
 * username or email and map it in "Map to". Rows that do not match are reported by the LMS, not imported.
 *
 * Open edX is not supported: its only CSV grade import (Instructor > Student Admin > View Gradebook >
 * Import Grades, https://docs.openedx.org/en/ulmo/educators/how-tos/data/manage_learner_grades.html) is
 * limited to master's-track courses, keys rows by the numeric edX `user_id` and can only override
 * existing graded subsections identified by hashed block ids, so a file must start from an Open edX
 * export. xAPI ([XapiStatements]) is the route for Open edX installations with an LRS.
 *
 * Quoting follows RFC 4180: fields with a comma, a double quote, CR or LF are quoted, quotes are doubled,
 * and lines end with CRLF. Text is UTF-8; [bom] adds a byte order mark so spreadsheet apps show accents.
 *
 * @property format the importer the columns are laid out for.
 * @property value points or percent in the assignment columns.
 * @property assignmentNames column title for each procedure id; by default the procedure's English title.
 *   For Canvas, `"Name (123)"` targets the existing assignment 123.
 * @property rosterIds LMS identifier for each learner display name, when the teacher has it.
 * @property attempts which attempt counts when a learner repeated a procedure.
 * @property bom start the text with U+FEFF.
 */
data class GradebookCsv(
    val format: GradebookFormat,
    val value: GradeValue = GradeValue.Points,
    val assignmentNames: Map<String, String> = emptyMap(),
    val rosterIds: Map<String, String> = emptyMap(),
    val attempts: AttemptPolicy = AttemptPolicy.Best,
    val bom: Boolean = false,
) {
    /** [records] as CSV text. Learners are sorted by name and procedures by first appearance. */
    fun write(records: List<ResultRecord>): String {
        val procedures = records.map { it.procedureId }.distinct()
        val byLearner = records.groupBy { it.learner }.entries.sortedBy { it.key }
        val maxPoints = procedures.map { id -> records.filter { it.procedureId == id }.maxOf { it.maxPoints } }
        val rows =
            buildList {
                add(identityHeader() + procedures.map { id -> assignmentName(id, records) })
                if (format == GradebookFormat.Canvas && value == GradeValue.Points) {
                    add(listOf(POINTS_POSSIBLE, "", "", "", "") + maxPoints.map { it.toString() })
                }
                for ((learner, own) in byLearner) {
                    add(identity(learner) + procedures.map { id -> cell(chosen(own.filter { it.procedureId == id })) })
                }
            }
        val text = rows.joinToString("") { row -> row.joinToString(",") { field(it) } + CRLF }
        return if (bom) "$text" else text
    }

    private fun identityHeader(): List<String> =
        when (format) {
            GradebookFormat.Canvas -> listOf("Student", "ID", "SIS User ID", "SIS Login ID", "Section")
            GradebookFormat.Moodle -> listOf("Learner", "Identifier")
        }

    private fun identity(learner: String): List<String> {
        val id = rosterIds[learner].orEmpty()
        return when (format) {
            GradebookFormat.Canvas -> listOf(learner, id, "", "", "")
            GradebookFormat.Moodle -> listOf(learner, id)
        }
    }

    private fun assignmentName(
        procedureId: String,
        records: List<ResultRecord>,
    ): String = assignmentNames[procedureId] ?: records.first { it.procedureId == procedureId }.procedureTitle.en

    private fun chosen(attemptsOfOne: List<ResultRecord>): ResultRecord? =
        when (attempts) {
            AttemptPolicy.Best -> attemptsOfOne.maxWithOrNull(compareBy<ResultRecord> { it.points }.thenBy(::endedAt))
            AttemptPolicy.Last -> attemptsOfOne.maxByOrNull(::endedAt)
        }

    private fun cell(record: ResultRecord?): String =
        when {
            record == null -> ""
            value == GradeValue.Points -> record.points.toString()
            else -> record.percent.toString()
        }

    companion object {
        private const val CRLF = "\r\n"
        private const val POINTS_POSSIBLE = "Points Possible"
        private const val NEEDS_QUOTES = ",\"\r\n"

        /** One RFC 4180 field: quoted only when it holds a comma, a double quote, CR or LF. */
        fun field(text: String): String =
            if (text.any { it in NEEDS_QUOTES }) {
                "\"${text.replace("\"", "\"\"")}\""
            } else {
                text
            }

        private fun endedAt(record: ResultRecord): Long =
            record.finishedAtMillis ?: record.startedAtMillis ?: Long.MIN_VALUE
    }
}
