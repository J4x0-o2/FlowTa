package com.j4x.flowta.feature.debts.domain.reminder

/** Shows the reminder notification of a debt. Best effort: never throws; skips when not allowed. */
interface DebtReminderNotifier {
    fun notify(debtId: String, title: String, text: String)
}
