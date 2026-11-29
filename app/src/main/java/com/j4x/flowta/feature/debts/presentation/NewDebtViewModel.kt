package com.j4x.flowta.feature.debts.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.debts.domain.usecase.CreateDebtUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewDebtViewModel @Inject constructor(
    private val createDebt: CreateDebtUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(NewDebtState())
    val state: StateFlow<NewDebtState> = _state.asStateFlow()

    private val _effects = Channel<NewDebtEffect>(Channel.BUFFERED)
    val effects: Flow<NewDebtEffect> = _effects.receiveAsFlow()

    fun onIntent(intent: NewDebtIntent) {
        when (intent) {
            is NewDebtIntent.NameChanged -> _state.update { it.copy(name = intent.value) }
            is NewDebtIntent.CreditorChanged -> _state.update { it.copy(creditor = intent.value) }
            is NewDebtIntent.AmountChanged -> _state.update { it.copy(amountText = intent.text, amount = intent.value) }
            is NewDebtIntent.DeadlineChanged -> _state.update { it.copy(deadlineMillis = intent.millis) }
            is NewDebtIntent.ReminderToggled -> _state.update { it.copy(reminderEnabled = intent.enabled) }
            is NewDebtIntent.ReminderChanged -> _state.update { it.copy(reminder = intent.form) }
            is NewDebtIntent.Save -> save(intent.notificationsBlocked)
        }
    }

    private fun save(notificationsBlocked: Boolean) {
        val s = _state.value
        val amount = s.amount
        if (s.isSaving || s.name.isBlank() || s.creditor.isBlank() || amount == null || amount <= 0.0) return
        val reminder = if (s.reminderEnabled) s.reminder.toReminder() else null
        viewModelScope.launch {
            if (s.reminderEnabled && reminder == null) {
                _effects.send(NewDebtEffect.ShowError(createErrorMessage(IllegalArgumentException("Invalid reminder"))))
                return@launch
            }
            _state.update { it.copy(isSaving = true) }
            createDebt(s.name, s.creditor, amount, s.deadlineMillis, reminder)
                .onSuccess { _effects.send(NewDebtEffect.Saved(remindersBlocked = reminder != null && notificationsBlocked)) }
                .onFailure { _effects.send(NewDebtEffect.ShowError(createErrorMessage(it))) }
            _state.update { it.copy(isSaving = false) }
        }
    }
}
