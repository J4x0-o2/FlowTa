package com.j4x.flowta.di

import com.j4x.flowta.feature.debts.data.work.AndroidDebtReminderNotifier
import com.j4x.flowta.feature.debts.data.work.WorkManagerDebtReminderScheduler
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderNotifier
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DebtReminderModule {

    @Binds @Singleton
    abstract fun bindScheduler(impl: WorkManagerDebtReminderScheduler): DebtReminderScheduler

    @Binds @Singleton
    abstract fun bindNotifier(impl: AndroidDebtReminderNotifier): DebtReminderNotifier
}
