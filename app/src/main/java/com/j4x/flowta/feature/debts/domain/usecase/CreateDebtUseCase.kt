package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import java.time.Clock
import javax.inject.Inject

class CreateDebtUseCase @Inject constructor(
    private val repository: DebtRepository,
    private val scheduler: DebtReminderScheduler,
    private val clock: Clock
) {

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
        reminder?.validationError(clock)?.let { return Result.failure(it) }
        return repository.create(cleanName, cleanCreditor, totalAmount, deadline, reminder).map { debt ->
            if (debt.reminder != null) scheduler.schedule(debt)
        }
    }
}
