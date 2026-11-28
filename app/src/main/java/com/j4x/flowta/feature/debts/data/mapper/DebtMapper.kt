package com.j4x.flowta.feature.debts.data.mapper

import com.j4x.flowta.database.Debt as DebtRow
import com.j4x.flowta.database.SelectByDebt
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.feature.debts.domain.model.DebtReminder

class ReminderColumns(val frequency: String?, val day: Long?, val date: Long?, val minute: Long?)

fun DebtReminder?.toColumns(): ReminderColumns = when (this) {
    null -> ReminderColumns(null, null, null, null)
    is DebtReminder.Once -> ReminderColumns("ONCE", null, dateMillis, minuteOfDay.toLong())
    is DebtReminder.Weekly -> ReminderColumns("WEEKLY", dayOfWeek.toLong(), null, minuteOfDay.toLong())
    is DebtReminder.Monthly -> ReminderColumns("MONTHLY", dayOfMonth.toLong(), null, minuteOfDay.toLong())
}

private fun DebtRow.reminder(): DebtReminder? {
    val minute = reminder_minute_of_day?.toInt() ?: return null
    return when (reminder_frequency) {
        "ONCE" -> reminder_date?.let { DebtReminder.Once(it, minute) }
        "WEEKLY" -> reminder_day?.let { DebtReminder.Weekly(it.toInt(), minute) }
        "MONTHLY" -> reminder_day?.let { DebtReminder.Monthly(it.toInt(), minute) }
        else -> null
    }
}

fun DebtRow.toDomain() = Debt(
    id = id, name = name, creditor = creditor, totalAmount = total_amount, balance = balance,
    deadline = deadline, reminder = reminder(), paidOffAt = paid_off_at, createdAt = created_at
)

fun SelectByDebt.toDomain() = DebtPayment(
    id = id, amount = amount, note = note, transactionId = transaction_id,
    createdAt = created_at, fromAccountName = from_account_name
)
