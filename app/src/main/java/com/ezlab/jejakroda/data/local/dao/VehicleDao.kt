package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ezlab.jejakroda.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query(
        """
        SELECT * FROM vehicles
        WHERE (:includeArchived = 1 OR is_archived = 0)
        ORDER BY is_archived ASC, is_primary DESC, name ASC
        """
    )
    fun observeVehicles(includeArchived: Boolean): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId LIMIT 1")
    fun observeVehicleById(vehicleId: String): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE id = :vehicleId LIMIT 1")
    suspend fun getById(vehicleId: String): VehicleEntity?

    @Query("SELECT COUNT(*) FROM vehicles WHERE is_archived = 0")
    suspend fun countActiveVehicles(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(vehicle: VehicleEntity)

    @Update
    suspend fun update(vehicle: VehicleEntity)

    @Query("UPDATE vehicles SET is_primary = 0 WHERE is_primary = 1")
    suspend fun clearAllPrimary()

    @Query("UPDATE vehicles SET is_primary = 1, updated_at = :updatedAt WHERE id = :vehicleId")
    suspend fun markPrimary(vehicleId: String, updatedAt: Long)

    @Query("UPDATE vehicles SET is_archived = :archived, is_primary = CASE WHEN :archived = 1 THEN 0 ELSE is_primary END, updated_at = :updatedAt WHERE id = :vehicleId")
    suspend fun setArchived(vehicleId: String, archived: Boolean, updatedAt: Long)

    @Query("UPDATE vehicles SET current_odometer_km = :currentOdometerKm, current_cumulative_km = :currentCumulativeKm, updated_at = :updatedAt WHERE id = :vehicleId")
    suspend fun updateCurrentOdometer(
        vehicleId: String,
        currentOdometerKm: Double,
        currentCumulativeKm: Double,
        updatedAt: Long
    )

    @Query("DELETE FROM vehicles WHERE id = :vehicleId")
    suspend fun deleteById(vehicleId: String): Int
}
