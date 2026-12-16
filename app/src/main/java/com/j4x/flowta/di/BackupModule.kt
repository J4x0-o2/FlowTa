package com.j4x.flowta.di

import android.content.Context
import com.j4x.flowta.feature.backup.data.FileRestoreJournal
import com.j4x.flowta.feature.backup.domain.RestoreJournal
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object BackupModule {

    /** Outside Android's cloud backup: these copies only make sense on this phone. */
    @Provides @Singleton
    fun provideRestoreJournal(@ApplicationContext context: Context): RestoreJournal =
        FileRestoreJournal(File(context.noBackupFilesDir, "restore"))
}
