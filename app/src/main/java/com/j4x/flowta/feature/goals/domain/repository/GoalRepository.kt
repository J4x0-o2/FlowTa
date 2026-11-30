package com.j4x.flowta.feature.goals.domain.repository

import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import kotlinx.coroutines.flow.Flow

interface GoalRepository {
    fun getAll(): Flow<List<Goal>>
    fun getById(id: String): Flow<Goal?>
    /** Movements of one goal, newest first. */
    fun getMovements(goalId: String): Flow<List<GoalMovement>>
    /** Movements of every goal, newest first (home feed). */
    fun getAllMovements(): Flow<List<GoalMovement>>
    /** Sum of what every goal holds. */
    fun getTotalSaved(): Flow<Double>
    /** Creates a goal and returns its id. */
    suspend fun add(name: String, targetAmount: Double, deadline: Long?): Result<String>
    suspend fun update(id: String, name: String, targetAmount: Double, deadline: Long?): Result<Unit>
    /** Moves [amount] from the account into the goal. Fails above the account balance. */
    suspend fun contribute(goalId: String, fromAccountId: String, amount: Double, note: String?): Result<Unit>
    /** Moves [amount] from the goal back to the account. Fails above what the goal holds. */
    suspend fun withdraw(goalId: String, toAccountId: String, amount: Double, note: String?): Result<Unit>
    /** Deletes the goal and its movements; money it still holds goes back to [refundAccountId] (required then). */
    suspend fun delete(id: String, refundAccountId: String?): Result<Unit>
}
