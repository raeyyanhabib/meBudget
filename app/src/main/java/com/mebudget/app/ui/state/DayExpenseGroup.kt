package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.TransactionEntity

/** Single day bucket used to render sticky date sections inside [AllExpensesScreen]. */
@Immutable
data class DayExpenseGroup(
    val dateEpochDay: Long,
    val headerLabel: String,
    val transactions: List<TransactionEntity>
)
