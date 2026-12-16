package com.j4x.flowta.feature.backup.domain

import android.util.Log
import com.j4x.flowta.core.domain.work.WorkCanceller
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Replaces current data with a backup, then applies its preferences and reschedules reminders.
 * Nothing changes until a verified copy of the current data is stored, and leaving the screen does
 * not interrupt it. If the process dies, [resumeInterrupted] settles it on the next launch.
 */
class RestoreBackupUseCase @Inject constructor(
    private val backups: BackupRepository,
    private val journal: RestoreJournal,
    private val settings: SettingsRepository,
    private val workCanceller: WorkCanceller,
    private val debts: DebtRepository,
    private val reminders: DebtReminderScheduler
) {
    suspend operator fun invoke(backup: OpenedBackup): Result<Unit> = withContext(NonCancellable) {
        val replaced = runCatching {
            val previous = backups.export(password = null).getOrThrow()
            journal.begin(target = backups.encode(backup).getOrThrow(), previous = previous)
            backups.replaceData(backup).getOrThrow()
        }
        if (replaced.isSuccess) {
            finish(backup)
        } else {
            Log.w(TAG, "Restore failed; current data was kept", replaced.exceptionOrNull())
            bestEffort("forget the failed restore") { journal.abort() }
        }
        replaced
    }

    /** Runs at startup, before anything else writes data. Never throws. */
    suspend fun resumeInterrupted() = bestEffort("resume an interrupted restore") {
        val target = journal.pendingTarget() ?: return@bestEffort
        val backup = backups.open(target, password = null).getOrNull()
        // The data changes in one transaction: it is either entirely the backup or untouched.
        if (backup != null && backups.currentDataMatches(backup)) finish(backup) else journal.abort()
    }

    /** The data is committed: what follows is best effort and never reports a failed restore. */
    private suspend fun finish(backup: OpenedBackup) {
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
        bestEffort("keep the replaced data") { journal.complete() }
    }

    private inline fun bestEffort(step: String, block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Failed to $step", e)
        }
    }

    private companion object {
        const val TAG = "RestoreBackup"
    }
}
