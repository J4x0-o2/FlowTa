package com.j4x.flowta.di

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.j4x.flowta.database.AccountQueries
import com.j4x.flowta.database.DebtPaymentQueries
import com.j4x.flowta.database.DebtQueries
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.database.GoalContributionQueries
import com.j4x.flowta.database.GoalQueries
import com.j4x.flowta.database.IntegrationLinkQueries
import com.j4x.flowta.database.InternalTransferQueries
import com.j4x.flowta.database.TransactionQueries
import com.j4x.flowta.database.TransactionTypeQueries
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Replaces [DatabaseModule] with an in-memory database (name = null): real app data is never touched. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {

    @Provides @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FlowTaDatabase =
        FlowTaDatabase(AndroidSqliteDriver(FlowTaDatabase.Schema, context, null))

    @Provides @Singleton
    fun provideAccountQueries(db: FlowTaDatabase): AccountQueries = db.accountQueries

    @Provides @Singleton
    fun provideTransactionQueries(db: FlowTaDatabase): TransactionQueries = db.transactionQueries

    @Provides @Singleton
    fun provideTransactionTypeQueries(db: FlowTaDatabase): TransactionTypeQueries = db.transactionTypeQueries

    @Provides @Singleton
    fun provideInternalTransferQueries(db: FlowTaDatabase): InternalTransferQueries = db.internalTransferQueries

    @Provides @Singleton
    fun provideGoalQueries(db: FlowTaDatabase): GoalQueries = db.goalQueries

    @Provides @Singleton
    fun provideGoalContributionQueries(db: FlowTaDatabase): GoalContributionQueries = db.goalContributionQueries

    @Provides @Singleton
    fun provideDebtQueries(db: FlowTaDatabase): DebtQueries = db.debtQueries

    @Provides @Singleton
    fun provideDebtPaymentQueries(db: FlowTaDatabase): DebtPaymentQueries = db.debtPaymentQueries

    @Provides @Singleton
    fun provideIntegrationLinkQueries(db: FlowTaDatabase): IntegrationLinkQueries = db.integrationLinkQueries
}
