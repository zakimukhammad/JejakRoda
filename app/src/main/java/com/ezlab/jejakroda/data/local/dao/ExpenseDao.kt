package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ezlab.jejakroda.data.local.entity.ExpenseEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE service_record_id = :serviceRecordId LIMIT 1")
    suspend fun getByServiceRecordId(serviceRecordId: String): ExpenseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE service_record_id = :serviceRecordId")
    suspend fun deleteByServiceRecordId(serviceRecordId: String)

    @Query(
        """
        SELECT COALESCE(SUM(amount), 0.0) FROM expenses
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
          AND expense_date BETWEEN :startDate AND :endDate
        """
    )
    fun observeTotalAmountBetween(
        vehicleId: String?,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<Double>
}
