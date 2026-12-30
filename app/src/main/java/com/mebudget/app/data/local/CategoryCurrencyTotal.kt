package com.mebudget.app.data.local

/**
 * SQL projection returned by [TransactionDao.observeCategoryTotalsByCurrency].
 * Groups expense sums by category and currency for the Budget summary cards.
 */
data class CategoryCurrencyTotal(
    val categoryId: Int?,
    val currencyCode: String,
    val total: Double
)
