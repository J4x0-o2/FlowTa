package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtListItem
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Debts (pending first) together with how many payments each one has. */
class ObserveDebtListUseCase @Inject constructor(private val repository: DebtRepository) {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<DebtListItem>> = repository.observeAll().flatMapLatest { debts ->
        if (debts.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(debts.map { debt ->
                repository.observePayments(debt.id).map { DebtListItem(debt, it.size) }
            }) { it.toList() }
        }
    }
}
