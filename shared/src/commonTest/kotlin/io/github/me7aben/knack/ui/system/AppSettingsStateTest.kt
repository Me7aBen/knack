package io.github.me7aben.knack.ui.system

import io.github.me7aben.knack.ui.feedback.MemorySettingsStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** A scheduler whose user answers the permission question with [grant], once [answer] is called. */
private class FakeScheduler(
    private val grant: Boolean,
) : ReminderScheduler {
    var asked = 0
    private var waiting: ((Boolean) -> Unit)? = null

    override fun requestPermission(onResult: (granted: Boolean) -> Unit) {
        asked++
        waiting = onResult
    }

    fun answer() = waiting?.invoke(grant)

    override fun schedule(
        time: ReminderTime,
        note: ReminderNote,
    ) = Unit

    override fun cancel() = Unit
}

class AppSettingsStateTest {
    @Test
    fun deniedNotificationsTurnTheReminderBackOff() {
        val store = MemorySettingsStore()
        val scheduler = FakeScheduler(grant = false)
        val state = AppSettingsState(StoredSettings(store), scheduler)

        state.change(state.settings.copy(reminder = true))
        assertTrue(state.settings.reminder, "the switch moves at once, before the answer")

        scheduler.answer()

        assertFalse(state.settings.reminder)
        assertTrue(state.notificationsBlocked)
        assertFalse(StoredSettings(store).load().reminder, "the next launch starts with it off")
    }

    @Test
    fun allowedNotificationsKeepTheReminderOn() {
        val store = MemorySettingsStore()
        val scheduler = FakeScheduler(grant = true)
        val state = AppSettingsState(StoredSettings(store), scheduler)

        state.change(state.settings.copy(reminder = true))
        scheduler.answer()

        assertTrue(state.settings.reminder)
        assertFalse(state.notificationsBlocked)
        assertTrue(StoredSettings(store).load().reminder)
    }

    @Test
    fun permissionIsAskedOnlyWhenTheReminderIsTurnedOn() {
        val scheduler = FakeScheduler(grant = true)
        val state = AppSettingsState(StoredSettings(MemorySettingsStore()), scheduler)

        state.change(state.settings.copy(vibration = false))
        state.change(state.settings.copy(reminder = true))
        state.change(state.settings.copy(reminderTime = ReminderTime(8, 0)))

        assertEquals(1, scheduler.asked)
    }

    @Test
    fun turningItOnAgainClearsTheNotice() {
        val scheduler = FakeScheduler(grant = false)
        val state = AppSettingsState(StoredSettings(MemorySettingsStore()), scheduler)
        state.change(state.settings.copy(reminder = true))
        scheduler.answer()

        state.change(state.settings.copy(reminder = true))

        assertFalse(state.notificationsBlocked, "the notice goes while the system is asked again")
    }

    @Test
    fun aLateDenialAfterTurningItOffChangesNothing() {
        val scheduler = FakeScheduler(grant = false)
        val state = AppSettingsState(StoredSettings(MemorySettingsStore()), scheduler)
        state.change(state.settings.copy(reminder = true))
        state.change(state.settings.copy(reminder = false))

        scheduler.answer()

        assertFalse(state.notificationsBlocked)
    }
}
