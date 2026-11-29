package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import javax.inject.Inject

class DeleteDebtUseCase @Inject constructor(private val repository: DebtRepository) {
    suspend operator fun invoke(id: String): Result<Unit> = repository.delete(id)
}
