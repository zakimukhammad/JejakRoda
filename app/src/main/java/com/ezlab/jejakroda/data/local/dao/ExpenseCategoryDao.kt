package com.ezlab.jejakroda.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.ezlab.jejakroda.data.local.entity.ExpenseCategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseCategoryDao {
    @Query("SELECT * FROM expense_categories WHERE is_archived = 0 ORDER BY sort_order ASC, name ASC")
    fun observeActiveCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories ORDER BY sort_order ASC, name ASC")
    fun observeAllCategories(): Flow<List<ExpenseCategoryEntity>>

    @Query("SELECT * FROM expense_categories WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExpenseCategoryEntity?

    @Query("SELECT * FROM expense_categories WHERE code = :code LIMIT 1")
    suspend fun getByCode(code: String): ExpenseCategoryEntity?

    @Query("SELECT COALESCE(MAX(sort_order), 0) FROM expense_categories")
    suspend fun getMaxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(categories: List<ExpenseCategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: ExpenseCategoryEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(category: ExpenseCategoryEntity)

    @Update
    suspend fun update(category: ExpenseCategoryEntity)

    @Query("UPDATE expense_categories SET is_archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("DELETE FROM expense_categories WHERE id = :id AND is_system_default = 0")
    suspend fun deleteCustomById(id: String)
}
