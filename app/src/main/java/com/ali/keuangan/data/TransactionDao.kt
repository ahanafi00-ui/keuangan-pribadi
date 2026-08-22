package com.ali.keuangan.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Hasil join transaksi + nama kategorinya, untuk ditampilkan di daftar. */
data class TransactionWithCategory(
    @Embedded val transaction: Transaction,
    val categoryName: String?
)

/** Total per kategori, dipakai untuk grafik ringkasan. */
data class CategoryTotal(
    val categoryName: String?,
    val total: Long
)

@Dao
interface TransactionDao {

    @Query(
        """
        SELECT t.*, c.name AS categoryName
        FROM transactions t
        LEFT JOIN categories c ON t.categoryId = c.id
        ORDER BY t.date DESC, t.id DESC
        """
    )
    fun getAllWithCategory(): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT t.*, c.name AS categoryName
        FROM transactions t
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE t.date BETWEEN :start AND :end
        ORDER BY t.date DESC, t.id DESC
        """
    )
    fun getInRangeWithCategory(start: Long, end: Long): Flow<List<TransactionWithCategory>>

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = :type AND date BETWEEN :start AND :end"
    )
    fun getTotalByType(type: TransactionType, start: Long, end: Long): Flow<Long>

    @Query(
        """
        SELECT c.name AS categoryName, COALESCE(SUM(t.amount), 0) AS total
        FROM transactions t
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE t.type = :type AND t.date BETWEEN :start AND :end
        GROUP BY t.categoryId
        ORDER BY total DESC
        """
    )
    fun getTotalsByCategory(type: TransactionType, start: Long, end: Long): Flow<List<CategoryTotal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAllForExport(): List<Transaction>
}
