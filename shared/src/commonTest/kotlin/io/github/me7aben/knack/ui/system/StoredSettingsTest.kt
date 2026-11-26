package io.github.me7aben.knack.ui.system

import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.feedback.MemorySettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StoredSettingsTest {
    @Test
    fun aFreshInstallHasTheDefaults() {
        assertEquals(AppSettings(), StoredSettings(MemorySettingsStore()).load())
    }

    @Test
    fun everySettingIsReadBackOnTheNextLaunch() {
        val store = MemorySettingsStore()
        val changed =
            AppSettings(
                language = AppLanguage.Spanish,
                vibration = false,
                reminder = true,
                reminderTime = ReminderTime(7, 45),
                showCharacter = false,
                gradeScale = GradeScale.Twenty,
            )

        StoredSettings(store).save(changed)

        assertEquals(changed, StoredSettings(store).load())
    }

    @Test
    fun theLanguageFollowsTheDeviceUntilChosen() {
        assertEquals(AppLanguage.System, StoredSettings(MemorySettingsStore()).load().language)
        assertEquals(null, AppLanguage.System.tag)
    }

    @Test
    fun unknownOrBrokenValuesFallBackToTheDefaults() {
        val store =
            MemorySettingsStore(
                mapOf(
                    StoredSettings.LANGUAGE_KEY to "Klingon",
                    StoredSettings.GRADE_SCALE_KEY to "Stars",
                    StoredSettings.REMINDER_TIME_KEY to "5000",
                    StoredSettings.VIBRATION_KEY to "maybe",
                ),
            )

        assertEquals(AppSettings(), StoredSettings(store).load())
    }

    @Test
    fun theFirstRunIsShownUntilStartIsTapped() {
        val store = MemorySettingsStore()
        assertFalse(StoredSettings(store).firstRunDone)

        StoredSettings(store).firstRunDone = true

        assertTrue(StoredSettings(store).firstRunDone, "a new launch skips the first-run screen")
    }

    @Test
    fun soundIsNotPartOfTheseSettings() {
        val store = MemorySettingsStore()
        StoredSettings(store).save(AppSettings(sound = false))
        assertTrue(StoredSettings(store).load().sound, "sound lives in the feedback layer's own setting")
    }
}
