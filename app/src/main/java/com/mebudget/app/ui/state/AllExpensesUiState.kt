package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable

@Immutable
data class AllExpensesUiState(
    val searchQuery: String = "",
    val groupedDays: List<DayExpenseGroup> = emptyList(),
    val totalCount: Int = 0
)
