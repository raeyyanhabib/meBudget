package com.mebudget.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,                  // e.g., "University", "Sports", "Travelling", "Groceries"
    val keywords: String,              // comma-separated: "uni,university,canteen,جامعہ"
    val monthlyLimit: Double? = null,  // optional category cap
    val colorHex: String               // e.g., "#6F4E37"
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("timestamp"), Index("categoryId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,                  // "EXPENSE" | "ALLOWANCE"
    val amount: Double,                // original amount
    val currencyCode: String,          // e.g., "PKR", "USD"
    val categoryId: Int?,              // null if uncategorized
    val rawText: String,               // original or autocorrected text
    val note: String,                  // cleaned note
    val timestamp: Long                // epoch millis
)

@Entity(tableName = "exchange_rates", primaryKeys = ["cycleKey", "fromCurrency"])
data class ExchangeRateEntity(
    val cycleKey: String,              // e.g., "2026-12"
    val fromCurrency: String,          // e.g., "USD"
    val toDefaultRate: Double          // e.g., 278.5
)

@Entity(
    tableName = "loans",
    indices = [Index("timestamp"), Index("isReturned")]
)
data class LoanEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val personName: String,            // e.g., "Ali"
    val amount: Double,                // loaned amount
    val currencyCode: String,          // e.g., "PKR", "USD"
    val note: String,                  // cleaned note / original entry
    val timestamp: Long,               // epoch millis when loan was recorded
    val isReturned: Boolean = false,   // checklist completion status
    val returnedAt: Long? = null,      // epoch millis when marked received/returned
    val direction: String = LoanDirection.GIVEN // "GIVEN" (lent) | "TAKEN" (borrowed)
)

@Entity(
    tableName = "deleted_transactions",
    indices = [Index("deletedAt")]
)
data class DeletedTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val originalId: Int,
    val type: String,                  // "EXPENSE" | "ALLOWANCE"
    val amount: Double,
    val currencyCode: String,
    val categoryId: Int?,
    val categoryName: String?,
    val rawText: String,
    val note: String,
    val timestamp: Long,
    val deletedAt: Long
)
