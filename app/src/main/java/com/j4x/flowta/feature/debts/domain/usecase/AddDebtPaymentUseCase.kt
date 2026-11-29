package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import javax.inject.Inject

class AddDebtPaymentUseCase @Inject constructor(private val repository: DebtRepository) {

    /** Failures are [DebtPaymentError]s inside the `Result`. */
    suspend operator fun invoke(debtId: String, accountId: String, amount: Double, note: String? = null): Result<Unit> {
        if (!amount.isFinite() || amount <= 0.0) return Result.failure(DebtPaymentError.InvalidAmount)
        return repository.addPayment(debtId, accountId, amount, note?.trim()?.takeIf { it.isNotEmpty() })
    }
}
