package com.ezlab.jejakroda.domain.usecase.backup

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DateTimeProvider
import com.ezlab.jejakroda.domain.model.BackupFormat
import com.ezlab.jejakroda.domain.model.BackupSummary
import com.ezlab.jejakroda.domain.model.RestoreMode
import com.ezlab.jejakroda.domain.model.RestoreResult
import com.ezlab.jejakroda.domain.repository.BackupRepository
import com.ezlab.jejakroda.domain.repository.NotificationDispatcher
import com.ezlab.jejakroda.domain.repository.NotificationRepository
import com.ezlab.jejakroda.domain.repository.PreferencesRepository
import com.ezlab.jejakroda.domain.usecase.notification.EvaluateAndDispatchRemindersUseCase

class GetLocalBackupSummaryUseCase(
    private val backupRepository: BackupRepository
) {
    suspend operator fun invoke(): BackupSummary = backupRepository.getLocalDataSummary()
}

class ExportBackupUseCase(
    private val backupRepository: BackupRepository,
    private val preferencesRepository: PreferencesRepository,
    private val dateTimeProvider: DateTimeProvider
) {
    suspend operator fun invoke(
        destinationUriString: String,
        format: BackupFormat
    ): AppResult<BackupSummary> {
        val result = backupRepository.exportBackup(destinationUriString, format)
        if (result is AppResult.Success) {
            preferencesRepository.recordLastBackup(
                timestampMillis = dateTimeProvider.nowMillis(),
                format = format.name
            )
        }
        return result
    }
}

class InspectBackupUseCase(
    private val backupRepository: BackupRepository
) {
    suspend operator fun invoke(sourceUriString: String): AppResult<BackupSummary> =
        backupRepository.inspectBackup(sourceUriString)
}

class RestoreBackupUseCase(
    private val backupRepository: BackupRepository,
    private val notificationRepository: NotificationRepository,
    private val notificationDispatcher: NotificationDispatcher,
    private val evaluateAndDispatchRemindersUseCase: EvaluateAndDispatchRemindersUseCase
) {
    suspend operator fun invoke(
        sourceUriString: String,
        mode: RestoreMode
    ): AppResult<RestoreResult> {
        val result = backupRepository.restoreBackup(sourceUriString, mode)
        if (result is AppResult.Success) {
            // PostRestoreSync: bersihkan log notifikasi lama, jadwalkan ulang WorkManager, & evaluasi ulang
            notificationRepository.clearAllDispatchLogs()
            val settings = notificationRepository.getGlobalSettings()
            notificationDispatcher.schedulePeriodicCheck(settings.preferredHour, settings.preferredMinute)
            runCatching { evaluateAndDispatchRemindersUseCase() }
        }
        return result
    }
}
