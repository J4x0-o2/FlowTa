package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Validation and scheduling hooks of the debt use cases, with a fake scheduler. */
class DebtReminderUseCasesTest {

    private val zone = ZoneId.of("America/Bogota")
    private val now = Instant.parse("2026-11-28T15:00:00Z") // 10:00 in Bogota
    private val clock = Clock.fixed(now, zone)

    private val repository = mockk<DebtRepository>()
    private val scheduler = mockk<DebtReminderScheduler>(relaxed = true)

    private fun dateMillis(date: String) = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli()
    private fun debt(reminder: DebtReminder? = null, balance: Double = 100.0, paidOffAt: Long? = null) =
        Debt("d", "Car", "Bank", 100.0, balance, null, reminder, paidOffAt, 1)

    private val futureOnce get() = DebtReminder.Once(dateMillis("2026-12-10"), 540)
    private val pastOnce get() = DebtReminder.Once(dateMillis("2026-11-27"), 540)

    @Before
    fun setUp() {
        coEvery { repository.create(any(), any(), any(), any(), any()) } answers {
            Result.success(debt(arg(4)))
        }
    }

    // --- Create

    private fun create() = CreateDebtUseCase(repository, scheduler, clock)

    @Test
    fun create_withReminder_schedulesTheCreatedDebt() = runTest {
        val reminder = DebtReminder.Weekly(3, 540)

        assertTrue(create()("Car", "Bank", 100.0, null, reminder).isSuccess)

        verify { scheduler.schedule(debt(reminder)) }
    }

    @Test
    fun create_withoutReminder_doesNotSchedule() = runTest {
        assertTrue(create()("Car", "Bank", 100.0, null, null).isSuccess)

        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun create_rejectsAOnceReminderThatIsNotInTheFuture() = runTest {
        val result = create()("Car", "Bank", 100.0, null, pastOnce)

        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any(), any()) }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun create_rejectsAOnceReminderEarlierToday() = runTest {
        val earlierToday = DebtReminder.Once(dateMillis("2026-11-28"), 9 * 60) // 09:00 < 10:00 now

        assertTrue(create()("Car", "Bank", 100.0, null, earlierToday).isFailure)
    }

    @Test
    fun create_acceptsAOnceReminderLaterToday() = runTest {
        val laterToday = DebtReminder.Once(dateMillis("2026-11-28"), 11 * 60)

        assertTrue(create()("Car", "Bank", 100.0, null, laterToday).isSuccess)
    }

    @Test
    fun create_failureFromTheRepository_doesNotSchedule() = runTest {
        coEvery { repository.create(any(), any(), any(), any(), any()) } returns
            Result.failure(IllegalStateException("db"))

        assertTrue(create()("Car", "Bank", 100.0, null, futureOnce).isFailure)
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    // --- Update reminder

    private fun update() = UpdateDebtReminderUseCase(repository, scheduler, clock)

    @Test
    fun update_withReminder_persistsAndSchedules() = runTest {
        val reminder = DebtReminder.Monthly(31, 600)
        coEvery { repository.updateReminder("d", reminder) } returns Result.success(debt(reminder))

        assertTrue(update()("d", reminder).isSuccess)

        coVerify { repository.updateReminder("d", reminder) }
        verify { scheduler.schedule(debt(reminder)) }
    }

    @Test
    fun update_withNull_turnsTheReminderOffAndCancels() = runTest {
        coEvery { repository.updateReminder("d", null) } returns Result.success(debt(null))

        assertTrue(update()("d", null).isSuccess)

        coVerify { repository.updateReminder("d", null) }
        verify { scheduler.cancel("d") }
        verify(exactly = 0) { scheduler.schedule(any()) }
    }

    @Test
    fun update_rejectsAPastOnceReminder_withoutTouchingRepositoryOrScheduler() = runTest {
        assertTrue(update()("d", pastOnce).exceptionOrNull() is IllegalArgumentException)

        coVerify(exactly = 0) { repository.updateReminder(any(), any()) }
        verify(exactly = 0) { scheduler.schedule(any()) }
        verify(exactly = 0) { scheduler.cancel(any()) }
    }

    @Test
    fun update_rejectsInconsistentReminders() = runTest {
        listOf(DebtReminder.Weekly(8, 60), DebtReminder.Monthly(0, 60), DebtReminder.Weekly(1, 1440)).forEach {
            assertTrue("$it", update()("d", it).isFailure)
        }
        coVerify(exactly = 0) { repository.updateReminder(any(), any()) }
    }

    @Test
    fun update_repositoryFailure_isPropagated_andNothingIsScheduled() = runTest {
        coEvery { repository.updateReminder("d", any()) } returns Result.failure(DebtPaymentError.DebtNotFound)

        val result = update()("d", futureOnce)

        assertTrue(result.exceptionOrNull() is DebtPaymentError.DebtNotFound)
        verify(exactly = 0) { scheduler.schedule(any()) }
        verify(exactly = 0) { scheduler.cancel(any()) }
    }

    // --- Delete

    @Test
    fun delete_success_cancelsTheReminder() = runTest {
        coEvery { repository.delete("d") } returns Result.success(Unit)

        assertTrue(DeleteDebtUseCase(repository, scheduler)("d").isSuccess)

        verify { scheduler.cancel("d") }
    }

    @Test
    fun delete_failure_keepsTheReminder() = runTest {
        coEvery { repository.delete("d") } returns Result.failure(IllegalStateException("db"))

        assertTrue(DeleteDebtUseCase(repository, scheduler)("d").isFailure)

        verify(exactly = 0) { scheduler.cancel(any()) }
    }

    // --- Payment

    private fun pay() = AddDebtPaymentUseCase(repository, scheduler)

    @Test
    fun payment_thatPaysOffTheDebt_cancelsTheReminder() = runTest {
        coEvery { repository.addPayment("d", "a", 100.0, null) } returns Result.success(Unit)
        coEvery { repository.findById("d") } returns debt(DebtReminder.Weekly(1, 60), balance = 0.0, paidOffAt = 9)

        assertTrue(pay()("d", "a", 100.0).isSuccess)

        verify { scheduler.cancel("d") }
    }

    @Test
    fun payment_thatLeavesBalance_keepsTheReminder() = runTest {
        coEvery { repository.addPayment("d", "a", 40.0, null) } returns Result.success(Unit)
        coEvery { repository.findById("d") } returns debt(DebtReminder.Weekly(1, 60), balance = 60.0)

        assertTrue(pay()("d", "a", 40.0).isSuccess)

        verify(exactly = 0) { scheduler.cancel(any()) }
    }

    @Test
    fun payment_failure_neverTouchesTheScheduler() = runTest {
        coEvery { repository.addPayment(any(), any(), any(), any()) } returns
            Result.failure(DebtPaymentError.ExceedsBalance(10.0))

        assertTrue(pay()("d", "a", 40.0).isFailure)

        verify(exactly = 0) { scheduler.cancel(any()) }
        coVerify(exactly = 0) { repository.findById(any()) }
    }

    @Test
    fun payment_succeedsEvenIfTheDebtCannotBeReReadAfterwards() = runTest {
        coEvery { repository.addPayment("d", "a", 40.0, null) } returns Result.success(Unit)
        coEvery { repository.findById("d") } returns null

        assertEquals(Result.success(Unit), pay()("d", "a", 40.0))
    }
}
