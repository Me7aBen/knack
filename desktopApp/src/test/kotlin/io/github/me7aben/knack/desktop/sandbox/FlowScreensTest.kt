package io.github.me7aben.knack.desktop.sandbox

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import io.github.me7aben.knack.App
import io.github.me7aben.knack.history.Attempt
import io.github.me7aben.knack.history.AttemptHistory
import io.github.me7aben.knack.history.LocalStamp
import io.github.me7aben.knack.results.ResultRecord
import io.github.me7aben.knack.scoring.Deduction
import io.github.me7aben.knack.scoring.Score
import io.github.me7aben.knack.scoring.StepScore
import io.github.me7aben.knack.ui.buddy.BellyGlyph
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.interaction.Mark
import io.github.me7aben.knack.ui.interaction.OrderList
import io.github.me7aben.knack.ui.kit.T568B
import io.github.me7aben.knack.ui.live.ClassClosePanel
import io.github.me7aben.knack.ui.live.ClassGlance
import io.github.me7aben.knack.ui.live.ClassGradeRow
import io.github.me7aben.knack.ui.live.TeachNote
import io.github.me7aben.knack.ui.practice.HintCard
import io.github.me7aben.knack.ui.practice.HintRung
import io.github.me7aben.knack.ui.practice.PracticeStepFrame
import io.github.me7aben.knack.ui.practice.StepActions
import io.github.me7aben.knack.ui.practice.StepHeader
import io.github.me7aben.knack.ui.practice.StepNotice
import io.github.me7aben.knack.ui.practice.Thought
import io.github.me7aben.knack.ui.result.CriticalNote
import io.github.me7aben.knack.ui.result.ResultScreen
import io.github.me7aben.knack.ui.system.AppLanguage
import io.github.me7aben.knack.ui.system.AppSettings
import io.github.me7aben.knack.ui.system.FirstRunScreen
import io.github.me7aben.knack.ui.system.KitProgress
import io.github.me7aben.knack.ui.system.ProgressScreen
import io.github.me7aben.knack.ui.system.ReminderTime
import io.github.me7aben.knack.ui.system.SettingsScreen
import io.github.me7aben.knack.ui.theme.KnackTheme
import kotlinx.coroutines.flow.flowOf
import java.io.File
import java.util.Locale
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals

/** The practice frame and the system screens, drawn with sample data. */
@OptIn(ExperimentalTestApi::class)
class FlowScreensTest {
    private val captures = File("build/sandbox-captures").apply { mkdirs() }

    private val header =
        StepHeader(
            title = "Slide each wire into its slot",
            caption = "T568B · pin 1 at the top",
            index = 3,
            total = 8,
            criticalSteps = setOf(6),
        )

    private val actions = StepActions(onClose = {}, onMuteChange = {}, onHint = {})

    private fun phone(
        name: String,
        height: Int = PHONE_HEIGHT,
        content: @Composable () -> Unit,
    ) = runDesktopComposeUiTest(width = PHONE_WIDTH, height = height) {
        setContent { KnackTheme { content() } }
        mainClock.advanceTimeBy(SETTLE_MILLIS)
        save(name)
    }

    @Test
    fun stepFrameStates() {
        phone("14-step.png") {
            PracticeStepFrame(header, BuddyState().focus(on = true), muted = false, actions = actions) {
                OrderList(T568B.items, onOrderChanged = {}, modifier = Modifier.fillMaxWidth())
            }
        }
        phone("15-step-mistake.png") {
            PracticeStepFrame(
                header,
                BuddyState(Mood.Worried),
                muted = true,
                actions = actions,
                notice = StepNotice.Mistake("Two wires are swapped", "Drag 3 and 6 to swap them"),
                belly = BellyGlyph.Sign("−2"),
                thought = Thought("The green pair is split in T568B"),
            ) {
                OrderList(
                    T568B.items,
                    onOrderChanged = {},
                    marks = mapOf(T568B.ids[2] to Mark.Wrong, T568B.ids[5] to Mark.Wrong, T568B.ids[0] to Mark.Correct),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        phone("16-step-critical.png") {
            PracticeStepFrame(
                header.copy(title = "Crimp it", index = 6, critical = true),
                BuddyState(Mood.Worried, alarmed = true),
                muted = false,
                actions = actions,
                notice =
                    StepNotice.Critical(
                        title = "The pins didn't go in",
                        what = "You let go at 54 %. The pins stayed above the wires.",
                        why = "A half-crimped plug works on the bench and fails in the wall.",
                        doThis = "Squeeze until you feel the click, then let go.",
                    ),
            ) {}
        }
        phone("17-step-hint.png") {
            PracticeStepFrame(
                header,
                BuddyState(Mood.Hinting),
                muted = false,
                actions = actions,
                footer = { HintCard("Look at slots 3 and 6. One of them is wrong.", rung = HintRung.Focus) },
            ) { OrderList(T568B.items.take(5), onOrderChanged = {}, modifier = Modifier.fillMaxWidth()) }
        }
    }

    @Test
    fun criticalPauseOffersARetry() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            var retries = 0
            setContent {
                KnackTheme {
                    PracticeStepFrame(
                        header,
                        BuddyState(),
                        muted = false,
                        actions = actions.copy(onRetry = { retries++ }, onHint = null),
                        notice = StepNotice.Critical("Stop", "What", "Why", "Do"),
                    ) {}
                }
            }
            onNodeWithTag("step-critical-paused").assertIsDisplayed()
            onNodeWithTag("step-title").assertTextEquals("Stop")
            onNodeWithTag("step-retry").performClick()
            assertEquals(1, retries)
        }

    @Test
    fun systemScreens() {
        phone("18-progress.png") {
            ProgressScreen(
                streakDays = 5,
                bestStreak = 9,
                week = listOf(true, true, true, true, true, false, false),
                kits =
                    listOf(
                        KitProgress("rj45", "RJ45 cable", 85),
                        KitProgress("led", "LED breadboard", 60),
                        KitProgress("solder", "Solder joints", 30),
                        KitProgress("wheel", "Wheel star", null),
                    ),
            )
        }
        inLanguage("en") {
            phone("19-settings.png") { SettingsScreen(AppSettings(), {}, {}) }
            phone("19-settings-notifications-off.png") {
                SettingsScreen(AppSettings(), {}, {}, notificationsBlocked = true)
            }
            phone("20-first-run.png") { FirstRunScreen({}) }
        }
        inLanguage("es") {
            phone("19-settings-es.png") { SettingsScreen(AppSettings(language = AppLanguage.Spanish), {}, {}) }
            phone("20-first-run-es.png") { FirstRunScreen({}) }
        }
    }

    @Test
    fun reminderTimeIsPickedFromTheCaption() =
        inLanguage("en") {
            runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
                var settings by mutableStateOf(AppSettings(reminder = true))
                setContent { KnackTheme { SettingsScreen(settings, { settings = it }, {}) } }
                onNodeWithTag("settings-reminder-picker").assertDoesNotExist()
                onNodeWithTag("settings-reminder-caption").performClick()
                onNodeWithTag("settings-reminder-later").performClick()
                onNodeWithTag("settings-reminder-later").performClick()
                onNodeWithText(":30").performClick()
                assertEquals(ReminderTime(21, 30), settings.reminderTime)
                onNodeWithTag("settings-reminder-hour").assertTextEquals("21")
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("19-settings-reminder.png")
                onNodeWithTag("settings-reminder-caption").performClick()
                onNodeWithTag("settings-reminder-picker").assertDoesNotExist()
            }
        }

    @Test
    fun firstRunComesBeforeHomeUntilStart() {
        val seen = System.clearProperty(FIRST_RUN_PROPERTY)
        try {
            runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
                setContent { App(history = NoHistory) }
                onNodeWithTag("nav-Settings").assertDoesNotExist()
                mainClock.advanceTimeBy(SETTLE_MILLIS)
                save("20-app-first-run.png")
                onNodeWithTag("first-start").performClick()
                onNodeWithTag("first-start").assertDoesNotExist()
                onNodeWithTag("nav-Settings").assertIsDisplayed()
            }
        } finally {
            seen?.let { System.setProperty(FIRST_RUN_PROPERTY, it) }
        }
    }

    @Test
    fun languageSwitchesTheWholeApp() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            val device = if (Locale.getDefault().language == "es") "Idioma" else "Language"
            setContent { App(history = NoHistory) }
            onNodeWithTag("nav-Settings").performClick()
            onNodeWithText("ES").performClick()
            // Still on Settings, now in Spanish: the strings and the tab survive the switch.
            onNodeWithTag("nav-Settings").assertTextEquals("Ajustes")
            onNodeWithText("Idioma").assertIsDisplayed()
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("19-app-settings-es.png")
            onNodeWithText("EN").performClick()
            onNodeWithTag("nav-Settings").assertTextEquals("Settings")
            onNodeWithText("Language").assertIsDisplayed()
            // Back to the device's language.
            onNodeWithText("System").performClick()
            onNodeWithText(device).assertIsDisplayed()
        }

    private fun inLanguage(
        tag: String,
        block: () -> Unit,
    ) {
        val default = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(default)
        }
    }

    @Test
    fun appSwitchesTabs() =
        runDesktopComposeUiTest(width = PHONE_WIDTH, height = PHONE_HEIGHT) {
            setContent { App(history = NoHistory) }
            onNodeWithTag("nav-Settings").performClick()
            onNodeWithTag("settings-character").performClick()
            onNodeWithTag("nav-Progress").performClick()
            onNodeWithTag("progress-streak").assertTextEquals("0")
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("21-app-progress-empty.png")
        }

    @Test
    fun examFailedByACritical() {
        phone("22-result-exam-critical.png") {
            val steps =
                List(8) {
                    StepScore(
                        "s$it",
                        100,
                        if (it ==
                            6
                        ) {
                            listOf(Deduction.CriticalError)
                        } else {
                            emptyList()
                        },
                    )
                }
            ResultScreen(
                "Exam · Crimp an RJ45 cable",
                Score(600, 800, passed = false, criticalErrors = 1, overTime = false, percent = 75, steps = steps),
                emptyList(),
                {},
                {},
                criticalNote =
                    CriticalNote(
                        7,
                        "Crimp it",
                        "You released at 54 % pressure: the pins were not pressed into the wires.",
                    ),
            )
        }
    }

    @Test
    fun classClose() =
        runDesktopComposeUiTest(width = 1440, height = 900) {
            setContent {
                KnackTheme {
                    ClassClosePanel(
                        classTitle = "Networks Lab",
                        procedureTitle = "Crimp an RJ45 cable (T568B)",
                        rows =
                            listOf(
                                ClassGradeRow("Sofía", "0", 0, "20/20"),
                                ClassGradeRow("Lucía", "1 · order", 0, "18/20"),
                                ClassGradeRow("Joaquín", "1 · order", 1, "17/20"),
                                ClassGradeRow("Mía", "2 · order", 0, "16/20"),
                                ClassGradeRow("Diego", "", 0, null, criticalStep = 7),
                            ),
                        glance = ClassGlance("15.8", "17/18", 1),
                        teachNext =
                            listOf(
                                TeachNote(
                                    "Swapped 3 and 6 · 7 students",
                                    "The green pair is split in T568B. Show it before step 4.",
                                ),
                                TeachNote(
                                    "Released the crimp early · 4 students",
                                    "Practice the squeeze before the exam.",
                                ),
                            ),
                        onExport = {},
                        onNewClass = {},
                    )
                }
            }
            mainClock.advanceTimeBy(SETTLE_MILLIS)
            save("23-class-close.png")
        }

    private fun ComposeUiTest.save(name: String) =
        ImageIO.write(onRoot().captureToImage().toAwtImage(), "png", File(captures, name))

    private companion object {
        const val PHONE_WIDTH = 420
        const val PHONE_HEIGHT = 900
        const val SETTLE_MILLIS = 1_500L
        const val FIRST_RUN_PROPERTY = "knack.settings.app.firstRunDone"
    }
}

/** A device where nothing was practiced yet, whatever the other tests saved. */
private object NoHistory : AttemptHistory {
    override val attempts = flowOf(emptyList<Attempt>())

    override suspend fun save(
        record: ResultRecord,
        at: LocalStamp,
    ) = Unit
}
