package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtListItem
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderTrigger
import java.time.Instant
import java.time.ZoneId

/** Totals over the debts that are still pending (paid-off debts are not counted). */
data class DebtsSummary(val owed: Double, val paid: Double, val total: Double, val pendingCount: Int) {
    val progress: Float get() = if (total > 0) (paid / total).toFloat().coerceIn(0f, 1f) else 0f
    val percentPaid: Int get() = percentPaid(paid, total)
}

fun summarize(items: List<DebtListItem>): DebtsSummary {
    val pending = items.map { it.debt }.filterNot { it.isPaidOff }
    return DebtsSummary(
        owed = pending.sumOf { it.balance },
        paid = pending.sumOf { it.paidAmount },
        total = pending.sumOf { it.totalAmount },
        pendingCount = pending.size
    )
}

/** [atMillis] is the reminder instant, or the deadline date for a deadline. */
data class NextPayment(val debtName: String, val atMillis: Long)

/**
 * The nearest upcoming reminder or deadline among pending debts. A deadline today still counts;
 * past deadlines do not.
 */
fun nextPayment(debts: List<Debt>, zone: ZoneId, now: Instant): NextPayment? {
    val today = now.atZone(zone).toLocalDate()
    val candidates = debts.filterNot { it.isPaidOff }.flatMap { debt ->
        listOfNotNull(
            DebtReminderTrigger.nextFor(debt, zone, now)?.let { it to NextPayment(debt.name, it.toEpochMilli()) },
            debt.deadline?.let { deadline ->
                val date = Instant.ofEpochMilli(deadline).atZone(zone).toLocalDate()
                if (date.isBefore(today)) null
                else maxOf(date.atStartOfDay(zone).toInstant(), now) to NextPayment(debt.name, deadline)
            }
        )
    }
    return candidates.minByOrNull { it.first }?.second
}
