package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import java.time.Clock
import javax.inject.Inject

class UpdateDebtReminderUseCase @Inject constructor(
    private val repository: DebtRepository,
    private val scheduler: DebtReminderScheduler,
    private val clock: Clock
) {
    /** [reminder] null turns the reminder off. */
    suspend operator fun invoke(debtId: String, reminder: DebtReminder?): Result<Unit> {
        reminder?.validationError(clock)?.let { return Result.failure(it) }
        return repository.updateReminder(debtId, reminder).map { debt ->
            if (debt.reminder != null) scheduler.schedule(debt) else scheduler.cancel(debtId)
        }
    }
}
