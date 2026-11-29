package com.j4x.flowta.feature.debts.domain.repository

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import kotlinx.coroutines.flow.Flow

interface DebtRepository {
    fun observeAll(): Flow<List<Debt>>
    fun observeById(id: String): Flow<Debt?>
    fun observePayments(debtId: String): Flow<List<DebtPayment>>

    /** The new debt starts with balance == [totalAmount]. */
    suspend fun create(name: String, creditor: String, totalAmount: Double, deadline: Long?, reminder: DebtReminder?): Result<Unit>

    /** Deletes the debt and its payments. */
    suspend fun delete(id: String): Result<Unit>
}
