package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderTrigger
import java.time.Instant
import java.time.ZoneId

enum class ReminderKind { ONCE, WEEKLY, MONTHLY }

/** "Te aviso [schedule]. Primer aviso: [firstNotice]." */
data class ReminderSummary(val schedule: String, val firstNotice: String)

/** Editable reminder fields shared by the new-debt form and the detail reminder sheet. */
data class ReminderForm(
    val kind: ReminderKind = ReminderKind.MONTHLY,
    val dayOfMonthText: String = "",
    val dayOfWeek: Int = 1,
    val onceDateMillis: Long? = null,
    val minuteOfDay: Int = 9 * 60
) {
    /** Null while the fields do not describe a complete reminder. */
    fun toReminder(): DebtReminder? = when (kind) {
        ReminderKind.MONTHLY -> dayOfMonthText.toIntOrNull()?.takeIf { it in 1..31 }
            ?.let { DebtReminder.Monthly(it, minuteOfDay) }
        ReminderKind.WEEKLY -> DebtReminder.Weekly(dayOfWeek, minuteOfDay)
        ReminderKind.ONCE -> onceDateMillis?.let { DebtReminder.Once(it, minuteOfDay) }
    }

    /** Complete and, for a one-time reminder, still in the future. */
    fun isValid(zone: ZoneId, now: Instant): Boolean =
        toReminder()?.let { DebtReminderTrigger.next(it, zone, now) != null } ?: false

    fun withDayOfMonthText(raw: String): ReminderForm = copy(dayOfMonthText = raw.filter { it.isDigit() }.take(2))

    fun summary(zone: ZoneId, now: Instant): ReminderSummary? {
        val reminder = toReminder() ?: return null
        val first = DebtReminderTrigger.next(reminder, zone, now) ?: return null
        val time = formatMinute(reminder.minuteOfDay)
        val schedule = when (reminder) {
            is DebtReminder.Monthly -> "el ${reminder.dayOfMonth} de cada mes a las $time"
            is DebtReminder.Weekly -> "cada ${fullDayName(reminder.dayOfWeek)} a las $time"
            is DebtReminder.Once -> "el ${formatDayMonth(reminder.dateMillis, zone)} a las $time"
        }
        return ReminderSummary(schedule, formatFullDayDate(first.toEpochMilli(), zone))
    }

    companion object {
        fun from(reminder: DebtReminder): ReminderForm = when (reminder) {
            is DebtReminder.Monthly ->
                ReminderForm(ReminderKind.MONTHLY, reminder.dayOfMonth.toString(), minuteOfDay = reminder.minuteOfDay)
            is DebtReminder.Weekly ->
                ReminderForm(ReminderKind.WEEKLY, dayOfWeek = reminder.dayOfWeek, minuteOfDay = reminder.minuteOfDay)
            is DebtReminder.Once ->
                ReminderForm(ReminderKind.ONCE, onceDateMillis = reminder.dateMillis, minuteOfDay = reminder.minuteOfDay)
        }
    }
}
