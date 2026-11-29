package com.j4x.flowta.feature.debts.data.work

import android.content.Context
import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderTrigger
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Clock
import java.time.Duration
import javax.inject.Inject

/**
 * One unique one-time work per debt, always pointing at the next occurrence; the worker schedules
 * the following one. WorkManager persists the work across reboots.
 */
class WorkManagerDebtReminderScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val clock: Clock
) : DebtReminderScheduler {

    override fun schedule(debt: Debt) {
        val now = clock.instant()
        val trigger = DebtReminderTrigger.nextFor(debt, clock.zone, now)
        if (trigger == null) {
            cancel(debt.id)
            return
        }
        runCatching {
            val request = OneTimeWorkRequestBuilder<DebtReminderWorker>()
                .setInitialDelay(Duration.between(now, trigger).coerceAtLeast(Duration.ZERO))
                .setInputData(workDataOf(DebtReminderWorker.KEY_DEBT_ID to debt.id))
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(uniqueName(debt.id), ExistingWorkPolicy.REPLACE, request)
        }.onFailure { Log.w(TAG, "Could not schedule the reminder of debt ${debt.id}", it) }
    }

    override fun cancel(debtId: String) {
        runCatching { WorkManager.getInstance(context).cancelUniqueWork(uniqueName(debtId)) }
            .onFailure { Log.w(TAG, "Could not cancel the reminder of debt $debtId", it) }
    }

    private fun uniqueName(debtId: String) = "debt-reminder-$debtId"

    private companion object {
        const val TAG = "DebtReminder"
    }
}
