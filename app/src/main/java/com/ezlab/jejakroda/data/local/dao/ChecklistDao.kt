package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.ChecklistItemEntity
import com.ezlab.jejakroda.data.local.entity.VehicleChecklistEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChecklistDao {
    @Query(
        """
        SELECT * FROM vehicle_checklists
        WHERE vehicle_id = :vehicleId
        ORDER BY checked_date DESC, created_at DESC
        """
    )
    fun observeChecklistsByVehicle(vehicleId: String): Flow<List<VehicleChecklistEntity>>

    @Query(
        """
        SELECT ci.* FROM checklist_items ci
        INNER JOIN vehicle_checklists vc ON vc.id = ci.checklist_id
        WHERE vc.vehicle_id = :vehicleId
        ORDER BY ci.sort_order ASC
        """
    )
    fun observeItemsByVehicle(vehicleId: String): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklist(checklist: VehicleChecklistEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE checklist_id = :checklistId")
    suspend fun deleteItemsByChecklistId(checklistId: String)

    @Query("DELETE FROM vehicle_checklists WHERE id = :id")
    suspend fun deleteChecklistById(id: String)
}
