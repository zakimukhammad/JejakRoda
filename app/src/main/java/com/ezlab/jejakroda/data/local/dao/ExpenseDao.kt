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
    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE service_record_id = :serviceRecordId LIMIT 1")
    suspend fun getByServiceRecordId(serviceRecordId: String): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE fuel_log_id = :fuelLogId LIMIT 1")
    suspend fun getByFuelLogId(fuelLogId: String): ExpenseEntity?

    @Query(
        """
        SELECT * FROM expenses
        WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)
          AND (:categoryId IS NULL OR category_id = :categoryId)
          AND (:startDate IS NULL OR expense_date >= :startDate)
          AND (:endDate IS NULL OR expense_date <= :endDate)
        ORDER BY expense_date DESC, created_at DESC
        """
    )
    fun observeFiltered(
        vehicleId: String?,
        categoryId: String?,
        startDate: LocalDate?,
        endDate: LocalDate?
    ): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM expenses WHERE service_record_id = :serviceRecordId")
    suspend fun deleteByServiceRecordId(serviceRecordId: String)

    @Query("DELETE FROM expenses WHERE fuel_log_id = :fuelLogId")
    suspend fun deleteByFuelLogId(fuelLogId: String)

    @Query("SELECT COUNT(*) FROM expenses WHERE category_id = :categoryId")
    suspend fun countByCategoryId(categoryId: String): Int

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
