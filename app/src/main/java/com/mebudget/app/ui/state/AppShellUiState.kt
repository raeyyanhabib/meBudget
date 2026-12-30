package com.mebudget.app.ui.state

import androidx.compose.runtime.Immutable
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.prefs.UserSettings
import com.mebudget.app.ui.AppTab
import com.mebudget.app.ui.EditableDraft
import com.mebudget.app.ui.SnackbarNotice

/** Root navigation, modal dialog, theme/settings, and snackbar state observed by [MainActivity]. */
@Immutable
data class AppShellUiState(
    val isReady: Boolean = false,
    val activeTab: AppTab = AppTab.LOG,
    val showTemplatesScreen: Boolean = false,
    val showAllExpensesScreen: Boolean = false,
    val showPrivacyScreen: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Int, CategoryEntity> = emptyMap(),
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val showLoanDialog: Boolean = false,
    val editingLoan: LoanEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,
    val selectedCycleRates: Map<String, Double> = emptyMap(),
    val snackbarNotice: SnackbarNotice? = null
)
