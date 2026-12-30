package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.domain.cycle.BillingCycle
import com.mebudget.app.ui.BudgetSubTab
import com.mebudget.app.ui.CategorySpendSummary

/** Selected cycle spending, category summaries, exchange rates, loans, and reminder state for [SummaryScreen]. */
@Immutable
data class BudgetUiState(
    val budgetSubTab: BudgetSubTab = BudgetSubTab.EXPENSES,
    val defaultCurrency: String = "PKR",
    val recentCyclesOldestFirst: List<BillingCycle> = emptyList(),
    val selectedCycleKey: String = "",
    val selectedCycleSpent: Double = 0.0,
    val selectedCycleAllowances: Double = 0.0,
    val selectedCycleNetRemaining: Double = 0.0,
    val selectedCycleCategorySpends: List<CategorySpendSummary> = emptyList(),
    val selectedCycleUncategorizedSpent: Double = 0.0,
    val selectedCycleForeignCurrencies: List<String> = emptyList(),
    val selectedCycleRates: Map<String, Double> = emptyMap(),
    val loans: List<LoanEntity> = emptyList(),
    val activeLoanCount: Int = 0,
    val settledLoanCount: Int = 0,
    val toReceiveByCurrency: Map<String, Double> = emptyMap(),
    val toGiveBackByCurrency: Map<String, Double> = emptyMap(),
    val openToReceiveCount: Int = 0,
    val openToGiveBackCount: Int = 0,
    val showResetDayLoanReminder: Boolean = false,
    val reminderCycleKey: String = ""
)
