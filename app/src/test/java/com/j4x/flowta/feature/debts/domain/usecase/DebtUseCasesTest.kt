package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DebtUseCasesTest {

    private val repository = mockk<DebtRepository>()
    private val clock = Clock.fixed(Instant.parse("2026-11-28T15:00:00Z"), ZoneId.of("America/Bogota"))
    private lateinit var create: CreateDebtUseCase

    @Before
    fun setUp() {
        coEvery { repository.create(any(), any(), any(), any(), any()) } answers {
            Result.success(Debt("d", arg(0), arg(1), arg(2), arg(2), arg(3), arg(4), null, 1))
        }
        create = CreateDebtUseCase(repository, mockk<DebtReminderScheduler>(relaxed = true), clock)
    }

    @Test
    fun create_trimsTextAndDelegates() = runTest {
        val result = create("  Car  ", " Bank ", 500.0, 7L, null)

        assertTrue(result.isSuccess)
        coVerify { repository.create("Car", "Bank", 500.0, 7L, null) }
    }

    @Test
    fun create_rejectsBlankName() = runTest {
        assertTrue(create("  ", "Bank", 10.0, null, null).isFailure)
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any(), any()) }
    }

    @Test
    fun create_rejectsBlankCreditor() = runTest {
        assertTrue(create("Car", "", 10.0, null, null).isFailure)
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any(), any()) }
    }

    @Test
    fun create_rejectsNonPositiveOrNonFiniteTotal() = runTest {
        assertTrue(create("Car", "Bank", 0.0, null, null).isFailure)
        assertTrue(create("Car", "Bank", -5.0, null, null).isFailure)
        assertTrue(create("Car", "Bank", Double.NaN, null, null).isFailure)
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any(), any()) }
    }

    @Test
    fun create_rejectsInconsistentReminders() = runTest {
        val bad = listOf(
            DebtReminder.Weekly(0, 60), DebtReminder.Weekly(8, 60),
            DebtReminder.Monthly(0, 60), DebtReminder.Monthly(32, 60),
            DebtReminder.Weekly(1, -1), DebtReminder.Monthly(1, 1440),
            DebtReminder.Once(1L, 1440)
        )
        bad.forEach { assertTrue("$it", create("Car", "Bank", 10.0, null, it).isFailure) }
        coVerify(exactly = 0) { repository.create(any(), any(), any(), any(), any()) }
    }

    @Test
    fun create_acceptsValidReminders() = runTest {
        assertTrue(create("Car", "Bank", 10.0, null, DebtReminder.Weekly(7, 0)).isSuccess)
        assertTrue(create("Car", "Bank", 10.0, null, DebtReminder.Monthly(31, 1439)).isSuccess)
        assertTrue(create("Car", "Bank", 10.0, null, DebtReminder.Once(4_000_000_000_000L, 600)).isSuccess)
    }

    @Test
    fun observeDebts_streamsRepositoryList() = runTest {
        val debt = Debt("d", "Car", "Bank", 10.0, 10.0, null, null, null, 1)
        every { repository.observeAll() } returns flowOf(listOf(debt))

        assertEquals(listOf(debt), ObserveDebtsUseCase(repository)().first())
    }

    @Test
    fun observeDetail_combinesDebtAndPayments() = runTest {
        val debt = Debt("d", "Car", "Bank", 10.0, 5.0, null, null, null, 1)
        val payment = DebtPayment("p", 5.0, null, null, 2, "Cash")
        every { repository.observeById("d") } returns flowOf(debt)
        every { repository.observePayments("d") } returns flowOf(listOf(payment))

        val detail = ObserveDebtDetailUseCase(repository)("d").first()

        assertEquals(debt, detail?.debt)
        assertEquals(listOf(payment), detail?.payments)
    }

    @Test
    fun observeDetail_emitsNullWhenDebtMissing() = runTest {
        every { repository.observeById("x") } returns flowOf(null)
        every { repository.observePayments("x") } returns flowOf(emptyList())

        assertNull(ObserveDebtDetailUseCase(repository)("x").first())
    }

    @Test
    fun delete_delegatesToRepository() = runTest {
        coEvery { repository.delete("d") } returns Result.success(Unit)

        assertTrue(DeleteDebtUseCase(repository, mockk(relaxed = true))("d").isSuccess)
        coVerify { repository.delete("d") }
    }
}
