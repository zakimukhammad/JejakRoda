package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.BackupFormat
import com.ezlab.jejakroda.domain.model.BackupSummary
import com.ezlab.jejakroda.domain.model.RestoreMode
import com.ezlab.jejakroda.domain.model.RestoreResult

interface BackupRepository {
    suspend fun getLocalDataSummary(): BackupSummary
    suspend fun exportBackup(destinationUriString: String, format: BackupFormat): AppResult<BackupSummary>
    suspend fun inspectBackup(sourceUriString: String): AppResult<BackupSummary>
    suspend fun restoreBackup(sourceUriString: String, mode: RestoreMode): AppResult<RestoreResult>
}
