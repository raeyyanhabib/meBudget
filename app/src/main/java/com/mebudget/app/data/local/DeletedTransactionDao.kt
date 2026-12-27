package com.mebudget.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeletedTransactionDao {
    @Query("SELECT * FROM deleted_transactions ORDER BY deletedAt DESC LIMIT 10")
    fun observeRecent(): Flow<List<DeletedTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DeletedTransactionEntity): Long

    @Query("DELETE FROM deleted_transactions WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query(
        "DELETE FROM deleted_transactions WHERE id NOT IN " +
            "(SELECT id FROM deleted_transactions ORDER BY deletedAt DESC LIMIT 10)"
    )
    suspend fun trimToLastTen()
}
