package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import javax.inject.Inject

class DeleteDebtUseCase @Inject constructor(
    private val repository: DebtRepository,
    private val scheduler: DebtReminderScheduler
) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.delete(id).onSuccess { scheduler.cancel(id) }
}
