package com.j4x.flowta.feature.goals.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import javax.inject.Inject

/** Feeds both the Profile summary card and the goals list. */
@HiltViewModel
class GoalsViewModel @Inject constructor(repository: GoalRepository) : ViewModel() {

    private val _state = MutableStateFlow(GoalsState())
    val state: StateFlow<GoalsState> = _state.asStateFlow()

    init {
        repository.getAll()
            .onEach { goals -> _state.value = GoalsState(isLoading = false, goals = goals, summary = summarizeGoals(goals)) }
            .launchIn(viewModelScope)
    }
}
