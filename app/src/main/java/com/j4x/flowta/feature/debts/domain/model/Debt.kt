package com.j4x.flowta.feature.debts.domain.model

data class Debt(
    val id: String,
    val name: String,
    val creditor: String,
    val totalAmount: Double,
    val balance: Double,
    val deadline: Long?,
    val reminder: DebtReminder?,
    val paidOffAt: Long?,
    val createdAt: Long
) {
    val paidAmount: Double get() = totalAmount - balance
    /** `paidOffAt` is the single source of truth for the paid-off state. */
    val isPaidOff: Boolean get() = paidOffAt != null
    val progress: Float
        get() = if (totalAmount > 0) (paidAmount / totalAmount).toFloat().coerceIn(0f, 1f) else 0f
}

data class DebtPayment(
    val id: String,
    val amount: Double,
    val note: String?,
    val transactionId: String?,
    val createdAt: Long,
    val fromAccountName: String
)

data class DebtDetail(val debt: Debt, val payments: List<DebtPayment>)

/** [minuteOfDay] is 0..1439 local time. */
sealed interface DebtReminder {
    val minuteOfDay: Int

    /** [dateMillis]: epoch millis of the local date to remind on. */
    data class Once(val dateMillis: Long, override val minuteOfDay: Int) : DebtReminder

    /** [dayOfWeek]: 1 (Monday) .. 7 (Sunday). */
    data class Weekly(val dayOfWeek: Int, override val minuteOfDay: Int) : DebtReminder

    /** [dayOfMonth]: 1..31. */
    data class Monthly(val dayOfMonth: Int, override val minuteOfDay: Int) : DebtReminder
}
