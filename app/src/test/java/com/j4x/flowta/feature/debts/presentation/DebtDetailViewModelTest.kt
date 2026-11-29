package com.j4x.flowta.feature.debts.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.accounts.domain.model.AccountType
import com.j4x.flowta.feature.accounts.domain.usecase.GetAccountsUseCase
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtDetail
import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.usecase.AddDebtPaymentUseCase
import com.j4x.flowta.feature.debts.domain.usecase.DeleteDebtUseCase
import com.j4x.flowta.feature.debts.domain.usecase.ObserveDebtDetailUseCase
import com.j4x.flowta.feature.debts.domain.usecase.UpdateDebtReminderUseCase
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DebtDetailViewModelTest {

    private val observeDetail = mockk<ObserveDebtDetailUseCase>()
    private val getAccounts = mockk<GetAccountsUseCase>()
    private val addPayment = mockk<AddDebtPaymentUseCase>()
    private val deleteDebt = mockk<DeleteDebtUseCase>()
    private val updateReminder = mockk<UpdateDebtReminderUseCase>()

    private val debt = Debt("d", "Moto", "Banco", 4000.0, 2800.0, null, null, null, 1)
    private val account = Account("acc", "Cash", AccountType.CASH, 1000.0, null, null, 1)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { observeDetail("d") } returns flowOf(DebtDetail(debt, emptyList()))
        every { getAccounts() } returns flowOf(listOf(account))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = DebtDetailViewModel(
        SavedStateHandle(mapOf("debtId" to "d")), observeDetail, getAccounts, addPayment, deleteDebt, updateReminder
    )

    @Test
    fun loadsTheDebtAndAccounts() = runTest {
        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertEquals(debt, state.detail?.debt)
        assertEquals(listOf(account), state.accounts)
    }

    @Test
    fun staysLoadingUntilTheDebtArrives() = runTest {
        every { observeDetail("d") } returns MutableSharedFlow()
        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun missingDebtLeavesNoDetailAndStopsLoading() = runTest {
        every { observeDetail("d") } returns flowOf(null)

        val state = viewModel().state.value

        assertFalse(state.isLoading)
        assertNull(state.detail)
    }

    @Test
    fun addPayment_successEmitsPaymentRegistered() = runTest {
        coEvery { addPayment("d", "acc", 300.0, "nota") } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.AddPayment("acc", 300.0, "nota"))
            assertEquals(DebtDetailEffect.PaymentRegistered, awaitItem())
        }
    }

    @Test
    fun addPayment_failureCarriesTheDomainError() = runTest {
        val error = DebtPaymentError.ExceedsBalance(2800.0)
        coEvery { addPayment("d", "acc", 9000.0, null) } returns Result.failure(error)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.AddPayment("acc", 9000.0, null))
            val effect = awaitItem() as DebtDetailEffect.PaymentFailed
            assertSame(error, effect.error)
        }
    }

    @Test
    fun delete_successEmitsDeleted() = runTest {
        coEvery { deleteDebt("d") } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.Delete)
            assertEquals(DebtDetailEffect.Deleted, awaitItem())
        }
    }

    @Test
    fun delete_failureShowsAMessage() = runTest {
        coEvery { deleteDebt("d") } returns Result.failure(IllegalStateException("db"))
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.Delete)
            assertEquals(DebtDetailEffect.ShowMessage("No se pudo eliminar la deuda"), awaitItem())
        }
        assertEquals(false, vm.state.value.isDeleting)
    }

    @Test
    fun delete_marksTheScreenAsDeletingBeforeTheDebtVanishes() = runTest {
        // The detail flow can report the debt gone before Deleted arrives; the screen needs to know why.
        coEvery { deleteDebt("d") } returns Result.success(Unit)
        val vm = viewModel()

        vm.onIntent(DebtDetailIntent.Delete)

        assertEquals(true, vm.state.value.isDeleting)
    }

    @Test
    fun updateReminder_successReportsWhetherNotificationsAreBlocked() = runTest {
        val reminder = DebtReminder.Monthly(10, 540)
        coEvery { updateReminder("d", reminder) } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.UpdateReminder(reminder, notificationsBlocked = true))
            assertEquals(DebtDetailEffect.ReminderSaved(remindersBlocked = true), awaitItem())
        }
    }

    @Test
    fun updateReminder_turningOffNeverReportsBlocked() = runTest {
        coEvery { updateReminder("d", null) } returns Result.success(Unit)
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.UpdateReminder(null, notificationsBlocked = true))
            assertEquals(DebtDetailEffect.ReminderSaved(remindersBlocked = false), awaitItem())
        }
        coVerify { updateReminder("d", null) }
    }

    @Test
    fun updateReminder_failureShowsTheTranslatedMessage() = runTest {
        val reminder = DebtReminder.Once(1L, 540)
        coEvery { updateReminder("d", reminder) } returns
            Result.failure(IllegalArgumentException("Reminder must be in the future"))
        val vm = viewModel()

        vm.effects.test {
            vm.onIntent(DebtDetailIntent.UpdateReminder(reminder, notificationsBlocked = false))
            assertEquals(DebtDetailEffect.ShowMessage("El recordatorio debe ser en el futuro"), awaitItem())
        }
    }
}
