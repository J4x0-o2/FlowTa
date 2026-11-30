package com.j4x.flowta.feature.accounts.domain.usecase

import com.j4x.flowta.feature.accounts.domain.repository.AccountRepository
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetTotalCapitalUseCase @Inject constructor(
    private val accounts: AccountRepository,
    private val goals: GoalRepository,
    private val settings: SettingsRepository
) {
    /** Accounts total, plus what goals hold when the "include goals" setting is on (the default). */
    operator fun invoke(): Flow<Double> =
        combine(
            accounts.getTotalBalance(),
            goals.getTotalSaved(),
            settings.getPreferences().map { it.includeGoalsInCapital }.distinctUntilChanged()
        ) { accountsTotal, goalsTotal, include ->
            if (include) accountsTotal + goalsTotal else accountsTotal
        }
}
