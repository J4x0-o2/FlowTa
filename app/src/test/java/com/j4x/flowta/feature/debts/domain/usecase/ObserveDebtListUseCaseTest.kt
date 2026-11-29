package com.j4x.flowta.feature.debts.domain.usecase

import app.cash.turbine.test
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtListItem
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveDebtListUseCaseTest {

    private val repository = mockk<DebtRepository>()
    private val useCase = ObserveDebtListUseCase(repository)

    private fun debt(id: String) = Debt(id, "n$id", "c", 100.0, 100.0, null, null, null, 1)
    private fun payment(id: String) = DebtPayment(id, 10.0, null, null, 1, "Cash")

    @Test
    fun emitsEachDebtWithItsPaymentCount() = runTest {
        every { repository.observeAll() } returns flowOf(listOf(debt("a"), debt("b")))
        every { repository.observePayments("a") } returns flowOf(listOf(payment("p1"), payment("p2")))
        every { repository.observePayments("b") } returns flowOf(emptyList())

        useCase().test {
            assertEquals(listOf(DebtListItem(debt("a"), 2), DebtListItem(debt("b"), 0)), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun emptyDebtListEmitsAnEmptyList() = runTest {
        every { repository.observeAll() } returns flowOf(emptyList())

        useCase().test {
            assertEquals(emptyList<DebtListItem>(), awaitItem())
            awaitComplete()
        }
    }
}
