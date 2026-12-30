package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.TransactionEntity

@Immutable
data class DayExpenseGroup(
    val dateEpochDay: Long,
    val headerLabel: String,
    val transactions: List<TransactionEntity>
)
