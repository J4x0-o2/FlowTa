package com.j4x.flowta.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.accounts.domain.model.AccountType
import com.j4x.flowta.feature.accounts.domain.usecase.GetAccountsUseCase
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalDetailViewModelTest {

    private val repository = mockk<GoalRepository>()
    private val getAccounts = mockk<GetAccountsUseCase>()

    private val goal = Goal("g", "Viaje", 1_500_000.0, 600_000.0, null, 1)
    private val account = Account("acc", "Nequi", AccountType.DIGITAL_WALLET, 1_000_000.0, null, null, 1)
    private val movement = GoalMovement("m", "g", "Viaje", "acc", "Nequi", 600_000.0, null, 5)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.getById("g") } returns flowOf(goal)
        every { repository.getMovements("g") } returns flowOf(listOf(movement))
        every { getAccounts() } returns flowOf(listOf(account))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = GoalDetailViewModel(SavedStateHandle(mapOf("goalId" to "g")), repository, getAccounts)

    @Test
    fun loadsGoalMovementsAndAccounts() {
        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(goal, state.goal)
        assertEquals(listOf(movement), state.movements)
        assertEquals(listOf(account), state.accounts)
    }

    @Test
    fun staysLoadingUntilTheGoalArrives() {
        every { repository.getById("g") } returns MutableSharedFlow()

        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun missingGoalStopsLoadingWithNoGoal() {
        every { repository.getById("g") } returns flowOf(null)

        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertNull(state.goal)
    }

    @Test
    fun contributeSuccessEmitsMoveSaved() = runTest {
        coEvery { repository.contribute("g", "acc", 150_000.0, "nota") } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Contribute("acc", 150_000.0, "nota"))
            assertEquals(GoalDetailEffect.MoveSaved(withdrawal = false), awaitItem())
        }
        coVerify(exactly = 1) { repository.contribute("g", "acc", 150_000.0, "nota") }
    }

    @Test
    fun contributeFailureShowsTheRepositoryMessage() = runTest {
        coEvery { repository.contribute("g", "acc", 9e9, null) } returns Result.failure(IllegalStateException("Saldo insuficiente en Nequi"))
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Contribute("acc", 9e9, null))
            assertEquals(GoalDetailEffect.ShowError("Saldo insuficiente en Nequi"), awaitItem())
        }
    }

    @Test
    fun withdrawSuccessEmitsMoveSaved() = runTest {
        coEvery { repository.withdraw("g", "acc", 100_000.0, null) } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Withdraw("acc", 100_000.0, null))
            assertEquals(GoalDetailEffect.MoveSaved(withdrawal = true), awaitItem())
        }
    }

    @Test
    fun withdrawFailureShowsTheRepositoryMessage() = runTest {
        coEvery { repository.withdraw("g", "acc", 9e9, null) } returns Result.failure(IllegalStateException("La meta no tiene ese monto guardado"))
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Withdraw("acc", 9e9, null))
            assertEquals(GoalDetailEffect.ShowError("La meta no tiene ese monto guardado"), awaitItem())
        }
    }

    @Test
    fun failureWithoutMessageFallsBackToAGenericOne() = runTest {
        coEvery { repository.contribute(any(), any(), any(), any()) } returns Result.failure(RuntimeException())
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Contribute("acc", 1.0, null))
            assertEquals(GoalDetailEffect.ShowError("No se pudo guardar el movimiento"), awaitItem())
        }
    }

    @Test
    fun deleteWithMoneyRefundsToTheChosenAccount() = runTest {
        coEvery { repository.delete("g", "acc") } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete("acc"))
            assertEquals(GoalDetailEffect.Deleted, awaitItem())
        }
        coVerify(exactly = 1) { repository.delete("g", "acc") }
    }

    @Test
    fun deleteWithMoneyAndNoAccountIsRefusedWithoutTouchingTheRepository() = runTest {
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete(null))
            assertEquals(GoalDetailEffect.ShowError("Elige la cuenta que recibe el dinero de la meta"), awaitItem())
        }
        coVerify(exactly = 0) { repository.delete(any(), any()) }
        assertFalse(vm.state.value.isDeleting)
    }

    @Test
    fun deleteOfAnEmptyGoalNeedsNoAccount() = runTest {
        every { repository.getById("g") } returns flowOf(goal.copy(currentAmount = 0.0))
        coEvery { repository.delete("g", null) } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete(null))
            assertEquals(GoalDetailEffect.Deleted, awaitItem())
        }
    }

    @Test
    fun deleteOfAnEmptyGoalIgnoresAnyChosenAccount() = runTest {
        every { repository.getById("g") } returns flowOf(goal.copy(currentAmount = 0.0))
        coEvery { repository.delete("g", null) } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete("acc"))
            assertEquals(GoalDetailEffect.Deleted, awaitItem())
        }
        coVerify { repository.delete("g", null) }
    }

    @Test
    fun deleteFailureShowsTheMessageAndStopsDeleting() = runTest {
        coEvery { repository.delete("g", "acc") } returns Result.failure(IllegalStateException("boom"))
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete("acc"))
            assertEquals(GoalDetailEffect.ShowError("boom"), awaitItem())
        }
        assertFalse(vm.state.value.isDeleting)
    }

    @Test
    fun deleteMarksTheScreenAsDeletingBeforeTheGoalVanishes() = runTest {
        coEvery { repository.delete("g", "acc") } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(GoalDetailIntent.Delete("acc"))
            awaitItem()
        }
        assertTrue(vm.state.value.isDeleting)
    }
}
