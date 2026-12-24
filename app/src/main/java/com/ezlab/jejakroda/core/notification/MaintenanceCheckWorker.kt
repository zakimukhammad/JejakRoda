package com.ezlab.jejakroda.core.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase

class MaintenanceCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val evaluateAndDispatchRemindersUseCase: EvaluateAndDispatchRemindersUseCase,
    private val logger: AppLogger
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val sent = evaluateAndDispatchRemindersUseCase()
            logger.i(TAG, "Evaluasi perawatan berkala selesai. Notifikasi dikirim: $sent")
            Result.success()
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menjalankan MaintenanceCheckWorker", t)
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "jejak_roda_maintenance_check"
        private const val TAG = "MaintenanceCheckWorker"
        private const val MAX_RETRIES = 3
    }
}
