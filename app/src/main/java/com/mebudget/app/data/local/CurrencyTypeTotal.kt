package com.mebudget.app.data.local

/**
 * SQL projection returned by [TransactionDao.observeCycleTotalsByCurrency].
 * Groups cycle totals by type (EXPENSE / ALLOWANCE) and currency without loading full rows.
 */
data class CurrencyTypeTotal(
    val type: String,
    val currencyCode: String,
    val total: Double
)
