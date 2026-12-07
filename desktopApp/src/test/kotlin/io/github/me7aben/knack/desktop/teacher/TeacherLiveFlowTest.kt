package io.github.me7aben.knack.desktop.teacher

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.desktop.live.LiveServer
import io.github.me7aben.knack.engine.Engine
import io.github.me7aben.knack.engine.Mode
import io.github.me7aben.knack.engine.PracticeAction
import io.github.me7aben.knack.engine.Trace
import io.github.me7aben.knack.live.ClassProgress
import io.github.me7aben.knack.live.ClassResult
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.live.LiveStatus
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.results.StepRecord
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.kit.BundledKits
import io.github.me7aben.knack.ui.kit.KitState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import java.io.File
import java.net.ServerSocket
import java.nio.file.Files
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The teacher's whole class with real phones on the loopback network: open the room, start the exam,
 * follow the benches, end the class and export it. Saves a capture of each moment.
 */
@OptIn(ExperimentalTestApi::class)
class TeacherLiveFlowTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }
    private val procedure = runBlocking { (BundledKits.load(BundledKits.rj45) as KitState.Ready).procedure }
    private val started = Engine.reduce(Engine.newPractice(procedure, Mode.Exam), PracticeAction.Start(0))

    private fun ComposeUiTest.save(name: String) {
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))
    }

    private fun ComposeUiTest.waitForTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    /** An exam of the RJ45 kit with wrong answers on [mistakes] and a critical error on [critical]. */
    private fun exam(
        name: String,
        percent: Int,
        mistakes: Set<Int> = emptySet(),
        critical: Int? = null,
    ): ClassResult {
        val steps =
            procedure.steps.mapIndexed { index, step ->
                val wrong = index in mistakes || index == critical
                StepRecord(
                    step.id,
                    if (wrong) 0 else 1,
                    !wrong,
                    if (wrong) 1 else 0,
                    0,
                    index == critical,
                    8_000,
                    emptyList(),
                )
            }
        val record =
            ResultRecord.from(started, name, GradeScale.Twenty).copy(
                completed = true,
                percent = percent,
                passed = critical == null && percent >= PASS_PERCENT,
                criticalErrors = if (critical == null) 0 else 1,
                steps = steps,
                finishedAtMillis = 60_000,
            )
        return ClassResult(record, Trace.encode(started.events))
    }

    @Test
    fun theTeacherStartsTheExamFollowsTheBenchesAndExportsTheClass() =
        runDesktopComposeUiTest(width = 1280, height = 800) {
            val server = LiveServer(RoomCode.parse("0427")!!, requestedPort = ServerSocket(0).use { it.localPort })
            val folder = Files.createTempDirectory("knack-class").toFile()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            try {
                setContent {
                    TeacherLiveScreen(
                        scale = GradeScale.Twenty,
                        exportFolder = { File(folder, it) },
                        folder = TeacherKitFolder(File(folder, "kits")),
                        newServer = { server },
                    )
                }
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) { server.port != 0 }
                val link = JoinLink("127.0.0.1", server.port, server.room)
                val names = listOf("Sofía", "Lucía", "Joaquín", "Diego")
                val phones = names.map { name -> LiveClient(scope).also { it.join(link, name) } }
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) { phones.all { it.status.value is LiveStatus.Connected } }

                waitForTag("class-start-exam")
                onNodeWithTag("class-start-exam").performClick()
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) {
                    server.liveClass.current.value
                        ?.mode == Mode.Exam
                }

                for ((i, phone) in phones.withIndex()) {
                    phone.send(ClassProgress(procedure.id, Mode.Exam, 2 + i, procedure.steps.size, i % 2).toEnvelope())
                }
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) { server.participants.value.all { it.progress != null } }
                save("live-01-benches.png")

                val exams =
                    listOf(
                        exam("Sofía", 100),
                        exam("Lucía", 86, mistakes = setOf(3)),
                        exam("Joaquín", 71, mistakes = setOf(3, 5)),
                        exam("Diego", 43, mistakes = setOf(3), critical = 6),
                    )
                phones.zip(exams).forEach { (phone, exam) -> phone.send(exam.toEnvelope()) }
                waitUntil(timeoutMillis = TIMEOUT_MILLIS) { server.liveClass.results.value.size == names.size }
                save("live-02-finished.png")

                onNodeWithTag("class-end").performClick()
                waitForTag("class-export")
                save("live-03-class-end.png")

                onNodeWithTag("class-export").performClick()
                waitForTag("class-note")
                val written = File(folder, procedure.id).list().orEmpty().sorted()
                assertEquals(
                    listOf(ClassExport.CANVAS_FILE, ClassExport.XAPI_FILE, ClassExport.MOODLE_FILE).sorted(),
                    written,
                )
                val moodle = File(folder, "${procedure.id}/${ClassExport.MOODLE_FILE}").readText()
                assertTrue(names.all { it in moodle }, moodle)
                save("live-04-exported.png")

                gradesFollowTheTeachersScale()
                assertEquals(moodle, File(folder, "${procedure.id}/${ClassExport.MOODLE_FILE}").readText())
            } finally {
                scope.cancel()
                folder.deleteRecursively()
            }
        }

    /** 0–20 as the room opened, then A–F chosen on the close screen (Lucía's 86 % is 17/20, then B). */
    private fun ComposeUiTest.gradesFollowTheTeachersScale() {
        assertTrue(onAllNodes(hasText("17/20")).fetchSemanticsNodes().isNotEmpty(), "Lucía's 86 % in 0–20")
        onNodeWithText("A–F").performClick()
        waitUntil(timeoutMillis = TIMEOUT_MILLIS) { onAllNodes(hasText("B")).fetchSemanticsNodes().isNotEmpty() }
        assertTrue(onAllNodes(hasText("17/20")).fetchSemanticsNodes().isEmpty())
        save("live-05-class-end-letter.png")
    }

    private companion object {
        const val SETTLE_MILLIS = 1_500L
        const val TIMEOUT_MILLIS = 20_000L
        const val PASS_PERCENT = 60
    }
}
