package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.MaintenanceComponentEntity
import com.ezlab.jejakroda.domain.model.VehicleType
import kotlinx.coroutines.flow.Flow

@Dao
interface MaintenanceComponentDao {
    @Query(
        """
        SELECT * FROM maintenance_components
        WHERE is_active = 1
          AND (:vehicleType IS NULL OR applicable_vehicle_type = :vehicleType OR applicable_vehicle_type IS NULL)
        ORDER BY is_system_template DESC, name ASC
        """
    )
    fun observeComponents(vehicleType: VehicleType?): Flow<List<MaintenanceComponentEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(components: List<MaintenanceComponentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(component: MaintenanceComponentEntity)
}
