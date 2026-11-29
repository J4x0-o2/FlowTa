package com.j4x.flowta.feature.debts.data.work

import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.core.presentation.format.Formatters
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderNotifier
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DebtReminderProcessorTest {

    private val repository = mockk<DebtRepository>()
    private val settings = mockk<SettingsRepository>()
    private val notifier = mockk<DebtReminderNotifier>(relaxed = true)
    private val scheduler = mockk<DebtReminderScheduler>(relaxed = true)
    private lateinit var processor: DebtReminderProcessor

    private fun debt(
        reminder: DebtReminder? = DebtReminder.Weekly(1, 540),
        balance: Double = 1500.0,
        paidOffAt: Long? = null
    ) = Debt("d", "Car", "Bank", 5000.0, balance, null, reminder, paidOffAt, 1)

    @Before
    fun setUp() {
        every { settings.getPreferences() } returns flowOf(UserPreferences(currencyCode = "COP"))
        processor = DebtReminderProcessor(repository, settings, notifier, scheduler)
    }

    @Test
    fun openDebtWithReminder_notifiesThenSchedulesTheNextOccurrence() = runTest {
        val debt = debt()
        coEvery { repository.findById("d") } returns debt

        processor.process("d")

        verifyOrder {
            notifier.notify("d", "Recordatorio de pago", "Car · te quedan \$1,500 COP")
            scheduler.schedule(debt)
        }
    }

    @Test
    fun missingDebt_doesNothing() = runTest {
        coEvery { repository.findById("d") } returns null

        processor.process("d")

        verify(exactly = 0) { notifier.notify(any(), any(), any()) }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun paidOffDebt_doesNothing() = runTest {
        coEvery { repository.findById("d") } returns debt(balance = 0.0, paidOffAt = 5)

        processor.process("d")

        verify(exactly = 0) { notifier.notify(any(), any(), any()) }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun debtWithoutReminder_doesNothing() = runTest {
        coEvery { repository.findById("d") } returns debt(reminder = null)

        processor.process("d")

        verify(exactly = 0) { notifier.notify(any(), any(), any()) }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun onceReminder_isNotifiedAndTheSchedulerIsAskedToSettleIt() = runTest {
        // The scheduler (not the worker) knows a Once reminder has no next occurrence and cancels.
        val debt = debt(reminder = DebtReminder.Once(1L, 60))
        coEvery { repository.findById("d") } returns debt

        processor.process("d")

        verify { notifier.notify("d", any(), any()) }
        verify { scheduler.schedule(debt) }
    }

    @Test
    fun aFailingNotifier_stillSchedulesTheNextOccurrence() = runTest {
        val debt = debt()
        coEvery { repository.findById("d") } returns debt
        every { notifier.notify(any(), any(), any()) } throws IllegalStateException("boom")

        processor.process("d")

        verify { scheduler.schedule(debt) }
    }

    @Test
    fun unknownCurrencyCode_fallsBackToCop() = runTest {
        every { settings.getPreferences() } returns flowOf(UserPreferences(currencyCode = "XXX"))
        coEvery { repository.findById("d") } returns debt()

        processor.process("d")

        verify { notifier.notify("d", any(), "Car · te quedan \$1,500 COP") }
    }

    // --- message

    @Test
    fun message_formatsBalanceWithTheAppFormatters() {
        val debt = debt(balance = 1234567.0)

        assertEquals("Car · te quedan \$1,234,567 COP", DebtReminderMessage.text(debt, CurrencyCode.COP))
        // Non-COP amounts use the device locale's decimal separator (existing Formatters behavior).
        val eur = Formatters.amount(1234567.0, CurrencyCode.EUR)
        val usd = Formatters.amount(1234567.0, CurrencyCode.USD)
        assertEquals("Car · te quedan €$eur EUR", DebtReminderMessage.text(debt, CurrencyCode.EUR))
        assertEquals("Car · te quedan \$$usd USD", DebtReminderMessage.text(debt, CurrencyCode.USD))
    }
}
