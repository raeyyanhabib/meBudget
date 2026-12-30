package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.TransactionEntity

/** Cycle totals and Today/Yesterday entry lists observed only by [HomeScreen]. */
@Immutable
data class HomeUiState(
    val defaultCurrency: String = "PKR",
    val firstLaunchDayOfMonth: Int? = null,
    val currentCycleSpent: Double = 0.0,
    val currentCycleAllowances: Double = 0.0,
    val currentCycleNetRemaining: Double = 0.0,
    val todayTransactions: List<TransactionEntity> = emptyList(),
    val yesterdayTransactions: List<TransactionEntity> = emptyList(),
    val hasPastTransactions: Boolean = false,
    val showMidMonthCyclePrompt: Boolean = false
)
