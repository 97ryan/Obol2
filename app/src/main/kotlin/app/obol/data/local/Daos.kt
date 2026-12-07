package app.obol.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date_epoch_day DESC, created_at DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE date_epoch_day BETWEEN :startDay AND :endDay " +
            "ORDER BY date_epoch_day DESC, created_at DESC",
    )
    fun observeBetween(startDay: Long, endDay: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT * FROM transactions")
    suspend fun getAll(): List<TransactionEntity>

    @Upsert
    suspend fun upsert(entity: TransactionEntity): Long

    @Insert
    suspend fun insertAll(entities: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order, name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY sort_order")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT COALESCE(MAX(sort_order), -1) FROM categories")
    suspend fun maxSortOrder(): Int

    @Upsert
    suspend fun upsert(entity: CategoryEntity): Long

    @Insert
    suspend fun insertAll(entities: List<CategoryEntity>)

    @Query("UPDATE categories SET is_hidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface PeriodicExpenseDao {
    @Query("SELECT * FROM periodic_expenses ORDER BY end_epoch_day IS NOT NULL, name COLLATE NOCASE")
    fun observeAll(): Flow<List<PeriodicExpenseEntity>>

    @Query("SELECT * FROM periodic_expenses WHERE id = :id")
    suspend fun getById(id: Long): PeriodicExpenseEntity?

    @Query("SELECT * FROM periodic_expenses")
    suspend fun getAll(): List<PeriodicExpenseEntity>

    @Upsert
    suspend fun upsert(entity: PeriodicExpenseEntity): Long

    @Insert
    suspend fun insertAll(entities: List<PeriodicExpenseEntity>)

    @Query("UPDATE periodic_expenses SET last_purchase_epoch_day = :epochDay WHERE id = :id")
    suspend fun setLastPurchase(id: Long, epochDay: Long)

    @Query("DELETE FROM periodic_expenses WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM periodic_expenses")
    suspend fun deleteAll()
}
