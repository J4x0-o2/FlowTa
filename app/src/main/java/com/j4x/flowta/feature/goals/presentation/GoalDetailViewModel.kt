package com.j4x.flowta.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.accounts.domain.usecase.GetAccountsUseCase
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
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
class GoalDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GoalRepository,
    getAccounts: GetAccountsUseCase
) : ViewModel() {

    private val goalId: String = checkNotNull(savedStateHandle["goalId"])

    private val _state = MutableStateFlow(GoalDetailState())
    val state: StateFlow<GoalDetailState> = _state.asStateFlow()

    private val _effects = Channel<GoalDetailEffect>(Channel.BUFFERED)
    val effects: Flow<GoalDetailEffect> = _effects.receiveAsFlow()

    init {
        repository.getById(goalId)
            .onEach { goal -> _state.update { it.copy(isLoading = false, goal = goal) } }
            .launchIn(viewModelScope)
        repository.getMovements(goalId)
            .onEach { movements -> _state.update { it.copy(movements = movements) } }
            .launchIn(viewModelScope)
        getAccounts()
            .onEach { accounts -> _state.update { it.copy(accounts = accounts) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: GoalDetailIntent) {
        viewModelScope.launch {
            when (intent) {
                is GoalDetailIntent.Contribute ->
                    repository.contribute(goalId, intent.accountId, intent.amount, intent.note)
                        .onSuccess { _effects.send(GoalDetailEffect.MoveSaved(withdrawal = false)) }
                        .onFailure { _effects.send(GoalDetailEffect.ShowError(it.message ?: MOVE_ERROR)) }

                is GoalDetailIntent.Withdraw ->
                    repository.withdraw(goalId, intent.accountId, intent.amount, intent.note)
                        .onSuccess { _effects.send(GoalDetailEffect.MoveSaved(withdrawal = true)) }
                        .onFailure { _effects.send(GoalDetailEffect.ShowError(it.message ?: MOVE_ERROR)) }

                is GoalDetailIntent.Delete -> delete(intent.refundAccountId)
            }
        }
    }

    private suspend fun delete(refundAccountId: String?) {
        val holdsMoney = (_state.value.goal?.currentAmount ?: 0.0) > 0.0
        if (holdsMoney && refundAccountId == null) {
            _effects.send(GoalDetailEffect.ShowError("Elige la cuenta que recibe el dinero de la meta"))
            return
        }
        _state.update { it.copy(isDeleting = true) }
        repository.delete(goalId, if (holdsMoney) refundAccountId else null)
            .onSuccess { _effects.send(GoalDetailEffect.Deleted) }
            .onFailure {
                _state.update { s -> s.copy(isDeleting = false) }
                _effects.send(GoalDetailEffect.ShowError(it.message ?: "No se pudo eliminar la meta"))
            }
    }

    private companion object {
        const val MOVE_ERROR = "No se pudo guardar el movimiento"
    }
}
