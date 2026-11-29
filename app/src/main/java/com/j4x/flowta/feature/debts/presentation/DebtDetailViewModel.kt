package com.j4x.flowta.feature.debts.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.accounts.domain.usecase.GetAccountsUseCase
import com.j4x.flowta.feature.debts.domain.usecase.AddDebtPaymentUseCase
import com.j4x.flowta.feature.debts.domain.usecase.DeleteDebtUseCase
import com.j4x.flowta.feature.debts.domain.usecase.ObserveDebtDetailUseCase
import com.j4x.flowta.feature.debts.domain.usecase.UpdateDebtReminderUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeDetail: ObserveDebtDetailUseCase,
    getAccounts: GetAccountsUseCase,
    private val addPayment: AddDebtPaymentUseCase,
    private val deleteDebt: DeleteDebtUseCase,
    private val updateReminder: UpdateDebtReminderUseCase
) : ViewModel() {

    private val debtId: String = checkNotNull(savedStateHandle["debtId"])

    private val _state = MutableStateFlow(DebtDetailState())
    val state: StateFlow<DebtDetailState> = _state.asStateFlow()

    private val _effects = Channel<DebtDetailEffect>(Channel.BUFFERED)
    val effects: Flow<DebtDetailEffect> = _effects.receiveAsFlow()

    init {
        observeDetail(debtId)
            .onEach { detail -> _state.update { it.copy(isLoading = false, detail = detail) } }
            .launchIn(viewModelScope)
        getAccounts()
            .onEach { accounts -> _state.update { it.copy(accounts = accounts) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: DebtDetailIntent) {
        viewModelScope.launch {
            when (intent) {
                is DebtDetailIntent.AddPayment ->
                    addPayment(debtId, intent.accountId, intent.amount, intent.note)
                        .onSuccess { _effects.send(DebtDetailEffect.PaymentRegistered) }
                        .onFailure { _effects.send(DebtDetailEffect.PaymentFailed(it)) }

                DebtDetailIntent.Delete -> {
                    _state.update { it.copy(isDeleting = true) }
                    deleteDebt(debtId)
                        .onSuccess { _effects.send(DebtDetailEffect.Deleted) }
                        .onFailure {
                            _state.update { it.copy(isDeleting = false) }
                            _effects.send(DebtDetailEffect.ShowMessage("No se pudo eliminar la deuda"))
                        }
                }

                is DebtDetailIntent.UpdateReminder ->
                    updateReminder(debtId, intent.reminder)
                        .onSuccess {
                            _effects.send(
                                DebtDetailEffect.ReminderSaved(intent.reminder != null && intent.notificationsBlocked)
                            )
                        }
                        .onFailure { _effects.send(DebtDetailEffect.ShowMessage(createErrorMessage(it))) }
            }
        }
    }
}
