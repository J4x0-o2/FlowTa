package com.j4x.flowta.di

import com.j4x.flowta.feature.accounts.data.repository.AccountRepositoryImpl
import com.j4x.flowta.feature.accounts.domain.repository.AccountRepository
import com.j4x.flowta.feature.accounts.data.repository.AccountResetRepositoryImpl
import com.j4x.flowta.feature.accounts.domain.repository.AccountResetRepository
import com.j4x.flowta.feature.backup.data.BackupRepositoryImpl
import com.j4x.flowta.feature.backup.data.DocumentBackupFiles
import com.j4x.flowta.feature.backup.domain.BackupFiles
import com.j4x.flowta.feature.backup.domain.BackupRepository
import com.j4x.flowta.feature.debts.data.repository.DebtRepositoryImpl
import com.j4x.flowta.feature.debts.domain.repository.DebtRepository
import com.j4x.flowta.feature.goals.data.repository.GoalRepositoryImpl
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import com.j4x.flowta.feature.history.data.repository.HistoryRepositoryImpl
import com.j4x.flowta.feature.history.domain.repository.HistoryRepository
import com.j4x.flowta.feature.metrics.data.repository.MetricsRepositoryImpl
import com.j4x.flowta.feature.metrics.domain.repository.MetricsRepository
import com.j4x.flowta.feature.profile.data.repository.ProfileRepositoryImpl
import com.j4x.flowta.feature.profile.domain.repository.ProfileRepository
import com.j4x.flowta.feature.settings.data.repository.AppDataRepositoryImpl
import com.j4x.flowta.feature.settings.data.repository.SettingsRepositoryImpl
import com.j4x.flowta.feature.settings.domain.repository.AppDataRepository
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import com.j4x.flowta.feature.transactions.data.repository.TransactionRepositoryImpl
import com.j4x.flowta.feature.transactions.domain.repository.TransactionRepository
import com.j4x.flowta.feature.transfers.data.repository.TransferRepositoryImpl
import com.j4x.flowta.feature.transfers.domain.repository.TransferRepository
import com.j4x.flowta.feature.types.data.repository.TransactionTypeRepositoryImpl
import com.j4x.flowta.feature.types.domain.repository.TransactionTypeRepository
import com.j4x.flowta.feature.integration.data.repository.ExternalIncomeRepositoryImpl
import com.j4x.flowta.feature.integration.data.repository.IntegrationLinkRepositoryImpl
import com.j4x.flowta.feature.integration.domain.repository.ExternalIncomeRepository
import com.j4x.flowta.feature.integration.domain.repository.IntegrationLinkRepository
import com.j4x.flowta.feature.integration.presentation.AppLabelResolver
import com.j4x.flowta.feature.integration.presentation.PackageManagerAppLabelResolver
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindTransactionRepository(impl: TransactionRepositoryImpl): TransactionRepository

    @Binds @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds @Singleton
    abstract fun bindAccountResetRepository(impl: AccountResetRepositoryImpl): AccountResetRepository

    @Binds @Singleton
    abstract fun bindTransferRepository(impl: TransferRepositoryImpl): TransferRepository

    @Binds @Singleton
    abstract fun bindGoalRepository(impl: GoalRepositoryImpl): GoalRepository

    @Binds @Singleton
    abstract fun bindDebtRepository(impl: DebtRepositoryImpl): DebtRepository

    @Binds @Singleton
    abstract fun bindMetricsRepository(impl: MetricsRepositoryImpl): MetricsRepository

    @Binds @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds @Singleton
    abstract fun bindTransactionTypeRepository(impl: TransactionTypeRepositoryImpl): TransactionTypeRepository

    @Binds @Singleton
    abstract fun bindHistoryRepository(impl: HistoryRepositoryImpl): HistoryRepository

    @Binds @Singleton
    abstract fun bindAppDataRepository(impl: AppDataRepositoryImpl): AppDataRepository

    @Binds @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository

    @Binds @Singleton
    abstract fun bindBackupFiles(impl: DocumentBackupFiles): BackupFiles

    @Binds @Singleton
    abstract fun bindIntegrationLinkRepository(impl: IntegrationLinkRepositoryImpl): IntegrationLinkRepository

    @Binds @Singleton
    abstract fun bindExternalIncomeRepository(impl: ExternalIncomeRepositoryImpl): ExternalIncomeRepository

    @Binds @Singleton
    abstract fun bindAppLabelResolver(impl: PackageManagerAppLabelResolver): AppLabelResolver
}
