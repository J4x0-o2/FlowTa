package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtListItem
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.usecase.ObserveDebtListUseCase
import io.mockk.every
import io.mockk.mockk
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DebtsViewModelTest {

    private val observe = mockk<ObserveDebtListUseCase>()
    private val clock = Clock.fixed(Instant.parse("2026-11-28T15:00:00Z"), ZoneId.of("America/Bogota"))

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun item(id: String, total: Double, balance: Double, paidOffAt: Long? = null, reminder: DebtReminder? = null) =
        DebtListItem(Debt(id, "Debt $id", "c", total, balance, null, reminder, paidOffAt, 1), 1)

    @Test
    fun startsLoadingUntilTheFirstEmission() = runTest {
        every { observe() } returns MutableSharedFlow()
        val vm = DebtsViewModel(observe, clock)
        assertTrue(vm.state.value.isLoading)
    }

    @Test
    fun splitsPendingFromSettledAndSummarizesPendingOnly() = runTest {
        every { observe() } returns flowOf(
            listOf(
                item("a", 4000.0, 2800.0, reminder = DebtReminder.Monthly(10, 540)),
                item("b", 500.0, 0.0, paidOffAt = 9)
            )
        )

        val state = DebtsViewModel(observe, clock).state.value

        assertFalse(state.isLoading)
        assertEquals(listOf("a"), state.pending.map { it.debt.id })
        assertEquals(listOf("b"), state.settled.map { it.debt.id })
        assertEquals(2800.0, state.summary.owed, 0.0)
        assertEquals(1, state.summary.pendingCount)
        assertEquals("Debt a", state.nextPayment?.debtName)
    }

    @Test
    fun emptyListHasNoNextPaymentAndAZeroSummary() = runTest {
        every { observe() } returns flowOf(emptyList())

        val state = DebtsViewModel(observe, clock).state.value

        assertFalse(state.isLoading)
        assertTrue(state.pending.isEmpty() && state.settled.isEmpty())
        assertNull(state.nextPayment)
        assertEquals(0, state.summary.pendingCount)
        assertNotNull(state.summary)
    }
}
