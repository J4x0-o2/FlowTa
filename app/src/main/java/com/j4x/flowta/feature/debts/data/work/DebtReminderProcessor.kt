package com.j4x.flowta.feature.debts.data.work

import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderNotifier
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import android.util.Log
import com.j4x.flowta.core.presentation.format.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** User-visible reminder texts (Spanish). */
object DebtReminderMessage {
    const val TITLE = "Recordatorio de pago"

    fun text(debt: Debt, currency: CurrencyCode): String =
        "${debt.name} · te quedan ${currency.symbol}${Formatters.amount(debt.balance, currency)} ${currency.displayCode}"
}

/** Decision logic of the reminder worker: load the debt, notify, schedule the next occurrence. */
class DebtReminderProcessor @Inject constructor(
    private val repository: DebtRepository,
    private val settings: SettingsRepository,
    private val notifier: DebtReminderNotifier,
    private val scheduler: DebtReminderScheduler
) {
    suspend fun process(debtId: String) {
        val debt = repository.findById(debtId)
        if (debt == null || debt.isPaidOff || debt.reminder == null) return

        try {
            val code = settings.getPreferences().first().currencyCode
            val currency = CurrencyCode.entries.find { it.displayCode == code } ?: CurrencyCode.COP
            notifier.notify(debt.id, DebtReminderMessage.TITLE, DebtReminderMessage.text(debt, currency))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Debt reminder notification failed", e)
        }
        // Weekly/monthly reminders get their next occurrence; a one-time one is cancelled by the scheduler.
        scheduler.schedule(debt)
    }

    private companion object {
        const val TAG = "DebtReminder"
    }
}
