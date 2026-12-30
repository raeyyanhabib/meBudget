package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable

/** Search query and off-main date-grouped history observed only while [AllExpensesScreen] is open. */
@Immutable
data class AllExpensesUiState(
    val searchQuery: String = "",
    val groupedDays: List<DayExpenseGroup> = emptyList(),
    val totalCount: Int = 0
)
