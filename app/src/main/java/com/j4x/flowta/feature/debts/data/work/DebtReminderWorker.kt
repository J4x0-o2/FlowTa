package com.j4x.flowta.feature.debts.data.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class DebtReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val processor: DebtReminderProcessor
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val debtId = inputData.getString(KEY_DEBT_ID) ?: return Result.failure()
        processor.process(debtId)
        return Result.success()
    }

    companion object {
        const val KEY_DEBT_ID = "debt_id"
    }
}
