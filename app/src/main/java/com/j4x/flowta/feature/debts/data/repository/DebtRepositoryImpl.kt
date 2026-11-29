package com.j4x.flowta.feature.debts.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.j4x.flowta.database.AccountQueries
import com.j4x.flowta.database.DebtPaymentQueries
import com.j4x.flowta.database.DebtQueries
import com.j4x.flowta.database.TransactionQueries
import com.j4x.flowta.database.TransactionTypeQueries
import com.j4x.flowta.feature.debts.data.mapper.toColumns
import com.j4x.flowta.feature.debts.data.mapper.toDomain
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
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
    private val paymentQueries: DebtPaymentQueries,
    private val accountQueries: AccountQueries,
    private val transactionQueries: TransactionQueries,
    private val typeQueries: TransactionTypeQueries
) : DebtRepository {

    override fun observeAll(): Flow<List<Debt>> =
        debtQueries.selectAll().asFlow().mapToList(Dispatchers.IO).map { it.map { row -> row.toDomain() } }

    override fun observeById(id: String): Flow<Debt?> =
        debtQueries.selectById(id).asFlow().mapToOneOrNull(Dispatchers.IO).map { it?.toDomain() }

    override fun observePayments(debtId: String): Flow<List<DebtPayment>> =
        paymentQueries.selectByDebt(debtId).asFlow().mapToList(Dispatchers.IO).map { it.map { row -> row.toDomain() } }

    override suspend fun findById(id: String): Debt? = withContext(Dispatchers.IO) {
        debtQueries.selectById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun create(
        name: String, creditor: String, totalAmount: Double, deadline: Long?, reminder: DebtReminder?
    ): Result<Debt> = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val r = reminder.toColumns()
            debtQueries.insert(
                id, name, creditor, totalAmount, totalAmount, deadline,
                r.frequency, r.day, r.date, r.minute, null, now
            )
            Debt(id, name, creditor, totalAmount, totalAmount, deadline, reminder, null, now)
        }
    }

    override suspend fun updateReminder(debtId: String, reminder: DebtReminder?): Result<Debt> =
        withContext(Dispatchers.IO) {
            runCatching {
                debtQueries.transactionWithResult {
                    val debt = debtQueries.selectById(debtId).executeAsOneOrNull() ?: throw DebtPaymentError.DebtNotFound
                    if (debt.paid_off_at != null) throw DebtPaymentError.DebtAlreadyPaidOff
                    val r = reminder.toColumns()
                    debtQueries.updateReminder(r.frequency, r.day, r.date, r.minute, debtId)
                    debt.toDomain().copy(reminder = reminder)
                }
            }
        }

    override suspend fun addPayment(debtId: String, accountId: String, amount: Double, note: String?): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!amount.isFinite() || amount <= 0.0) throw DebtPaymentError.InvalidAmount
                // Every check and write is inside one transaction: any throw rolls everything back.
                debtQueries.transaction {
                    val debt = debtQueries.selectById(debtId).executeAsOneOrNull() ?: throw DebtPaymentError.DebtNotFound
                    if (debt.paid_off_at != null) throw DebtPaymentError.DebtAlreadyPaidOff
                    if (amount > debt.balance + BALANCE_EPSILON) throw DebtPaymentError.ExceedsBalance(debt.balance)
                    // Same rule as regular expenses: no check against the account balance.
                    val account = accountQueries.selectById(accountId).executeAsOneOrNull()
                        ?: throw DebtPaymentError.AccountNotFound

                    val now = System.currentTimeMillis()
                    val transactionId = UUID.randomUUID().toString()
                    transactionQueries.insert(
                        id = transactionId,
                        amount = amount,
                        flow_type = "EXPENSE",
                        transaction_type_id = debtsExpenseTypeId(now),
                        source_type_id = null,
                        account_id = accountId,
                        note = note ?: "Abono a ${debt.name}",
                        created_at = now
                    )
                    accountQueries.updateBalance(account.balance - amount, accountId)
                    paymentQueries.insert(UUID.randomUUID().toString(), debtId, accountId, transactionId, amount, note, now)

                    val remaining = debt.balance - amount
                    val settled = remaining <= BALANCE_EPSILON
                    debtQueries.updateBalance(if (settled) 0.0 else remaining, if (settled) now else null, debtId)
                }
            }
        }

    /** Reuses the EXPENSE type named "Deudas" or creates it on demand. */
    private fun debtsExpenseTypeId(now: Long): String {
        typeQueries.selectByCategory("EXPENSE").executeAsList()
            .firstOrNull { it.name == DEBTS_TYPE_NAME }?.let { return it.id }
        return UUID.randomUUID().toString().also { typeQueries.insert(it, DEBTS_TYPE_NAME, "EXPENSE", now) }
    }

    private companion object {
        const val DEBTS_TYPE_NAME = "Deudas"
        /** Tolerance for double noise when comparing money amounts. */
        const val BALANCE_EPSILON = 0.005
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
