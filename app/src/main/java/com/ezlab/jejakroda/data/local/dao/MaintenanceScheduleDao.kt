package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.MaintenanceScheduleEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface MaintenanceScheduleDao {
    @Query("SELECT * FROM maintenance_schedules WHERE is_active = 1 ORDER BY custom_name ASC")
    fun observeAllActive(): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules WHERE vehicle_id = :vehicleId AND is_active = 1 ORDER BY custom_name ASC")
    fun observeActiveByVehicle(vehicleId: String): Flow<List<MaintenanceScheduleEntity>>

    @Query("SELECT * FROM maintenance_schedules WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<MaintenanceScheduleEntity?>

    @Query("SELECT * FROM maintenance_schedules WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MaintenanceScheduleEntity?

    @Query("SELECT * FROM maintenance_schedules WHERE vehicle_id = :vehicleId AND is_active = 1")
    suspend fun getActiveByVehicle(vehicleId: String): List<MaintenanceScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: MaintenanceScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(schedules: List<MaintenanceScheduleEntity>)

    @Query("UPDATE maintenance_schedules SET is_reminder_enabled = :enabled, updated_at = :updatedAt WHERE id = :id")
    suspend fun setReminderEnabled(id: String, enabled: Boolean, updatedAt: Long)

    @Query(
        """
        UPDATE maintenance_schedules
        SET last_done_odometer_km = :odometerKm,
            last_done_cumulative_km = :cumulativeKm,
            last_done_date = :doneDate,
            last_condition_status = COALESCE(:conditionStatus, last_condition_status),
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateLastDone(
        id: String,
        odometerKm: Double,
        cumulativeKm: Double,
        doneDate: LocalDate,
        conditionStatus: String?,
        updatedAt: Long
    )

    @Query("DELETE FROM maintenance_schedules WHERE id = :id")
    suspend fun deleteById(id: String): Int
}
