package com.j4x.flowta.core.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // Nothing to reschedule here: WorkManager persists its work (including the debt
            // reminders, see WorkManagerDebtReminderScheduler) and re-runs it after a reboot.
            // Kept as the hook for any future work that does not live in WorkManager.
        }
    }
}
