package com.j4x.flowta.feature.debts.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.j4x.flowta.database.DebtPaymentQueries
import com.j4x.flowta.database.DebtQueries
import com.j4x.flowta.feature.debts.data.mapper.toColumns
import com.j4x.flowta.feature.debts.data.mapper.toDomain
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject

class DebtRepositoryImpl @Inject constructor(
    private val debtQueries: DebtQueries,
    private val paymentQueries: DebtPaymentQueries
) : DebtRepository {

    override fun observeAll(): Flow<List<Debt>> =
        debtQueries.selectAll().asFlow().mapToList(Dispatchers.IO).map { it.map { row -> row.toDomain() } }

    override fun observeById(id: String): Flow<Debt?> =
        debtQueries.selectById(id).asFlow().mapToOneOrNull(Dispatchers.IO).map { it?.toDomain() }

    override fun observePayments(debtId: String): Flow<List<DebtPayment>> =
        paymentQueries.selectByDebt(debtId).asFlow().mapToList(Dispatchers.IO).map { it.map { row -> row.toDomain() } }

    override suspend fun create(
        name: String, creditor: String, totalAmount: Double, deadline: Long?, reminder: DebtReminder?
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val r = reminder.toColumns()
            debtQueries.insert(
                UUID.randomUUID().toString(), name, creditor, totalAmount, totalAmount, deadline,
                r.frequency, r.day, r.date, r.minute, null, System.currentTimeMillis()
            )
        }
    }

    override suspend fun delete(id: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            debtQueries.transaction {
                paymentQueries.deleteByDebt(id)
                debtQueries.delete(id)
            }
        }
    }
}
