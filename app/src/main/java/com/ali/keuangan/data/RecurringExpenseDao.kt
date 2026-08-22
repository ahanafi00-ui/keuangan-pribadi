package com.ali.keuangan.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringExpenseDao {
    @Query("SELECT * FROM recurring_expenses ORDER BY dueDay")
    fun getAll(): Flow<List<RecurringExpense>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: RecurringExpense): Long

    @Update
    suspend fun update(item: RecurringExpense)

    @Delete
    suspend fun delete(item: RecurringExpense)
}
