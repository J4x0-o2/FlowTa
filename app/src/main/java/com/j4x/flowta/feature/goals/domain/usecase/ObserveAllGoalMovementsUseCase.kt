package com.j4x.flowta.feature.goals.domain.usecase

import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/** Every goal deposit and withdrawal, newest first, for the home feed. */
class ObserveAllGoalMovementsUseCase @Inject constructor(private val repository: GoalRepository) {
    operator fun invoke(): Flow<List<GoalMovement>> = repository.getAllMovements()
}
