package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.FuelLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FuelLogDao {
    @Query(
        """
        SELECT * FROM fuel_logs
        WHERE vehicle_id = :vehicleId
        ORDER BY recorded_at DESC, created_at DESC
        """
    )
    fun observeByVehicleDesc(vehicleId: String): Flow<List<FuelLogEntity>>

    @Query(
        """
        SELECT * FROM fuel_logs
        WHERE vehicle_id = :vehicleId
        ORDER BY recorded_at ASC, created_at ASC
        """
    )
    suspend fun getAllByVehicleAsc(vehicleId: String): List<FuelLogEntity>

    @Query("SELECT * FROM fuel_logs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FuelLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: FuelLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<FuelLogEntity>)

    @Query("DELETE FROM fuel_logs WHERE id = :id")
    suspend fun deleteById(id: String)
}
