package com.j4x.flowta.feature.debts.data.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.j4x.flowta.FlowTaApp
import com.j4x.flowta.MainActivity
import com.j4x.flowta.R
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class AndroidDebtReminderNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : DebtReminderNotifier {

    @SuppressLint("MissingPermission") // checked in canNotify()
    override fun notify(debtId: String, title: String, text: String) {
        if (!canNotify()) return
        // Opens the app; the extra lets the detail screen open from it later (T4).
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DEBT_ID, debtId)
        }
        val pending = PendingIntent.getActivity(
            context, debtId.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, FlowTaApp.DEBT_REMINDERS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_debt)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(debtId.hashCode(), notification)
    }

    private fun canNotify(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    companion object {
        /** Intent extra carrying the debt id of the tapped notification. */
        const val EXTRA_DEBT_ID = "debt_id"
    }
}
