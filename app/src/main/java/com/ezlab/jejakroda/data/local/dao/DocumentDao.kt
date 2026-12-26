package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.VehicleDocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query(
        """
        SELECT * FROM vehicle_documents
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY expiry_date ASC, updated_at DESC
        """
    )
    fun observeDocuments(vehicleId: String?): Flow<List<VehicleDocumentEntity>>

    @Query("SELECT * FROM vehicle_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VehicleDocumentEntity?

    @Query("SELECT * FROM vehicle_documents WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<VehicleDocumentEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(document: VehicleDocumentEntity)

    @Query("DELETE FROM vehicle_documents WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM vehicle_documents WHERE vehicle_id = :vehicleId")
    fun observeCountByVehicle(vehicleId: String): Flow<Int>
}
