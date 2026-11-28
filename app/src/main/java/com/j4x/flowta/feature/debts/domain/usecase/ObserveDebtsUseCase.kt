package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveDebtsUseCase @Inject constructor(private val repository: DebtRepository) {
    operator fun invoke(): Flow<List<Debt>> = repository.observeAll()
}
