package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.ezlab.jejakroda.data.local.entity.ServiceRecordEntity
import com.ezlab.jejakroda.data.local.entity.ServiceRecordItemEntity
import kotlinx.coroutines.flow.Flow

data class ServiceRecordWithItems(
    @Embedded val record: ServiceRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "service_record_id"
    )
    val items: List<ServiceRecordItemEntity>
)

@Dao
interface ServiceDao {
    @Transaction
    @Query("SELECT * FROM service_records ORDER BY service_date DESC, created_at DESC")
    fun observeAllWithItems(): Flow<List<ServiceRecordWithItems>>

    @Transaction
    @Query("SELECT * FROM service_records WHERE vehicle_id = :vehicleId ORDER BY service_date DESC, created_at DESC")
    fun observeByVehicleWithItems(vehicleId: String): Flow<List<ServiceRecordWithItems>>

    @Transaction
    @Query("SELECT * FROM service_records WHERE id = :id LIMIT 1")
    fun observeByIdWithItems(id: String): Flow<ServiceRecordWithItems?>

    @Transaction
    @Query("SELECT * FROM service_records WHERE id = :id LIMIT 1")
    suspend fun getByIdWithItems(id: String): ServiceRecordWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: ServiceRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<ServiceRecordItemEntity>)

    @Query("DELETE FROM service_record_items WHERE service_record_id = :serviceRecordId")
    suspend fun deleteItemsByServiceRecord(serviceRecordId: String)

    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun deleteRecordById(id: String): Int
}
