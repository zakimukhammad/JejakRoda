package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.MaintenanceLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceLogDao {
    @Query("SELECT * FROM maintenance_logs WHERE schedule_id = :scheduleId ORDER BY performed_date DESC, created_at DESC")
    fun observeBySchedule(scheduleId: String): Flow<List<MaintenanceLogEntity>>

    @Query("SELECT * FROM maintenance_logs WHERE vehicle_id = :vehicleId ORDER BY performed_date DESC, created_at DESC")
    fun observeByVehicle(vehicleId: String): Flow<List<MaintenanceLogEntity>>

    @Query(
        """
        SELECT * FROM maintenance_logs
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
        ORDER BY performed_date DESC, created_at DESC
        """
    )
    fun observeByVehicleOrAll(vehicleId: String?): Flow<List<MaintenanceLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: MaintenanceLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<MaintenanceLogEntity>)
}
