package com.mebudget.app.ui.summary

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.ui.BudgetSubTab
import com.mebudget.app.ui.CategorySpendSummary
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.MeBudgetUiState
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetMonoStyles

/**
 * Latte & Espresso Monthly Summary (Budget) screen.
 * Houses the discreet Expenses | Loans sub-option so Loans stays tucked away
 * inside Budget rather than cluttering the main Log screen or bottom bar.
 */
@Composable
fun SummaryScreen(
    uiState: MeBudgetUiState,
    onSelectBudgetSubTab: (BudgetSubTab) -> Unit,
    onSelectCycleKey: (String) -> Unit,
    onOpenExchangeRateDialog: (String) -> Unit,
    onEditCategoryClick: (CategoryEntity) -> Unit,
    onManageTemplatesClick: () -> Unit,
    onAddLoanClick: () -> Unit,
    onEditLoanClick: (LoanEntity) -> Unit,
    onToggleLoanReturned: (LoanEntity) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultCurrency = uiState.settings.defaultCurrency
    val isLoansTab = uiState.budgetSubTab == BudgetSubTab.LOANS

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.monthly_summary),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Discreet sub-option switcher tucked inside Budget tab (Expenses | Loans)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SubTabLabel(
                label = stringResource(R.string.tab_expenses),
                selected = !isLoansTab,
                onClick = { onSelectBudgetSubTab(BudgetSubTab.EXPENSES) }
            )
            SubTabLabel(
                label = if (uiState.activeLoanCount > 0) {
                    "${stringResource(R.string.tab_loans)} (${uiState.activeLoanCount})"
                } else {
                    stringResource(R.string.tab_loans)
                },
                selected = isLoansTab,
                onClick = { onSelectBudgetSubTab(BudgetSubTab.LOANS) }
            )
        }
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )

        Crossfade(
            targetState = isLoansTab,
            animationSpec = tween(180),
            label = "budget_subtab",
            modifier = Modifier.weight(1f)
        ) { showLoans ->
            if (showLoans) {
                LoansSubView(
                    uiState = uiState,
                    defaultCurrency = defaultCurrency,
                    onAddLoanClick = onAddLoanClick,
                    onEditLoanClick = onEditLoanClick,
                    onToggleLoanReturned = onToggleLoanReturned,
                    onDeleteLoan = onDeleteLoan
                )
            } else {
                ExpensesSubView(
                    uiState = uiState,
                    defaultCurrency = defaultCurrency,
                    onSelectCycleKey = onSelectCycleKey,
                    onOpenExchangeRateDialog = onOpenExchangeRateDialog,
                    onEditCategoryClick = onEditCategoryClick,
                    onManageTemplatesClick = onManageTemplatesClick
                )
            }
        }
    }
}

@Composable
private fun SubTabLabel(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label,
            style = if (selected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 2.dp)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

@Composable
private fun ExpensesSubView(
    uiState: MeBudgetUiState,
    defaultCurrency: String,
    onSelectCycleKey: (String) -> Unit,
    onOpenExchangeRateDialog: (String) -> Unit,
    onEditCategoryClick: (CategoryEntity) -> Unit,
    onManageTemplatesClick: () -> Unit
) {
    val cardSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        if (uiState.recentCyclesOldestFirst.isNotEmpty()) {
            item(key = "cycle_tabs") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        uiState.recentCyclesOldestFirst.forEach { cycle ->
                            val selected = cycle.cycleKey == uiState.selectedCycleKey
                            Surface(
                                onClick = { onSelectCycleKey(cycle.cycleKey) },
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    cardSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = Formatters.formatCycleShortLabel(cycle.cycleKey),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSecondary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "everything_budget") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.everything_budget_net),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(
                            uiState.selectedCycleNetRemaining,
                            defaultCurrency
                        ),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.expenses),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatMoney(
                                    uiState.selectedCycleSpent,
                                    defaultCurrency
                                ),
                                style = MeBudgetMonoStyles.monoMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.allowances),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatMoney(
                                    uiState.selectedCycleAllowances,
                                    defaultCurrency,
                                    showPlus = uiState.selectedCycleAllowances > 0.0
                                ),
                                style = MeBudgetMonoStyles.monoMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        uiState.selectedCycleForeignCurrencies.forEach { foreignCode ->
            val savedRate = uiState.selectedCycleRates[foreignCode]
            item(key = "rate_$foreignCode") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (savedRate == null) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = MeBudgetIcons.CurrencyExchange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = if (savedRate == null) {
                                        "$foreignCode rate needed"
                                    } else {
                                        "$foreignCode exchange rate"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (savedRate == null) {
                                        "Enter rate to include in totals"
                                    } else {
                                        "1 $foreignCode = ${Formatters.formatRate(savedRate)} $defaultCurrency"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Button(
                            onClick = { onOpenExchangeRateDialog(foreignCode) },
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.heightIn(min = 40.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (savedRate == null) R.string.set_rate else R.string.update_rate
                                ),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        item(key = "categories_card") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.categories),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(
                            onClick = onManageTemplatesClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.manage_templates),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (uiState.selectedCycleCategorySpends.isEmpty()) {
                        Text(
                            text = "No budget categories yet. Tap + to create one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        uiState.selectedCycleCategorySpends.forEachIndexed { index, summary ->
                            CategoryProgressRow(
                                summary = summary,
                                defaultCurrency = defaultCurrency,
                                useAlternateBar = index % 2 == 1,
                                onClick = { onEditCategoryClick(summary.category) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoansSubView(
    uiState: MeBudgetUiState,
    defaultCurrency: String,
    onAddLoanClick: () -> Unit,
    onEditLoanClick: (LoanEntity) -> Unit,
    onToggleLoanReturned: (LoanEntity) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit
) {
    val cardSurface = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "loans_summary") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cardSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.loans_outstanding),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = onAddLoanClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = MeBudgetIcons.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.action_add_loan),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (uiState.outstandingLoansByCurrency.isEmpty()) {
                        Text(
                            text = Formatters.formatMoney(0.0, defaultCurrency),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    } else {
                        uiState.outstandingLoansByCurrency.entries.forEach { (currency, total) ->
                            Text(
                                text = Formatters.formatMoney(total, currency),
                                style = MaterialTheme.typography.displayMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Open",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = uiState.activeLoanCount.toString(),
                                style = MeBudgetMonoStyles.monoMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Received",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = uiState.settledLoanCount.toString(),
                                style = MeBudgetMonoStyles.monoMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        if (uiState.loans.isEmpty()) {
            item(key = "loans_empty") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No loans logged yet. Say or type \"loaned 1500 to Ali\" on the Log screen, or tap Add loan above.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp)
                    )
                }
            }
        } else {
            item(key = "loans_checklist") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cardSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.loans.forEachIndexed { index, loan ->
                            LoanChecklistRow(
                                loan = loan,
                                onToggleReturned = { onToggleLoanReturned(loan) },
                                onClick = { onEditLoanClick(loan) },
                                onDelete = { onDeleteLoan(loan) }
                            )
                            if (index < uiState.loans.lastIndex) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanChecklistRow(
    loan: LoanEntity,
    onToggleReturned: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val settled = loan.isReturned
    val subtitle = buildString {
        if (loan.note.isNotBlank()) {
            append(loan.note)
            append(" · ")
        }
        append(Formatters.formatDateTime(loan.timestamp))
        loan.returnedAt?.let { returnedTime ->
            append(" · Received ")
            append(Formatters.formatDateTime(returnedTime))
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = settled,
            onCheckedChange = { onToggleReturned() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                checkmarkColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedColor = MaterialTheme.colorScheme.outline
            )
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        ) {
            Text(
                text = loan.personName,
                style = MaterialTheme.typography.bodyLarge.copy(
                    textDecoration = if (settled) TextDecoration.LineThrough else TextDecoration.None
                ),
                color = if (settled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = Formatters.formatMoney(loan.amount, loan.currencyCode),
            style = MeBudgetMonoStyles.monoMedium,
            color = if (settled) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(start = 8.dp)
        )

        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = MeBudgetIcons.Delete,
                contentDescription = stringResource(R.string.action_delete),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CategoryProgressRow(
    summary: CategorySpendSummary,
    defaultCurrency: String,
    useAlternateBar: Boolean,
    onClick: () -> Unit
) {
    val cap = summary.category.monthlyLimit
    val spent = summary.spentInDefaultCurrency
    val fraction = if (cap != null && cap > 0.0) {
        (spent / cap).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }
    val overCap = cap != null && cap > 0.0 && spent > cap

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = summary.category.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (cap != null && cap > 0.0) {
                    "${Formatters.formatMoney(spent, defaultCurrency)} / ${
                        Formatters.formatMoney(cap, "")
                    }".trim()
                } else {
                    Formatters.formatMoney(spent, defaultCurrency)
                },
                style = MeBudgetMonoStyles.monoMedium,
                color = if (overCap) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }

        if (cap != null && cap > 0.0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(2.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .background(
                            color = when {
                                overCap -> MaterialTheme.colorScheme.error
                                useAlternateBar -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                            shape = RoundedCornerShape(2.dp)
                        )
                )
            }
        }
    }
}
