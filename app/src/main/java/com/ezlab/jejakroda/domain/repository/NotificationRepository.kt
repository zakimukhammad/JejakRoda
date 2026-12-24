package com.ezlab.jejakroda.domain.repository

import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.domain.model.NotificationCandidate
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationSetting
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun observeGlobalSettings(): Flow<NotificationSetting>
    suspend fun getGlobalSettings(): NotificationSetting
    suspend fun saveSettings(setting: NotificationSetting): AppResult<Unit>
    suspend fun getDispatchLog(dedupKey: String): NotificationDispatchLog?
    suspend fun recordDispatch(log: NotificationDispatchLog)
    suspend fun snoozeTarget(vehicleId: String, targetId: String, snoozedUntilMillis: Long): AppResult<Unit>
    suspend fun clearDispatchLogsForTarget(targetId: String)
    suspend fun clearAllDispatchLogs()
}

interface NotificationDispatcher {
    fun hasNotificationPermission(): Boolean
    fun dispatch(candidate: NotificationCandidate): Boolean
    fun schedulePeriodicCheck(preferredHour: Int, preferredMinute: Int)
}
