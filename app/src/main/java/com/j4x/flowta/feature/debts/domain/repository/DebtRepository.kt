package com.j4x.flowta.feature.debts.domain.repository

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import kotlinx.coroutines.flow.Flow

interface DebtRepository {
    fun observeAll(): Flow<List<Debt>>
    fun observeById(id: String): Flow<Debt?>
    fun observePayments(debtId: String): Flow<List<DebtPayment>>

    /** One-shot read of a debt, or null when it does not exist. */
    suspend fun findById(id: String): Debt?

    /** The new debt starts with balance == [totalAmount]; the created debt is returned. */
    suspend fun create(name: String, creditor: String, totalAmount: Double, deadline: Long?, reminder: DebtReminder?): Result<Debt>

    /**
     * Sets or clears (null) the reminder of an open debt and returns the updated debt. Fails with
     * [com.j4x.flowta.feature.debts.domain.model.DebtPaymentError.DebtNotFound] or
     * [com.j4x.flowta.feature.debts.domain.model.DebtPaymentError.DebtAlreadyPaidOff].
     */
    suspend fun updateReminder(debtId: String, reminder: DebtReminder?): Result<Debt>

    /**
     * Registers a payment atomically: an EXPENSE movement ("Deudas") on [accountId], the account
     * balance, the payment row and the debt balance (setting `paid_off_at` when it reaches 0).
     * Fails with a [com.j4x.flowta.feature.debts.domain.model.DebtPaymentError] when invalid.
     */
    suspend fun addPayment(debtId: String, accountId: String, amount: Double, note: String?): Result<Unit>

    /** Deletes the debt and its payments; the expense movements they created stay. */
    suspend fun delete(id: String): Result<Unit>
}
