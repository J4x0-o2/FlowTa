package com.j4x.flowta.feature.backup.domain

import android.util.Log
import com.j4x.flowta.core.domain.work.WorkCanceller
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Replaces current data with a backup, then applies its preferences and reschedules reminders. */
class RestoreBackupUseCase @Inject constructor(
    private val backups: BackupRepository,
    private val settings: SettingsRepository,
    private val workCanceller: WorkCanceller,
    private val debts: DebtRepository,
    private val reminders: DebtReminderScheduler
) {
    suspend operator fun invoke(backup: OpenedBackup): Result<Unit> {
        backups.replaceData(backup).onFailure { return Result.failure(it) }

        // The data is committed: what follows is best effort and never reports a failed restore.
        bestEffort("apply preferences") {
            val preferences = backup.preferences
            settings.setTheme(preferences.theme)
            settings.setCurrency(preferences.currencyCode)
            settings.setLanguage(preferences.language)
            settings.setIncludeGoalsInCapital(preferences.includeGoalsInCapital)
        }
        // Reminders of the replaced debts must go before scheduling the restored ones.
        bestEffort("cancel old reminders") { workCanceller.cancelAll() }
        bestEffort("schedule reminders") { debts.observeAll().first().forEach(reminders::schedule) }
        return Result.success(Unit)
    }

    private inline fun bestEffort(step: String, block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("RestoreBackup", "Failed to $step after restoring", e)
        }
    }
}
