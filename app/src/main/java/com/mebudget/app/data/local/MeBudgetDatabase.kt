package com.mebudget.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        ExchangeRateEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class MeBudgetDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun exchangeRateDao(): ExchangeRateDao

    companion object {
        private const val DATABASE_NAME = "mebudget.db"

        val DEFAULT_CATEGORIES: List<CategoryEntity> = listOf(
            CategoryEntity(
                name = "University",
                keywords = "uni,university,canteen,tuition,books,جامعہ",
                monthlyLimit = null,
                colorHex = "#4CAF50"
            ),
            CategoryEntity(
                name = "Football / Sports",
                keywords = "football,futsal,sports,gym,match,turf",
                monthlyLimit = null,
                colorHex = "#2196F3"
            ),
            CategoryEntity(
                name = "Petrol",
                keywords = "petrol,fuel,gas,bike,car,پٹرول",
                monthlyLimit = null,
                colorHex = "#FF9800"
            ),
            CategoryEntity(
                name = "Leisure",
                keywords = "leisure,coffee,snacks,hangout,movie,outing",
                monthlyLimit = null,
                colorHex = "#9C27B0"
            )
        )

        fun create(context: Context): MeBudgetDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                MeBudgetDatabase::class.java,
                DATABASE_NAME
            ).build()
    }
}
