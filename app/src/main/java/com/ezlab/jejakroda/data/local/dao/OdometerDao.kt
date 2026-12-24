package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ezlab.jejakroda.data.local.entity.OdometerLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OdometerDao {
    @Query("SELECT * FROM odometer_logs WHERE vehicle_id = :vehicleId ORDER BY recorded_at DESC, created_at DESC")
    fun observeByVehicle(vehicleId: String): Flow<List<OdometerLogEntity>>

    @Query("SELECT * FROM odometer_logs WHERE vehicle_id = :vehicleId ORDER BY recorded_at ASC, created_at ASC")
    suspend fun getByVehicleAsc(vehicleId: String): List<OdometerLogEntity>

    @Query("SELECT * FROM odometer_logs WHERE vehicle_id = :vehicleId ORDER BY recorded_at DESC, created_at DESC LIMIT 1")
    suspend fun getLatestForVehicle(vehicleId: String): OdometerLogEntity?

    @Query("SELECT * FROM odometer_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OdometerLogEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(log: OdometerLogEntity)

    @Update
    suspend fun updateAll(logs: List<OdometerLogEntity>)

    @Query("DELETE FROM odometer_logs WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
