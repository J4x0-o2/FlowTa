package com.j4x.flowta.feature.backup.data

import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.backup.domain.BackupPreferences
import com.j4x.flowta.feature.backup.domain.BackupRepository
import com.j4x.flowta.feature.backup.domain.DataChangedException
import com.j4x.flowta.feature.backup.domain.OpenedBackup
import com.j4x.flowta.feature.settings.data.repository.AppDataRepositoryImpl
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Clock
import javax.inject.Inject

class BackupRepositoryImpl @Inject constructor(
    private val db: FlowTaDatabase,
    private val appData: AppDataRepositoryImpl,
    private val settings: SettingsRepository,
    private val clock: Clock
) : BackupRepository {

    override suspend fun export(password: String?): Result<ByteArray> = inBackground {
        val preferences = settings.getPreferences().first()
        val content = BackupContent(
            createdAt   = clock.millis(),
            preferences = BackupPreferences(
                theme                 = preferences.theme.name,
                currencyCode          = preferences.currencyCode,
                language              = preferences.language,
                includeGoalsInCapital = preferences.includeGoalsInCapital
            ),
            tables      = readTables()
        )
        BackupCodec.encode(content, password).also { bytes ->
            check(BackupCodec.decode(bytes, password) == content) { "The backup does not read back identical" }
        }
    }

    override suspend fun encode(backup: OpenedBackup): Result<ByteArray> =
        inBackground { BackupCodec.encode(backup as BackupContent, password = null) }

    override suspend fun currentDataMatches(backup: OpenedBackup): Boolean =
        withContext(Dispatchers.IO) { readTables().hasSameRowsAs((backup as BackupContent).tables) }

    override suspend fun open(bytes: ByteArray, password: String?): Result<OpenedBackup> =
        inBackground { BackupCodec.decode(bytes, password) }

    override suspend fun replaceData(backup: OpenedBackup, previous: OpenedBackup): Result<Unit> = inBackground {
        val tables = (backup as BackupContent).tables
        db.transaction {
            // Inside the transaction nobody else can write, so nothing can slip in after this check.
            if (!readTables().hasSameRowsAs((previous as BackupContent).tables)) throw DataChangedException()
            appData.deleteAllRows()
            tables.accounts.forEach(db.accountQueries::restoreRow)
            tables.types.forEach(db.transactionTypeQueries::restoreRow)
            tables.goals.forEach(db.goalQueries::restoreRow)
            tables.debts.forEach(db.debtQueries::restoreRow)
            tables.transactions.forEach(db.transactionQueries::restoreRow)
            tables.transfers.forEach(db.internalTransferQueries::restoreRow)
            tables.contributions.forEach(db.goalContributionQueries::restoreRow)
            tables.debtPayments.forEach(db.debtPaymentQueries::restoreRow)
            tables.links.forEach(db.integrationLinkQueries::restoreRow)
            // Throwing here rolls everything back: the old data is only gone once the new one is proven.
            check(readTables().hasSameRowsAs(tables)) { "The restored data does not match the backup" }
        }
    }

    /** One transaction, so a movement recorded meanwhile cannot leave balances and rows out of step. */
    private fun readTables(): BackupTables = db.transactionWithResult {
        BackupTables(
            accounts      = db.accountQueries.backupRows().executeAsList(),
            types         = db.transactionTypeQueries.backupRows().executeAsList(),
            goals         = db.goalQueries.backupRows().executeAsList(),
            debts         = db.debtQueries.backupRows().executeAsList(),
            transactions  = db.transactionQueries.backupRows().executeAsList(),
            transfers     = db.internalTransferQueries.backupRows().executeAsList(),
            contributions = db.goalContributionQueries.backupRows().executeAsList(),
            debtPayments  = db.debtPaymentQueries.backupRows().executeAsList(),
            links         = db.integrationLinkQueries.backupRows().executeAsList()
        )
    }

    private suspend fun <T> inBackground(block: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
