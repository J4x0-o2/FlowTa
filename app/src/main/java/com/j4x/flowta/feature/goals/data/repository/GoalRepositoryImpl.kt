package com.j4x.flowta.feature.goals.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.j4x.flowta.database.AccountQueries
import com.j4x.flowta.database.GoalContributionQueries
import com.j4x.flowta.database.GoalQueries
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import com.j4x.flowta.database.Goal as GoalRow

class GoalRepositoryImpl @Inject constructor(
    private val goalQueries: GoalQueries,
    private val contributionQueries: GoalContributionQueries,
    private val accountQueries: AccountQueries
) : GoalRepository {

    override fun getAll(): Flow<List<Goal>> =
        goalQueries.selectAll().asFlow().mapToList(Dispatchers.IO).map { rows -> rows.map { it.toDomain() } }

    override fun getById(id: String): Flow<Goal?> =
        goalQueries.selectById(id).asFlow().mapToOneOrNull(Dispatchers.IO).map { it?.toDomain() }

    override fun getMovements(goalId: String): Flow<List<GoalMovement>> =
        contributionQueries.selectByGoal(goalId) { id, gId, goalName, accountId, accountName, amount, note, createdAt ->
            GoalMovement(id, gId, goalName, accountId, accountName, amount, note, createdAt)
        }.asFlow().mapToList(Dispatchers.IO)

    override fun getAllMovements(): Flow<List<GoalMovement>> =
        contributionQueries.selectAllWithNames { id, goalId, goalName, accountId, accountName, amount, note, createdAt ->
            GoalMovement(id, goalId, goalName, accountId, accountName, amount, note, createdAt)
        }.asFlow().mapToList(Dispatchers.IO)

    override fun getTotalSaved(): Flow<Double> =
        goalQueries.totalSaved().asFlow().mapToOne(Dispatchers.IO)

    override suspend fun add(name: String, targetAmount: Double, deadline: Long?): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                validate(name, targetAmount)
                val id = UUID.randomUUID().toString()
                // mode/periodicity are legacy columns kept for the schema; the UI does not use them.
                goalQueries.insert(id, name.trim(), targetAmount, 0.0, LEGACY_MODE, LEGACY_PERIODICITY, deadline, System.currentTimeMillis())
                id
            }
        }

    override suspend fun update(id: String, name: String, targetAmount: Double, deadline: Long?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                validate(name, targetAmount)
                goalQueries.update(name.trim(), targetAmount, deadline, id)
            }
        }

    override suspend fun contribute(goalId: String, fromAccountId: String, amount: Double, note: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(amount > 0) { "El monto debe ser mayor que cero" }
                goalQueries.transaction {
                    val account = accountQueries.selectById(fromAccountId).executeAsOne()
                    if (account.balance < amount) error("Saldo insuficiente en ${account.name}")
                    accountQueries.updateBalance(account.balance - amount, fromAccountId)
                    goalQueries.updateCurrentAmount(amount, goalId)
                    insertMovement(goalId, fromAccountId, amount, note)
                }
            }
        }

    override suspend fun withdraw(goalId: String, toAccountId: String, amount: Double, note: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(amount > 0) { "El monto debe ser mayor que cero" }
                goalQueries.transaction {
                    val goal = goalQueries.selectById(goalId).executeAsOne()
                    if (goal.current_amount < amount) error("La meta no tiene ese monto guardado")
                    moveBackToAccount(goalId, toAccountId, amount, note)
                }
            }
        }

    override suspend fun delete(id: String, refundAccountId: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                goalQueries.transaction {
                    val saved = goalQueries.selectById(id).executeAsOne().current_amount
                    if (saved > 0) {
                        requireNotNull(refundAccountId) { "Elige a qué cuenta vuelve el dinero de la meta" }
                        val account = accountQueries.selectById(refundAccountId).executeAsOne()
                        accountQueries.updateBalance(account.balance + saved, refundAccountId)
                    }
                    contributionQueries.deleteByGoal(id)
                    goalQueries.delete(id)
                }
            }
        }

    private fun moveBackToAccount(goalId: String, toAccountId: String, amount: Double, note: String?) {
        val account = accountQueries.selectById(toAccountId).executeAsOne()
        accountQueries.updateBalance(account.balance + amount, toAccountId)
        goalQueries.updateCurrentAmount(-amount, goalId)
        insertMovement(goalId, toAccountId, -amount, note)
    }

    private fun insertMovement(goalId: String, accountId: String, signedAmount: Double, note: String?) =
        contributionQueries.insert(
            UUID.randomUUID().toString(), goalId, accountId, signedAmount,
            note?.trim()?.takeIf { it.isNotEmpty() }, System.currentTimeMillis()
        )

    private fun validate(name: String, targetAmount: Double) {
        require(name.isNotBlank()) { "Ponle un nombre a la meta" }
        require(targetAmount > 0) { "El monto de la meta debe ser mayor que cero" }
    }

    private fun GoalRow.toDomain() = Goal(id, name, target_amount, current_amount, deadline, created_at)

    private companion object {
        const val LEGACY_MODE = "SAVINGS"
        const val LEGACY_PERIODICITY = "MONTHLY"
    }
}
