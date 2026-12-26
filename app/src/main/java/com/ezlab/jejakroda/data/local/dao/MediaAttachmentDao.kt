package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.MediaAttachmentEntity
import com.ezlab.jejakroda.domain.model.MediaOwnerType
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaAttachmentDao {
    @Query("SELECT * FROM media_attachments WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MediaAttachmentEntity?

    @Query("SELECT * FROM media_attachments WHERE vehicle_id = :vehicleId")
    suspend fun getAllByVehicle(vehicleId: String): List<MediaAttachmentEntity>

    @Query("SELECT * FROM media_attachments WHERE owner_type = :ownerType AND owner_id = :ownerId")
    suspend fun getByOwner(ownerType: MediaOwnerType, ownerId: String): List<MediaAttachmentEntity>

    @Query(
        """
        SELECT * FROM media_attachments
        WHERE owner_type = :ownerType
          AND (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY created_at DESC
        """
    )
    fun observeByOwnerType(
        ownerType: MediaOwnerType,
        vehicleId: String?
    ): Flow<List<MediaAttachmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attachment: MediaAttachmentEntity)

    @Query("DELETE FROM media_attachments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM media_attachments WHERE owner_type = :ownerType AND owner_id = :ownerId")
    suspend fun deleteByOwner(ownerType: MediaOwnerType, ownerId: String)
}
