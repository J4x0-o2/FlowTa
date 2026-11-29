package com.j4x.flowta.feature.debts.presentation

import app.cash.turbine.test
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.usecase.CreateDebtUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NewDebtViewModelTest {

    private val create = mockk<CreateDebtUseCase>()
    private val zone = ZoneId.of("America/Bogota")
    private val now = Instant.parse("2026-11-28T15:00:00Z")

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun filled(vm: NewDebtViewModel) {
        vm.onIntent(NewDebtIntent.NameChanged("Moto"))
        vm.onIntent(NewDebtIntent.CreditorChanged("Banco"))
        vm.onIntent(NewDebtIntent.AmountChanged("4000000", 4_000_000.0))
    }

    @Test
    fun canSave_needsNameCreditorAndPositiveAmount() {
        val ok = NewDebtState(name = "Moto", creditor = "Banco", amount = 10.0)
        assertTrue(ok.canSave(zone, now))
        assertFalse(ok.copy(name = "  ").canSave(zone, now))
        assertFalse(ok.copy(creditor = "").canSave(zone, now))
        assertFalse(ok.copy(amount = null).canSave(zone, now))
        assertFalse(ok.copy(amount = 0.0).canSave(zone, now))
        assertFalse(ok.copy(isSaving = true).canSave(zone, now))
    }

    @Test
    fun canSave_withReminderNeedsAValidOne() {
        val base = NewDebtState(name = "Moto", creditor = "Banco", amount = 10.0, reminderEnabled = true)
        assertFalse(base.canSave(zone, now)) // monthly day missing
        assertTrue(base.copy(reminder = ReminderForm(ReminderKind.MONTHLY, "10")).canSave(zone, now))
        // a disabled reminder is ignored even when incomplete
        assertTrue(base.copy(reminderEnabled = false).canSave(zone, now))
    }

    @Test
    fun intents_updateTheForm() = runTest {
        val vm = NewDebtViewModel(create)
        filled(vm)
        vm.onIntent(NewDebtIntent.DeadlineChanged(123L))
        vm.onIntent(NewDebtIntent.ReminderToggled(true))
        vm.onIntent(NewDebtIntent.ReminderChanged(ReminderForm(ReminderKind.WEEKLY, dayOfWeek = 3)))

        val s = vm.state.value
        assertEquals("Moto", s.name)
        assertEquals("Banco", s.creditor)
        assertEquals("4000000", s.amountText)
        assertEquals(4_000_000.0, s.amount!!, 0.0)
        assertEquals(123L, s.deadlineMillis)
        assertTrue(s.reminderEnabled)
        assertEquals(ReminderKind.WEEKLY, s.reminder.kind)
    }

    @Test
    fun save_withoutReminderCreatesTheDebtAndEmitsSaved() = runTest {
        coEvery { create("Moto", "Banco", 4_000_000.0, 123L, null) } returns Result.success(Unit)
        val vm = NewDebtViewModel(create)
        filled(vm)
        vm.onIntent(NewDebtIntent.DeadlineChanged(123L))

        vm.effects.test {
            vm.onIntent(NewDebtIntent.Save(notificationsBlocked = true))
            assertEquals(NewDebtEffect.Saved(remindersBlocked = false), awaitItem())
        }
    }

    @Test
    fun save_withReminderPassesItAndReportsBlockedNotifications() = runTest {
        coEvery { create("Moto", "Banco", 4_000_000.0, null, DebtReminder.Monthly(10, 540)) } returns Result.success(Unit)
        val vm = NewDebtViewModel(create)
        filled(vm)
        vm.onIntent(NewDebtIntent.ReminderToggled(true))
        vm.onIntent(NewDebtIntent.ReminderChanged(ReminderForm(ReminderKind.MONTHLY, "10")))

        vm.effects.test {
            vm.onIntent(NewDebtIntent.Save(notificationsBlocked = true))
            assertEquals(NewDebtEffect.Saved(remindersBlocked = true), awaitItem())
        }
    }

    @Test
    fun save_failureShowsTheTranslatedErrorAndAllowsRetry() = runTest {
        coEvery { create(any(), any(), any(), any(), any()) } returns
            Result.failure(IllegalArgumentException("Reminder must be in the future"))
        val vm = NewDebtViewModel(create)
        filled(vm)

        vm.effects.test {
            vm.onIntent(NewDebtIntent.Save(notificationsBlocked = false))
            assertEquals(NewDebtEffect.ShowError("El recordatorio debe ser en el futuro"), awaitItem())
        }
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun save_withIncompleteReminderNeverCallsTheUseCase() = runTest {
        val vm = NewDebtViewModel(create)
        filled(vm)
        vm.onIntent(NewDebtIntent.ReminderToggled(true)) // monthly with no day

        vm.effects.test {
            vm.onIntent(NewDebtIntent.Save(notificationsBlocked = false))
            assertEquals(NewDebtEffect.ShowError("Revisa los datos del recordatorio"), awaitItem())
        }
        coVerify(exactly = 0) { create(any(), any(), any(), any(), any()) }
    }

    @Test
    fun save_withMissingAmountIsIgnored() = runTest {
        val vm = NewDebtViewModel(create)
        vm.onIntent(NewDebtIntent.NameChanged("Moto"))
        vm.onIntent(NewDebtIntent.CreditorChanged("Banco"))

        vm.onIntent(NewDebtIntent.Save(notificationsBlocked = false))

        coVerify(exactly = 0) { create(any(), any(), any(), any(), any()) }
    }
}
