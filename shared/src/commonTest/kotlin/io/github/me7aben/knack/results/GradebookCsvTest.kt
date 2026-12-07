package io.github.me7aben.knack.results

import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.model.LocalizedText
import io.github.me7aben.knack.scoring.GradeScale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GradebookCsvTest {
    @Test
    fun plainFieldsAreNotQuoted() {
        assertEquals("Ana", GradebookCsv.field("Ana"))
        assertEquals("", GradebookCsv.field(""))
        assertEquals(" spaced ", GradebookCsv.field(" spaced "))
    }

    @Test
    fun commasQuotesAndNewlinesAreQuoted() {
        assertEquals("\"Quispe, Lucía\"", GradebookCsv.field("Quispe, Lucía"))
        assertEquals("\"Ana \"\"la profe\"\"\"", GradebookCsv.field("Ana \"la profe\""))
        assertEquals("\"two\nlines\"", GradebookCsv.field("two\nlines"))
        assertEquals("\"cr\rhere\"", GradebookCsv.field("cr\rhere"))
        assertEquals("\"\"\"\"", GradebookCsv.field("\""))
    }

    @Test
    fun accentsAndEmojiPassThroughUnchanged() {
        assertEquals("Ñandú Pérez 🙂", GradebookCsv.field("Ñandú Pérez 🙂"))
    }

    @Test
    fun canvasGolden() {
        assertEquals(CANVAS_GOLDEN, GradebookCsv(GradebookFormat.Canvas).write(records()))
    }

    @Test
    fun moodleGolden() {
        val csv = GradebookCsv(GradebookFormat.Moodle, GradeValue.Percent, rosterIds = mapOf("Ana" to "a.flores"))
        assertEquals(MOODLE_GOLDEN, csv.write(records()))
    }

    @Test
    fun linesEndWithCrlfAndQuotedNewlinesStayInsideTheField() {
        val text = GradebookCsv(GradebookFormat.Moodle).write(listOf(record("Line\nbreak", points = 100)))
        assertEquals(listOf("Learner,Identifier,Crimp an RJ45 cable", "\"Line\nbreak\",,100", ""), text.split("\r\n"))
    }

    @Test
    fun bomIsOptional() {
        val records = listOf(record("Ana", points = 100))
        assertTrue(GradebookCsv(GradebookFormat.Canvas, bom = true).write(records).startsWith("Student,"))
        assertTrue(GradebookCsv(GradebookFormat.Canvas).write(records).startsWith("Student,"))
    }

    @Test
    fun assignmentNameCanTargetAnExistingCanvasAssignment() {
        val csv = GradebookCsv(GradebookFormat.Canvas, assignmentNames = mapOf("rj45" to "RJ45 lab (4521)"))
        val header = csv.write(listOf(record("Ana", points = 100))).lineSequence().first()
        assertEquals("Student,ID,SIS User ID,SIS Login ID,Section,RJ45 lab (4521)", header)
    }

    @Test
    fun lastPolicyTakesTheLatestAttempt() {
        val records = listOf(record("Ana", points = 180, finishedAt = 1), record("Ana", points = 120, finishedAt = 2))
        val best = GradebookCsv(GradebookFormat.Moodle).write(records)
        val last = GradebookCsv(GradebookFormat.Moodle, attempts = AttemptPolicy.Last).write(records)
        assertEquals("Ana,,180", best.split("\r\n")[1])
        assertEquals("Ana,,120", last.split("\r\n")[1])
    }

    companion object {
        private val CANVAS_GOLDEN =
            listOf(
                "Student,ID,SIS User ID,SIS Login ID,Section,Crimp an RJ45 cable,Solder a joint",
                "Points Possible,,,,,200,100",
                "Ana,,,,,200,90",
                "\"José \"\"Pepe\"\" Ñahui\",,,,,0,70",
                "\"Quispe, Lucía\",,,,,150,",
            ).joinToString("") { "$it\r\n" }

        private val MOODLE_GOLDEN =
            listOf(
                "Learner,Identifier,Crimp an RJ45 cable,Solder a joint",
                "Ana,a.flores,100,90",
                "\"José \"\"Pepe\"\" Ñahui\",,0,70",
                "\"Quispe, Lucía\",,75,",
            ).joinToString("") { "$it\r\n" }

        fun record(
            learner: String,
            procedureId: String = "rj45",
            title: String = "Crimp an RJ45 cable",
            points: Int,
            maxPoints: Int = 200,
            finishedAt: Long = 0,
        ): ResultRecord {
            val percent = points * 100 / maxPoints
            return ResultRecord(
                learner = learner,
                procedureId = procedureId,
                procedureTitle = LocalizedText(title),
                mode = Mode.Exam,
                completed = true,
                points = points,
                maxPoints = maxPoints,
                percent = percent,
                passed = percent >= 70,
                criticalErrors = 0,
                overTime = false,
                scale = GradeScale.Twenty,
                grade = GradeScale.Twenty.format(percent),
                steps = emptyList(),
                startedAtMillis = finishedAt - 1,
                finishedAtMillis = finishedAt,
                traceHash = "0000000000000000",
            )
        }

        /** Three learners, two procedures; one learner repeated a procedure and one skipped the second. */
        fun records(): List<ResultRecord> =
            listOf(
                record("Quispe, Lucía", points = 150, finishedAt = 10),
                record("Ana", points = 200, finishedAt = 11),
                record("Ana", points = 120, finishedAt = 12),
                record(
                    "Ana",
                    procedureId = "solder",
                    title = "Solder a joint",
                    points = 90,
                    maxPoints = 100,
                    finishedAt = 13,
                ),
                record("José \"Pepe\" Ñahui", points = 0, finishedAt = 14),
                record(
                    "José \"Pepe\" Ñahui",
                    procedureId = "solder",
                    title = "Solder a joint",
                    points = 70,
                    maxPoints = 100,
                ),
            )
    }
}
