package com.ezlab.jejakroda.data.repository

import com.ezlab.jejakroda.core.common.AppError
import com.ezlab.jejakroda.core.common.AppLogger
import com.ezlab.jejakroda.core.common.AppResult
import com.ezlab.jejakroda.core.common.DispatcherProvider
import com.ezlab.jejakroda.data.local.dao.NotificationDispatchLogDao
import com.ezlab.jejakroda.data.local.dao.NotificationSettingDao
import com.ezlab.jejakroda.data.local.entity.NotificationDispatchLogEntity
import com.ezlab.jejakroda.data.mapper.toDomain
import com.ezlab.jejakroda.data.mapper.toEntity
import com.ezlab.jejakroda.domain.maintenance.NotificationDeduplicator
import com.ezlab.jejakroda.domain.model.NotificationDispatchLog
import com.ezlab.jejakroda.domain.model.NotificationSetting
import com.ezlab.jejakroda.domain.model.NotificationType
import com.ezlab.jejakroda.domain.repository.NotificationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class NotificationRepositoryImpl(
    private val settingDao: NotificationSettingDao,
    private val dispatchLogDao: NotificationDispatchLogDao,
    private val deduplicator: NotificationDeduplicator,
    private val dispatchers: DispatcherProvider,
    private val logger: AppLogger
) : NotificationRepository {

    override fun observeGlobalSettings(): Flow<NotificationSetting> {
        return settingDao.observeById(NotificationSetting.GLOBAL_DEFAULT_ID).map { entity ->
            entity?.toDomain() ?: NotificationSetting()
        }
    }

    override suspend fun getGlobalSettings(): NotificationSetting = withContext(dispatchers.io) {
        settingDao.getById(NotificationSetting.GLOBAL_DEFAULT_ID)?.toDomain() ?: NotificationSetting()
    }

    override suspend fun saveSettings(setting: NotificationSetting): AppResult<Unit> =
        withContext(dispatchers.io) {
            try {
                settingDao.upsert(setting.toEntity())
                AppResult.Success(Unit)
            } catch (t: Throwable) {
                logger.e(TAG, "Gagal menyimpan pengaturan notifikasi", t)
                AppResult.Error(AppError.Unexpected(t))
            }
        }

    override suspend fun getDispatchLog(dedupKey: String): NotificationDispatchLog? =
        withContext(dispatchers.io) {
            dispatchLogDao.getByKey(dedupKey)?.toDomain()
        }

    override suspend fun recordDispatch(log: NotificationDispatchLog) = withContext(dispatchers.io) {
        dispatchLogDao.upsert(log.toEntity())
    }

    override suspend fun snoozeTarget(
        vehicleId: String,
        targetId: String,
        snoozedUntilMillis: Long
    ): AppResult<Unit> = withContext(dispatchers.io) {
        try {
            val updatedRows = dispatchLogDao.updateSnoozeByTarget(targetId, snoozedUntilMillis)
            if (updatedRows == 0) {
                dispatchLogDao.upsert(
                    NotificationDispatchLogEntity(
                        dedupKey = "SNOOZE:$vehicleId:$targetId",
                        vehicleId = vehicleId,
                        notificationType = NotificationType.MAINTENANCE,
                        targetId = targetId,
                        lastNotifiedStatus = "SNOOZED",
                        lastDispatchedAt = System.currentTimeMillis(),
                        snoozedUntil = snoozedUntilMillis,
                        notificationId = deduplicator.stableNotificationId(targetId)
                    )
                )
            }
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            logger.e(TAG, "Gagal menunda pengingat $targetId", t)
            AppResult.Error(AppError.Unexpected(t))
        }
    }

    override suspend fun clearDispatchLogsForTarget(targetId: String) = withContext(dispatchers.io) {
        dispatchLogDao.deleteByTarget(targetId)
    }

    override suspend fun clearAllDispatchLogs() = withContext(dispatchers.io) {
        dispatchLogDao.deleteAll()
    }

    companion object {
        private const val TAG = "NotificationRepository"
    }
}
