package com.mebudget.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExchangeRateDao {
    @Query("SELECT * FROM exchange_rates WHERE cycleKey = :cycleKey ORDER BY fromCurrency ASC")
    fun observeRatesForCycle(cycleKey: String): Flow<List<ExchangeRateEntity>>

    @Query(
        "SELECT * FROM exchange_rates WHERE cycleKey = :cycleKey AND fromCurrency = :fromCurrency LIMIT 1"
    )
    suspend fun getRate(cycleKey: String, fromCurrency: String): ExchangeRateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rate: ExchangeRateEntity)
}
