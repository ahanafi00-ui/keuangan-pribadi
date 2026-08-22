package com.ali.keuangan.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investments ORDER BY name")
    fun getAll(): Flow<List<Investment>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: Investment): Long

    @Update
    suspend fun update(item: Investment)

    @Delete
    suspend fun delete(item: Investment)
}
