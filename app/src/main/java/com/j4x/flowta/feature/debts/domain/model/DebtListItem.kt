package com.j4x.flowta.feature.debts.domain.model

/** A debt with the number of payments registered against it, for list rows. */
data class DebtListItem(val debt: Debt, val paymentCount: Int)
