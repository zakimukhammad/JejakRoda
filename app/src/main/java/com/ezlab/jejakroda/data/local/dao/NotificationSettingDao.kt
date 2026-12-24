package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.NotificationSettingEntity
import com.ezlab.jejakroda.domain.model.NotificationSetting
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationSettingDao {
    @Query("SELECT * FROM notification_settings WHERE id = :id LIMIT 1")
    fun observeById(id: String = NotificationSetting.GLOBAL_DEFAULT_ID): Flow<NotificationSettingEntity?>

    @Query("SELECT * FROM notification_settings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String = NotificationSetting.GLOBAL_DEFAULT_ID): NotificationSettingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NotificationSettingEntity)
}
