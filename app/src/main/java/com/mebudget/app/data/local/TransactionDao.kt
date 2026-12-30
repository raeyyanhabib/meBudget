package com.mebudget.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query(
        "SELECT * FROM transactions WHERE timestamp >= :startMillis AND timestamp < :endMillis " +
            "ORDER BY timestamp DESC"
    )
    fun observeByRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query(
        "SELECT type, UPPER(currencyCode) AS currencyCode, SUM(amount) AS total " +
            "FROM transactions WHERE timestamp >= :startMillis AND timestamp < :endMillis " +
            "GROUP BY type, UPPER(currencyCode)"
    )
    fun observeCycleTotalsByCurrency(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CurrencyTypeTotal>>

    @Query(
        "SELECT categoryId, UPPER(currencyCode) AS currencyCode, SUM(amount) AS total " +
            "FROM transactions WHERE type = 'EXPENSE' AND timestamp >= :startMillis AND timestamp < :endMillis " +
            "GROUP BY categoryId, UPPER(currencyCode)"
    )
    fun observeCategoryTotalsByCurrency(
        startMillis: Long,
        endMillis: Long
    ): Flow<List<CategoryCurrencyTotal>>

    @Query("SELECT EXISTS(SELECT 1 FROM transactions WHERE timestamp < :beforeMillis)")
    fun observeHasTransactionsBefore(beforeMillis: Long): Flow<Boolean>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query(
        "SELECT EXISTS(SELECT 1 FROM transactions " +
            "WHERE timestamp = :timestamp AND amount = :amount AND rawText = :rawText)"
    )
    suspend fun existsDuplicate(timestamp: Long, amount: Double, rawText: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("SELECT id FROM transactions WHERE categoryId = :categoryId")
    suspend fun getIdsByCategory(categoryId: Int): List<Int>

    @Query("UPDATE transactions SET categoryId = :categoryId WHERE id IN (:transactionIds)")
    suspend fun reassignCategory(transactionIds: List<Int>, categoryId: Int)

    @Delete
    suspend fun delete(transaction: TransactionEntity)
}
