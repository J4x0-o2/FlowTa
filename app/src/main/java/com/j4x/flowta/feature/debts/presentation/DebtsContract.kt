package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.DebtListItem

data class DebtsState(
    val isLoading: Boolean = true,
    val pending: List<DebtListItem> = emptyList(),
    val settled: List<DebtListItem> = emptyList(),
    val summary: DebtsSummary = DebtsSummary(0.0, 0.0, 0.0, 0),
    val nextPayment: NextPayment? = null
)
