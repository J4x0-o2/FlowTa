package com.j4x.flowta.feature.debts.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.debts.domain.usecase.ObserveDebtListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import java.time.Clock
import javax.inject.Inject

/** Feeds both the Profile summary card and the debts list. */
@HiltViewModel
class DebtsViewModel @Inject constructor(
    observeDebtList: ObserveDebtListUseCase,
    private val clock: Clock
) : ViewModel() {

    private val _state = MutableStateFlow(DebtsState())
    val state: StateFlow<DebtsState> = _state.asStateFlow()

    init {
        observeDebtList()
            .onEach { items ->
                val (settled, pending) = items.partition { it.debt.isPaidOff }
                _state.value = DebtsState(
                    isLoading = false,
                    pending = pending,
                    settled = settled,
                    summary = summarize(pending),
                    nextPayment = nextPayment(pending.map { it.debt }, clock.zone, clock.instant())
                )
            }
            .launchIn(viewModelScope)
    }
}
