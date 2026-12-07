package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import io.github.me7aben.knack.App
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.StepScore
import io.github.me7aben.knack.ui.buddy.BellyGlyph
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.catalog.CatalogScreen
import io.github.me7aben.knack.ui.catalog.KitArt
import io.github.me7aben.knack.ui.catalog.KitCard
import io.github.me7aben.knack.ui.interaction.Checklist
import io.github.me7aben.knack.ui.interaction.ChecklistItem
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderList
import io.github.me7aben.knack.ui.kit.CrimperGeometry
import io.github.me7aben.knack.ui.kit.CrimperScene
import io.github.me7aben.knack.ui.kit.Rj45PlugScene
import io.github.me7aben.knack.ui.kit.T568B
import io.github.me7aben.knack.ui.live.ClassClosePanel
import io.github.me7aben.knack.ui.live.ClassGlance
import io.github.me7aben.knack.ui.live.ClassGradeRow
import io.github.me7aben.knack.ui.live.LiveRoomPanel
import io.github.me7aben.knack.ui.live.RoomNote
import io.github.me7aben.knack.ui.live.RoomParticipant
import io.github.me7aben.knack.ui.live.TeachNote
import io.github.me7aben.knack.ui.practice.HintCard
import io.github.me7aben.knack.ui.practice.HintRung
import io.github.me7aben.knack.ui.practice.PracticeStepFrame
import io.github.me7aben.knack.ui.practice.StepActions
import io.github.me7aben.knack.ui.practice.StepHeader
import io.github.me7aben.knack.ui.practice.StepNotice
import io.github.me7aben.knack.ui.result.CriticalNote
import io.github.me7aben.knack.ui.result.ResultScreen
import io.github.me7aben.knack.ui.system.AppLanguage
import io.github.me7aben.knack.ui.system.AppSettings
import io.github.me7aben.knack.ui.system.FirstRunScreen
import io.github.me7aben.knack.ui.system.KitProgress
import io.github.me7aben.knack.ui.system.ProgressScreen
import io.github.me7aben.knack.ui.system.SettingsScreen
import io.github.me7aben.knack.ui.theme.KnackTheme
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * Every screen drawn at the size of its design reference (a 390 × 844 dp phone at 2×, the teacher
 * desktop at 1440 × 900 dp), once in English and once in Spanish, with sample data in the same
 * language, to lay next to the design PNGs.
 */
@OptIn(ExperimentalTestApi::class)
class DesignCompareTest {
    private val root = File("build/design-compare")
    private val default = Locale.getDefault()

    @AfterTest
    fun restoreLocale() = Locale.setDefault(default)

    @Test
    fun english() = renderAll(Sample(es = false))

    @Test
    fun spanish() = renderAll(Sample(es = true))

    private fun renderAll(s: Sample) {
        Locale.setDefault(Locale.forLanguageTag(if (s.es) "es" else "en"))
        val out = File(root, if (s.es) "es" else "en").apply { mkdirs() }
        for ((name, content) in phones(s)) render(out, name, PHONE_W, PHONE_H, PHONE_DENSITY, content)
        render(out, "class-close", DESK_W, DESK_H, 1f) { classClose(s) }
        render(out, "teacher-room", DESK_W * 2, DESK_H * 2, 2f) { teacherRoom() }
        runDesktopComposeUiTest(width = PHONE_W, height = PHONE_H) {
            setContent { Phone { KnackTheme { crimpStep(s) } } }
            squeezeCrimper(CRIMP_CAPTURE_FRACTION)
            save(out, "step-crimp")
            onNodeWithTag("crimper").performTouchInput { up() }
        }
        runDesktopComposeUiTest(width = PHONE_W, height = PHONE_H) {
            setContent { Phone { App() } }
            onNodeWithTag("catalog-join").performClick()
            onNodeWithTag("live-toggle").performClick()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save(out, "join-live")
        }
    }

    private fun render(
        out: File,
        name: String,
        width: Int,
        height: Int,
        density: Float,
        content: @Composable () -> Unit,
    ) = runDesktopComposeUiTest(width = width, height = height) {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(density)) { KnackTheme { content() } }
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        save(out, name)
    }

    /** The critical crimp step on the crimper scene, as in the bench reference. */
    @Composable
    private fun crimpStep(s: Sample) =
        PracticeStepFrame(
            StepHeader(
                title = s("Crimp it: squeeze the handles", "Crimpa: aprieta los mangos"),
                caption = s("Fully seated before crimping", "Bien asentado antes de crimpar"),
                index = 6,
                total = 8,
                critical = true,
                criticalSteps = setOf(6),
            ),
            BuddyState().focus(on = true),
            muted = false,
            actions = StepActions(onClose = {}, onMuteChange = {}, onHint = {}),
        ) {
            CrimperScene(window = CRIMP_WINDOW, onRelease = {}, modifier = Modifier.fillMaxSize().testTag("crimper"))
        }

    /** Presses the crimper's knob and drags it [fraction] of the way, without letting go. */
    private fun ComposeUiTest.squeezeCrimper(fraction: Float) {
        onNodeWithTag("crimper").performTouchInput {
            val (scale, offset) = CrimperGeometry.fit(Size(width.toFloat(), height.toFloat()))
            val knob = offset + CrimperGeometry.KnobOpen * scale
            down(knob)
            moveBy(Offset(-CrimperGeometry.TRAVEL * scale * fraction, 0f))
        }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    @Composable
    private fun Phone(content: @Composable () -> Unit) =
        CompositionLocalProvider(LocalDensity provides Density(PHONE_DENSITY)) { content() }

    private fun ComposeUiTest.save(
        out: File,
        name: String,
    ) = ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(out, "$name.png"))

    @Suppress("LongMethod")
    private fun phones(s: Sample): List<Pair<String, @Composable () -> Unit>> {
        val header =
            StepHeader(
                title = s("Slide each wire into its slot", "Pon cada cable en su ranura"),
                caption = s("T568B · pin 1 on the left", "T568B · el pin 1 a la izquierda"),
                index = 3,
                total = 8,
                criticalSteps = setOf(6),
            )
        val actions = StepActions(onClose = {}, onMuteChange = {}, onHint = {})
        val wires = s.wires()
        return listOf(
            "catalog" to {
                CatalogScreen(s.kits(), {}, {}, {}, streakDays = 5)
            },
            "step" to {
                PracticeStepFrame(header, BuddyState().focus(on = true), muted = false, actions = actions) {
                    Rj45PlugScene(
                        wires.shuffled(Random(SHUFFLE_SEED)),
                        slots = T568B.ids.take(4) + List(4) { null },
                        onSlotsChange = {},
                        modifier = Modifier.fillMaxSize(),
                        highlightSlot = 4,
                    )
                }
            },
            "step-mistake" to {
                PracticeStepFrame(
                    header,
                    BuddyState(Mood.Worried),
                    muted = false,
                    actions = actions,
                    notice =
                        StepNotice.Mistake(
                            s("Two wires are swapped", "Hay dos cables cruzados"),
                            s("Drag 3 and 6 to swap them", "Arrastra el 3 y el 6 para cambiarlos"),
                        ),
                    belly = BellyGlyph.Sign("−2"),
                ) {
                    val swapped =
                        T568B.ids.toMutableList().apply {
                            this[2] = T568B.ids[5]
                            this[5] = T568B.ids[2]
                        }
                    Rj45PlugScene(
                        wires,
                        slots = swapped,
                        onSlotsChange = {},
                        modifier = Modifier.fillMaxSize(),
                        slotMarks = mapOf(2 to Mark.Wrong, 5 to Mark.Wrong),
                        checked = true,
                    )
                }
            },
            "step-checklist" to {
                PracticeStepFrame(
                    header.copy(
                        title = s("Check before crimping", "Revisa antes de crimpar"),
                        caption = s("Look at your real cable and tick each one", "Mira tu cable y marca cada punto"),
                        index = 5,
                    ),
                    BuddyState(),
                    muted = false,
                    actions = actions,
                ) {
                    Checklist(s.checks(), setOf("jacket", "front"), { _, _ -> }, Modifier.fillMaxWidth())
                }
            },
            "step-hint" to {
                PracticeStepFrame(
                    header.copy(caption = s("Guided · T568B", "Guiado · T568B")),
                    BuddyState(Mood.Hinting),
                    muted = false,
                    actions = actions,
                    footer = {
                        HintCard(
                            s("Look at slots 3 and 6. One of them is wrong.", "Mira las ranuras 3 y 6. Una está mal."),
                            rung = HintRung.Focus,
                        )
                    },
                ) { OrderList(wires.take(5), onOrderChanged = {}, modifier = Modifier.fillMaxWidth()) }
            },
            "step-critical" to {
                PracticeStepFrame(
                    header.copy(title = s("Crimp it", "Crimpa"), index = 6, critical = true),
                    BuddyState(Mood.Worried, alarmed = true),
                    muted = false,
                    actions = actions,
                    notice =
                        StepNotice.Critical(
                            title = s("The pins didn't go in", "Los pines no entraron"),
                            what =
                                s(
                                    "You let go at 54%. The pins stayed above the wires.",
                                    "Soltaste al 54 %. Los pines quedaron sobre los cables.",
                                ),
                            why =
                                s(
                                    "A half-crimped plug works on the bench and fails in the wall.",
                                    "Un conector a medio crimpar funciona en la mesa y falla en la pared.",
                                ),
                            doThis =
                                s(
                                    "Squeeze until you feel the click, then let go.",
                                    "Aprieta hasta sentir el clic y luego suelta.",
                                ),
                        ),
                ) {}
            },
            "result" to {
                ResultScreen(s("Crimp an RJ45 cable", "Crimpar un cable RJ45"), s.passed(), s.stepTitles(), {}, {})
            },
            "exam-critical" to {
                ResultScreen(
                    s("Exam · Crimp an RJ45 cable", "Examen · Crimpar un cable RJ45"),
                    s.failed(),
                    emptyList(),
                    {},
                    {},
                    criticalNote =
                        CriticalNote(
                            7,
                            s("Crimp it", "Crimpa"),
                            s(
                                "You released at 54% pressure: the pins were not pressed into the wires.",
                                "Soltaste al 54 %: los pines no se clavaron en los cables.",
                            ),
                        ),
                )
            },
            "progress" to {
                ProgressScreen(5, 9, listOf(true, true, true, true, true, false, false), s.progress())
            },
            "settings" to {
                SettingsScreen(AppSettings(language = if (s.es) AppLanguage.Spanish else AppLanguage.English), {}, {})
            },
            "first-run" to { FirstRunScreen({}) },
        )
    }

    @Composable
    private fun classClose(s: Sample) =
        ClassClosePanel(
            classTitle = s("Networks Lab", "Laboratorio de Redes"),
            procedureTitle = s("Crimp an RJ45 cable (T568B)", "Crimpar un cable RJ45 (T568B)"),
            rows =
                listOf(
                    ClassGradeRow("Sofía", "0", 0, "20"),
                    ClassGradeRow("Lucía", s("1 · order", "1 · orden"), 0, "18"),
                    ClassGradeRow("Joaquín", s("1 · order", "1 · orden"), 1, "17"),
                    ClassGradeRow("Mía", s("2 · order", "2 · orden"), 0, "16"),
                    ClassGradeRow("Camila", s("2 · order", "2 · orden"), 2, "14"),
                    ClassGradeRow("Diego", "", 0, null, criticalStep = 7),
                ),
            glance = ClassGlance("15.8", "17/18", 1),
            teachNext =
                listOf(
                    TeachNote(
                        s("Swapped 3 and 6 · 7 students", "Cruzaron el 3 y el 6 · 7 alumnos"),
                        s(
                            "The green pair is split in T568B. Show it before step 4.",
                            "En T568B el par verde va separado. Muéstralo antes del paso 4.",
                        ),
                    ),
                    TeachNote(
                        s("Released the crimp early · 4 students", "Soltaron la crimpadora antes · 4 alumnos"),
                        s("Practice the squeeze before the exam.", "Practiquen el apretón antes del examen."),
                    ),
                ),
            onExport = {},
            onNewClass = {},
        )

    @Composable
    private fun teacherRoom() =
        LiveRoomPanel(
            room = "0427",
            joinUri = "knack://join?host=192.168.1.20&port=8765&room=0427",
            address = "192.168.1.20:8765",
            participants =
                listOf("Lucía", "Mateo", "Diego", "Camila", "Joaquín", "Valeria", "Thiago").mapIndexed { i, name ->
                    RoomParticipant("c$i", name, roundTripMillis = if (i % 3 == 0) null else 20L + i * 7)
                },
            log = listOf(RoomNote.Joined("Lucía"), RoomNote.Joined("Mateo"), RoomNote.Answered("Diego", 34)),
            onPingAll = {},
        )

    /** Sample data in one language, the way a kit in that language would carry it. */
    private class Sample(
        val es: Boolean,
    ) {
        operator fun invoke(
            en: String,
            es: String,
        ) = if (this.es) es else en

        private val wireNames =
            listOf(
                "Blanco / naranja",
                "Naranja",
                "Blanco / verde",
                "Azul",
                "Blanco / azul",
                "Verde",
                "Blanco / marrón",
                "Marrón",
            )

        fun wires() = if (es) T568B.items.mapIndexed { i, item -> item.copy(label = wireNames[i]) } else T568B.items

        fun kits() =
            listOf(
                KitCard("rj45", this("Crimp an RJ45 cable", "Crimpar un cable RJ45"), 8, 1, KitArt.Connector),
                KitCard("led", this("LED on a breadboard", "LED en una protoboard"), 5),
                KitCard("solder", this("Inspect solder joints", "Revisar soldaduras"), 6),
                KitCard("wheel", this("Tighten a wheel in a star", "Ajustar una rueda en estrella"), 5),
            )

        fun checks() =
            listOf(
                ChecklistItem("jacket", this("The jacket is inside the plug", "La funda entra en el conector")),
                ChecklistItem("front", this("All 8 wires reach the front", "Los 8 cables llegan al frente")),
                ChecklistItem(
                    "order",
                    this("Order is still T568B from pin 1", "El orden sigue en T568B desde el pin 1"),
                ),
                ChecklistItem("pinch", this("Nothing is pinched at the back", "Nada queda apretado atrás")),
            )

        private val steps =
            listOf("Strip", "Untwist", "Flatten", "Order", "Trim", "Insert", "Crimp", "Test") to
                listOf("Pelar", "Destrenzar", "Aplanar", "Ordenar", "Cortar", "Insertar", "Crimpar", "Probar")

        fun stepTitles() = if (es) steps.second else steps.first

        private fun scores(vararg deductions: List<Deduction>) =
            stepTitles().indices.map { StepScore("s$it", 100, deductions.getOrElse(it) { emptyList() }) }

        fun passed() =
            Score(
                655,
                800,
                passed = true,
                criticalErrors = 0,
                overTime = false,
                percent = 85,
                steps =
                    scores(
                        emptyList(),
                        emptyList(),
                        emptyList(),
                        listOf(Deduction.WrongAnswer),
                        emptyList(),
                        listOf(Deduction.HintUsed),
                    ),
            )

        fun failed() =
            Score(
                600,
                800,
                passed = false,
                criticalErrors = 1,
                overTime = false,
                percent = 75,
                steps = scores(*Array(6) { emptyList() }, listOf(Deduction.CriticalError)),
            )

        fun progress() =
            listOf(
                KitProgress("rj45", this("RJ45 cable", "Cable RJ45"), 85),
                KitProgress("led", this("LED breadboard", "LED en protoboard"), 60),
                KitProgress("solder", this("Solder joints", "Soldaduras"), 30),
                KitProgress("wheel", this("Wheel star", "Rueda en estrella"), null),
            )
    }

    private companion object {
        const val PHONE_DENSITY = 2f
        const val SHUFFLE_SEED = 7
        const val CRIMP_CAPTURE_FRACTION = 0.8f
        val CRIMP_WINDOW = 0.72f..0.86f
        const val PHONE_W = 780
        const val PHONE_H = 1688
        const val DESK_W = 1440
        const val DESK_H = 900
        const val SETTLE_MILLIS = 1_500L
    }
}
