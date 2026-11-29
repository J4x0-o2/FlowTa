package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import javax.inject.Inject

class CreateDebtUseCase @Inject constructor(private val repository: DebtRepository) {

    suspend operator fun invoke(
        name: String,
        creditor: String,
        totalAmount: Double,
        deadline: Long?,
        reminder: DebtReminder?
    ): Result<Unit> {
        val cleanName = name.trim()
        val cleanCreditor = creditor.trim()
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Name is required"))
        if (cleanCreditor.isEmpty()) return Result.failure(IllegalArgumentException("Creditor is required"))
        if (!totalAmount.isFinite() || totalAmount <= 0.0) {
            return Result.failure(IllegalArgumentException("Total must be greater than zero"))
        }
        if (reminder != null && !reminder.isValid()) {
            return Result.failure(IllegalArgumentException("Invalid reminder"))
        }
        return repository.create(cleanName, cleanCreditor, totalAmount, deadline, reminder)
    }

    private fun DebtReminder.isValid(): Boolean = minuteOfDay in 0..1439 && when (this) {
        is DebtReminder.Once -> true
        is DebtReminder.Weekly -> dayOfWeek in 1..7
        is DebtReminder.Monthly -> dayOfMonth in 1..31
    }
}
