package com.j4x.flowta.feature.debts.domain.usecase

import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderTrigger
import java.time.Clock

/** Null when the reminder is acceptable now; a one-time reminder must still be in the future. */
internal fun DebtReminder.validationError(clock: Clock): IllegalArgumentException? {
    val consistent = minuteOfDay in 0..1439 && when (this) {
        is DebtReminder.Once -> true
        is DebtReminder.Weekly -> dayOfWeek in 1..7
        is DebtReminder.Monthly -> dayOfMonth in 1..31
    }
    if (!consistent) return IllegalArgumentException("Invalid reminder")
    if (this is DebtReminder.Once && DebtReminderTrigger.next(this, clock.zone, clock.instant()) == null) {
        return IllegalArgumentException("Reminder must be in the future")
    }
    return null
}
