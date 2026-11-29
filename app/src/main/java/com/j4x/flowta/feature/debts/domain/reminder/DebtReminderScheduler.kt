package com.j4x.flowta.feature.debts.domain.reminder

import com.j4x.flowta.feature.debts.domain.model.Debt

/** Schedules the system alarm behind a debt's payment reminder. Best effort: never throws. */
interface DebtReminderScheduler {
    /**
     * Replaces any pending reminder of [debt] with its next occurrence. Cancels instead when the
     * debt is paid off, has no reminder, or the reminder has no future occurrence.
     */
    fun schedule(debt: Debt)

    fun cancel(debtId: String)
}
