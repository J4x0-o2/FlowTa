package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AddDebtPaymentUseCaseTest {

    private val repository = mockk<DebtRepository>()
    private lateinit var addPayment: AddDebtPaymentUseCase

    @Before
    fun setUp() {
        coEvery { repository.addPayment(any(), any(), any(), any()) } returns Result.success(Unit)
        coEvery { repository.findById(any()) } returns null
        addPayment = AddDebtPaymentUseCase(repository, mockk(relaxed = true))
    }

    @Test
    fun delegatesWithTrimmedNote() = runTest {
        val result = addPayment("d", "a", 25.0, "  cuota  ")

        assertTrue(result.isSuccess)
        coVerify { repository.addPayment("d", "a", 25.0, "cuota") }
    }

    @Test
    fun blankNoteBecomesNull() = runTest {
        addPayment("d", "a", 25.0, "   ")

        coVerify { repository.addPayment("d", "a", 25.0, null) }
    }

    @Test
    fun rejectsNonPositiveOrNonFiniteAmount_withoutTouchingTheRepository() = runTest {
        listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { amount ->
            val error = addPayment("d", "a", amount).exceptionOrNull()
            assertTrue("amount $amount", error is DebtPaymentError.InvalidAmount)
        }
        coVerify(exactly = 0) { repository.addPayment(any(), any(), any(), any()) }
    }

    @Test
    fun propagatesRepositoryDomainErrors() = runTest {
        coEvery { repository.addPayment(any(), any(), any(), any()) } returns
            Result.failure(DebtPaymentError.ExceedsBalance(10.0))

        val error = addPayment("d", "a", 50.0).exceptionOrNull() as DebtPaymentError.ExceedsBalance

        assertEquals(10.0, error.remaining, 0.0)
    }
}
