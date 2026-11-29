package com.j4x.flowta.feature.debts.domain.reminder

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Pure next-occurrence calculation for a [DebtReminder]. */
object DebtReminderTrigger {

    /**
     * The first trigger strictly after [now] in [zone], or null when there is none (a `Once`
     * reminder whose moment already passed). Local times that fall in a DST gap move forward by the
     * gap; monthly days beyond the month's length clamp to its last day.
     *
     * `Once.dateMillis` is read as the local date of that instant in [zone].
     */
    fun next(reminder: DebtReminder, zone: ZoneId, now: Instant): Instant? {
        val today = now.atZone(zone).toLocalDate()
        fun at(date: LocalDate): Instant =
            date.atTime(reminder.minuteOfDay / 60, reminder.minuteOfDay % 60).atZone(zone).toInstant()

        return when (reminder) {
            is DebtReminder.Once ->
                at(Instant.ofEpochMilli(reminder.dateMillis).atZone(zone).toLocalDate()).takeIf { it.isAfter(now) }

            is DebtReminder.Weekly -> {
                val first = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(reminder.dayOfWeek)))
                at(first).takeIf { it.isAfter(now) } ?: at(first.plusWeeks(1))
            }

            is DebtReminder.Monthly -> {
                val month = YearMonth.from(today)
                // Two months always contain a future candidate; the clamp makes every month valid.
                listOf(month, month.plusMonths(1))
                    .map { at(it.atDay(minOf(reminder.dayOfMonth, it.lengthOfMonth()))) }
                    .first { it.isAfter(now) }
            }
        }
    }

    /** Like [next] for a whole debt: null when it is paid off or has no reminder. */
    fun nextFor(debt: Debt, zone: ZoneId, now: Instant): Instant? {
        val reminder = debt.reminder ?: return null
        return if (debt.isPaidOff) null else next(reminder, zone, now)
    }
}
