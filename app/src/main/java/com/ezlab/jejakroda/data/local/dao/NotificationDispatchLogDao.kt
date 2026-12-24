package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.NotificationDispatchLogEntity

@Dao
interface NotificationDispatchLogDao {
    @Query("SELECT * FROM notification_dispatch_logs WHERE dedup_key = :dedupKey LIMIT 1")
    suspend fun getByKey(dedupKey: String): NotificationDispatchLogEntity?

    @Query("SELECT * FROM notification_dispatch_logs WHERE target_id = :targetId")
    suspend fun getByTarget(targetId: String): List<NotificationDispatchLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: NotificationDispatchLogEntity)

    @Query("UPDATE notification_dispatch_logs SET snoozed_until = :snoozedUntil WHERE target_id = :targetId")
    suspend fun updateSnoozeByTarget(targetId: String, snoozedUntil: Long): Int

    @Query("DELETE FROM notification_dispatch_logs WHERE target_id = :targetId")
    suspend fun deleteByTarget(targetId: String)

    @Query("DELETE FROM notification_dispatch_logs")
    suspend fun deleteAll()
}
