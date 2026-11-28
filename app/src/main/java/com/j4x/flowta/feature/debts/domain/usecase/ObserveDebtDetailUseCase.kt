package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtDetail
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveDebtDetailUseCase @Inject constructor(private val repository: DebtRepository) {
    /** Emits null when the debt does not exist (e.g. it was deleted). */
    operator fun invoke(id: String): Flow<DebtDetail?> =
        combine(repository.observeById(id), repository.observePayments(id)) { debt, payments ->
            debt?.let { DebtDetail(it, payments) }
        }
}
