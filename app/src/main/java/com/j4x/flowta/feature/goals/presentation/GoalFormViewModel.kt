package com.j4x.flowta.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/** New goal (no "goalId" argument) or edit of an existing one. */
@HiltViewModel
class GoalFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: GoalRepository
) : ViewModel() {

    private val goalId: String? = savedStateHandle["goalId"]

    private val _state = MutableStateFlow(GoalFormState(isEditing = goalId != null, isLoading = goalId != null))
    val state: StateFlow<GoalFormState> = _state.asStateFlow()

    private val _effects = Channel<GoalFormEffect>(Channel.BUFFERED)
    val effects: Flow<GoalFormEffect> = _effects.receiveAsFlow()

    init {
        if (goalId != null) {
            viewModelScope.launch {
                val goal = repository.getById(goalId).first()
                _state.update {
                    if (goal == null) it.copy(isLoading = false)
                    else it.copy(
                        isLoading = false,
                        name = goal.name,
                        amount = goal.targetAmount,
                        amountText = editableAmount(goal.targetAmount),
                        deadlineMillis = goal.deadline,
                        savedAmount = goal.currentAmount
                    )
                }
            }
        }
    }

    fun onIntent(intent: GoalFormIntent) {
        when (intent) {
            is GoalFormIntent.NameChanged -> _state.update { it.copy(name = intent.value) }
            is GoalFormIntent.AmountChanged -> _state.update { it.copy(amountText = intent.text, amount = intent.value) }
            is GoalFormIntent.DeadlineChanged -> _state.update { it.copy(deadlineMillis = intent.millis) }
            GoalFormIntent.Save -> save()
        }
    }

    private fun save() {
        val s = _state.value
        val amount = s.amount
        if (!s.canSave || amount == null) return
        val name = s.name.trim()
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            val result = if (goalId == null) repository.add(name, amount, s.deadlineMillis)
            else repository.update(goalId, name, amount, s.deadlineMillis).map { goalId }
            result
                .onSuccess { _effects.send(GoalFormEffect.Saved(it)) }
                .onFailure { _effects.send(GoalFormEffect.ShowError(it.message ?: "No se pudo guardar la meta")) }
            _state.update { it.copy(isSaving = false) }
        }
    }

    /** Raw text for the amount field: no grouping, "." decimal mark, as `AmountInput` expects. */
    private fun editableAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale.US, "%.2f", value)
}
