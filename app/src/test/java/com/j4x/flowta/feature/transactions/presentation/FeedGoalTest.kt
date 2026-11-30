package com.j4x.flowta.feature.transactions.presentation

import com.j4x.flowta.feature.accounts.domain.usecase.GetTotalCapitalUseCase
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.usecase.ObserveAllGoalMovementsUseCase
import com.j4x.flowta.feature.transactions.domain.model.Transaction
import com.j4x.flowta.feature.transactions.domain.usecase.GetAllTransactionsUseCase
import com.j4x.flowta.feature.transfers.domain.usecase.GetAllTransfersUseCase
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FeedGoalTest {

    private fun move(id: String, amount: Double, account: String, at: Long) = GoalMovement(
        id = id, goalId = "g", goalName = "Viaje", accountId = "a_$account", accountName = account,
        amount = amount, note = null, createdAt = at
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun deposit_isAGoalFlowWithAccountToGoalLabel() {
        val item = FeedItem.GoalMove(move("m1", 300.0, "Nequi", 1))
        assertEquals("GOAL", item.flowType)
        assertEquals(300.0, item.amount, 0.0)
        assertEquals("Nequi → Meta: Viaje", item.categoryLabel)
        assertEquals("goal_m1", item.id)
    }

    @Test
    fun withdrawal_showsPositiveAmountAndGoalToAccountLabel() {
        val item = FeedItem.GoalMove(move("m2", -100.0, "Efectivo", 1))
        assertEquals(100.0, item.amount, 0.0)
        assertEquals("Meta: Viaje → Efectivo", item.categoryLabel)
    }

    @Test
    fun consecutiveGoalDepositsGroupTogether() {
        val entries = groupFeed(listOf(
            FeedItem.GoalMove(move("m2", 200.0, "Efectivo", 2)),
            FeedItem.GoalMove(move("m1", 300.0, "Nequi", 1))
        ))
        val group = entries.single() as FeedEntry.Group
        assertEquals("GOAL", group.flowType)
        assertEquals(500.0, group.total, 0.0)
    }

    @Test
    fun withdrawalBreaksADepositStreak_soTotalsNeverMixDirections() {
        val entries = groupFeed(listOf(
            FeedItem.GoalMove(move("m3", -100.0, "Efectivo", 3)),
            FeedItem.GoalMove(move("m2", 200.0, "Nequi", 2)),
            FeedItem.GoalMove(move("m1", 300.0, "Nequi", 1))
        ))
        assertEquals(2, entries.size)
        assertEquals(100.0, ((entries[0] as FeedEntry.Single).item).amount, 0.0)
        assertEquals(500.0, (entries[1] as FeedEntry.Group).total, 0.0)
    }

    @Test
    fun consecutiveGoalWithdrawalsGroupTogether() {
        val entries = groupFeed(listOf(
            FeedItem.GoalMove(move("m2", -50.0, "Efectivo", 2)),
            FeedItem.GoalMove(move("m1", -70.0, "Nequi", 1))
        ))
        assertEquals(120.0, (entries.single() as FeedEntry.Group).total, 0.0)
    }

    @Test
    fun viewModel_mergesGoalMovementsIntoFeedNewestFirst() {
        val tx = Transaction(
            id = "t1", amount = 50.0, flowType = "EXPENSE", note = null, createdAt = 2,
            accountId = "a", accountName = "Cash", transactionTypeId = "x", typeName = "Mercado",
            typeCategory = "EXPENSE", sourceTypeId = null, sourceTypeName = null
        )
        val txs = mockk<GetAllTransactionsUseCase> { every { this@mockk() } returns flowOf(listOf(tx)) }
        val xfers = mockk<GetAllTransfersUseCase> { every { this@mockk() } returns flowOf(emptyList()) }
        val capital = mockk<GetTotalCapitalUseCase> { every { this@mockk() } returns flowOf(0.0) }
        val goals = mockk<ObserveAllGoalMovementsUseCase> {
            every { this@mockk() } returns flowOf(listOf(move("m3", 10.0, "Nequi", 3), move("m1", 5.0, "Nequi", 1)))
        }

        val vm = TransactionViewModel(txs, xfers, capital, goals)

        assertEquals(listOf("goal_m3", "t1", "goal_m1"), vm.state.value.feed.map { it.id })
    }
}
