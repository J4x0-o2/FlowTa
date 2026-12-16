package com.j4x.flowta.feature.settings.data.repository

import com.j4x.flowta.database.AccountQueries
import com.j4x.flowta.database.DebtPaymentQueries
import com.j4x.flowta.database.DebtQueries
import com.j4x.flowta.database.GoalContributionQueries
import com.j4x.flowta.database.GoalQueries
import com.j4x.flowta.database.IntegrationLinkQueries
import com.j4x.flowta.database.InternalTransferQueries
import com.j4x.flowta.database.TransactionQueries
import com.j4x.flowta.database.TransactionTypeQueries
import com.j4x.flowta.feature.settings.domain.repository.AppDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class AppDataRepositoryImpl @Inject constructor(
    private val accountQueries: AccountQueries,
    private val transactionQueries: TransactionQueries,
    private val transferQueries: InternalTransferQueries,
    private val typeQueries: TransactionTypeQueries,
    private val goalQueries: GoalQueries,
    private val contributionQueries: GoalContributionQueries,
    private val linkQueries: IntegrationLinkQueries,
    private val debtQueries: DebtQueries,
    private val debtPaymentQueries: DebtPaymentQueries
) : AppDataRepository {

    override suspend fun wipeAll(): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                accountQueries.transaction { deleteAllRows() }
            }
        }

    /** Must run inside a transaction: restoring a backup wipes and fills the tables in a single one. */
    fun deleteAllRows() {
        // Children first so foreign keys never dangle: rows referencing goal/account/type
        // go before the rows they reference.
        contributionQueries.deleteAll()
        debtPaymentQueries.deleteAll()
        debtQueries.deleteAll()
        linkQueries.deleteAll()
        transactionQueries.deleteAll()
        transferQueries.deleteAll()
        goalQueries.deleteAll()
        typeQueries.deleteAll()
        accountQueries.deleteAll()
    }
}
