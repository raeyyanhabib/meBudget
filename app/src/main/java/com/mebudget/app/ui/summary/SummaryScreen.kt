package com.mebudget.app.ui.summary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.mebudget.app.R
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.ui.BudgetSubTab
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.state.BudgetUiState
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetMonoStyles
import com.mebudget.app.ui.theme.parseHexColor

/**
 * Latte & Espresso Monthly Summary (Budget) screen.
 * Flattened editorial layout sitting directly on the coffee-paper canvas.
 * Houses the discreet Expenses | Loans sub-option inside Budget.
 */
@Composable
fun SummaryScreen(
    uiState: BudgetUiState,
    onSelectBudgetSubTab: (BudgetSubTab) -> Unit,
    onSelectCycleKey: (String) -> Unit,
    onOpenExchangeRateDialog: (String) -> Unit,
    onEditCategoryClick: (CategoryEntity) -> Unit,
    onManageTemplatesClick: () -> Unit,
    onOpenAllExpensesClick: () -> Unit,
    onAddLoanClick: () -> Unit,
    onEditLoanClick: (LoanEntity) -> Unit,
    onToggleLoanReturned: (LoanEntity) -> Unit,
    onDismissLoanReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultCurrency = uiState.defaultCurrency
    val isLoansTab = uiState.budgetSubTab == BudgetSubTab.LOANS

    Column(modifier = modifier.fillMaxSize()) {
        // Unified centered top header matching Log & Settings pixel-for-pixel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.monthly_summary),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }

        // Full-width 50/50 Expenses | Loans tab bar with swift sliding indicator
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            val halfWidth = maxWidth / 2
            val indicatorOffset by animateDpAsState(
                targetValue = if (isLoansTab) halfWidth else 0.dp,
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "budget_tab_indicator"
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    SubTabButton(
                        label = stringResource(R.string.tab_expenses),
                        selected = !isLoansTab,
                        onClick = { onSelectBudgetSubTab(BudgetSubTab.EXPENSES) },
                        modifier = Modifier.weight(1f)
                    )
                    SubTabButton(
                        label = if (uiState.activeLoanCount > 0) {
                            "${stringResource(R.string.tab_loans)} (${uiState.activeLoanCount})"
                        } else {
                            stringResource(R.string.tab_loans)
                        },
                        selected = isLoansTab,
                        onClick = { onSelectBudgetSubTab(BudgetSubTab.LOANS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .align(Alignment.BottomStart)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                            .width(halfWidth)
                            .height(2.5.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = isLoansTab,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it / 3 } + fadeOut(tween(140)))
                } else {
                    (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180)) { it / 3 } + fadeOut(tween(140)))
                }
            },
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
                    onDismissLoanReminder = onDismissLoanReminder
                )
            } else {
                ExpensesSubView(
                    uiState = uiState,
                    defaultCurrency = defaultCurrency,
                    onSelectCycleKey = onSelectCycleKey,
                    onOpenExchangeRateDialog = onOpenExchangeRateDialog,
                    onEditCategoryClick = onEditCategoryClick,
                    onManageTemplatesClick = onManageTemplatesClick,
                    onOpenAllExpensesClick = onOpenAllExpensesClick
                )
            }
        }
    }
}

@Composable
private fun SubTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = if (selected) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ExpensesSubView(
    uiState: BudgetUiState,
    defaultCurrency: String,
    onSelectCycleKey: (String) -> Unit,
    onOpenExchangeRateDialog: (String) -> Unit,
    onEditCategoryClick: (CategoryEntity) -> Unit,
    onManageTemplatesClick: () -> Unit,
    onOpenAllExpensesClick: () -> Unit
) {
    val hasAllowance = uiState.selectedCycleAllowances > 0.0
    val isOverAllowance = hasAllowance && uiState.selectedCycleNetRemaining < 0.0
    var categoriesExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (uiState.recentCyclesOldestFirst.isNotEmpty()) {
            item(key = "cycle_tabs") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.85f),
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
                                    Color.Transparent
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

        // Flattened hero summary directly on the paper canvas
        item(key = "cycle_balance_hero") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (hasAllowance) {
                        stringResource(R.string.everything_budget_net)
                    } else {
                        stringResource(R.string.spent_this_cycle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val heroAmount = if (hasAllowance) {
                    uiState.selectedCycleNetRemaining
                } else {
                    uiState.selectedCycleSpent
                }
                Text(
                    text = Formatters.formatMoney(heroAmount, defaultCurrency),
                    style = MaterialTheme.typography.displayMedium,
                    color = if (isOverAllowance) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )

                if (!hasAllowance) {
                    Text(
                        text = "Log an allowance (e.g. 'got 15000 allowance') to track remaining balance",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else if (isOverAllowance) {
                    Text(
                        text = "Over allowance by ${
                            Formatters.formatMoney(-uiState.selectedCycleNetRemaining, defaultCurrency)
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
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

                HorizontalDivider(
                    modifier = Modifier.padding(top = 12.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        // Foreign exchange rate banner (kept visually distinct as an actionable prompt)
        uiState.selectedCycleForeignCurrencies.forEach { foreignCode ->
            val savedRate = uiState.selectedCycleRates[foreignCode]
            item(key = "rate_$foreignCode") {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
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

        // 2-column rectangular category cards (odd last card stretches full width at same height)
        item(key = "categories_section") {
            val cardItems = remember(
                uiState.selectedCycleCategorySpends,
                uiState.selectedCycleUncategorizedSpent,
                onEditCategoryClick,
                onOpenAllExpensesClick
            ) {
                buildList {
                    uiState.selectedCycleCategorySpends.forEach { summary ->
                        add(
                            BudgetCardItem(
                                name = summary.category.name,
                                spent = summary.spentInDefaultCurrency,
                                cap = summary.category.monthlyLimit,
                                colorHex = summary.category.colorHex,
                                onClick = { onEditCategoryClick(summary.category) }
                            )
                        )
                    }
                    add(
                        BudgetCardItem(
                            name = "Uncategorized",
                            spent = uiState.selectedCycleUncategorizedSpent,
                            cap = null,
                            colorHex = null,
                            onClick = onOpenAllExpensesClick
                        )
                    )
                }
            }

            val chevronRotation by animateFloatAsState(
                targetValue = if (categoriesExpanded) 180f else 0f,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "categories_chevron"
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { categoriesExpanded = !categoriesExpanded }
                            .padding(end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.categories),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = MeBudgetIcons.ChevronDown,
                            contentDescription = if (categoriesExpanded) "Collapse categories" else "Expand categories",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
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

                AnimatedVisibility(
                    visible = categoriesExpanded,
                    enter = expandVertically(tween(220)) + fadeIn(tween(140)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120))
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cardItems.chunked(2).forEachIndexed { rowIndex, rowItems ->
                            if (rowItems.size == 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEachIndexed { colIndex, item ->
                                        val cardIndex = rowIndex * 2 + colIndex
                                        CascadingDropCard(
                                            index = cardIndex,
                                            visible = categoriesExpanded,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            CategoryBudgetCard(
                                                item = item,
                                                defaultCurrency = defaultCurrency,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(104.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                val cardIndex = rowIndex * 2
                                CascadingDropCard(
                                    index = cardIndex,
                                    visible = categoriesExpanded,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CategoryBudgetCard(
                                        item = rowItems.first(),
                                        defaultCurrency = defaultCurrency,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(104.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoansSubView(
    uiState: BudgetUiState,
    defaultCurrency: String,
    onAddLoanClick: () -> Unit,
    onEditLoanClick: (LoanEntity) -> Unit,
    onToggleLoanReturned: (LoanEntity) -> Unit,
    onDismissLoanReminder: () -> Unit
) {
    val activeGiven = remember(uiState.loans) {
        uiState.loans.filter { !it.isReturned && it.direction != LoanDirection.TAKEN }
    }
    val activeTaken = remember(uiState.loans) {
        uiState.loans.filter { !it.isReturned && it.direction == LoanDirection.TAKEN }
    }
    val settledLoans = remember(uiState.loans) {
        uiState.loans.filter { it.isReturned }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (uiState.showResetDayLoanReminder) {
            item(key = "loans_reset_reminder") {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Reset-day loan reminder",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(
                                onClick = onDismissLoanReminder,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = "Dismiss",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (activeGiven.isNotEmpty()) {
                            val names = activeGiven.map { it.personName }.distinct().take(4).joinToString(", ")
                            Text(
                                text = "To receive (${activeGiven.size}): $names",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (activeTaken.isNotEmpty()) {
                            val names = activeTaken.map { it.personName }.distinct().take(4).joinToString(", ")
                            Text(
                                text = "To give back (${activeTaken.size}): $names",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        item(key = "loans_summary") {
            Column(
                modifier = Modifier.fillMaxWidth(),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "To receive (${uiState.openToReceiveCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.toReceiveByCurrency.isEmpty()) {
                            Text(
                                text = Formatters.formatMoney(0.0, defaultCurrency),
                                style = MeBudgetMonoStyles.monoLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        } else {
                            uiState.toReceiveByCurrency.entries.forEach { (currency, total) ->
                                Text(
                                    text = Formatters.formatMoney(total, currency),
                                    style = MeBudgetMonoStyles.monoLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "To give back (${uiState.openToGiveBackCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (uiState.toGiveBackByCurrency.isEmpty()) {
                            Text(
                                text = Formatters.formatMoney(0.0, defaultCurrency),
                                style = MeBudgetMonoStyles.monoLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        } else {
                            uiState.toGiveBackByCurrency.entries.forEach { (currency, total) ->
                                Text(
                                    text = Formatters.formatMoney(total, currency),
                                    style = MeBudgetMonoStyles.monoLarge,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Settled: ${uiState.settledLoanCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                HorizontalDivider(
                    modifier = Modifier.padding(top = 4.dp),
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }

        if (uiState.loans.isEmpty()) {
            item(key = "loans_empty") {
                Text(
                    text = "No loans logged yet. Say or type \"loaned 1500 to Ali\" or \"borrowed 2000 from Sara\", or tap Add loan above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            if (activeGiven.isNotEmpty()) {
                item(key = "loans_section_given") {
                    LoanSectionBlock(
                        title = "To receive",
                        loans = activeGiven,
                        onToggleReturned = onToggleLoanReturned,
                        onEditLoan = onEditLoanClick
                    )
                }
            }

            if (activeTaken.isNotEmpty()) {
                item(key = "loans_section_taken") {
                    LoanSectionBlock(
                        title = "To give back",
                        loans = activeTaken,
                        onToggleReturned = onToggleLoanReturned,
                        onEditLoan = onEditLoanClick
                    )
                }
            }

            if (settledLoans.isNotEmpty()) {
                item(key = "loans_section_settled") {
                    LoanSectionBlock(
                        title = "Settled",
                        loans = settledLoans,
                        onToggleReturned = onToggleLoanReturned,
                        onEditLoan = onEditLoanClick
                    )
                }
            }
        }
    }
}

@Composable
private fun LoanSectionBlock(
    title: String,
    loans: List<LoanEntity>,
    onToggleReturned: (LoanEntity) -> Unit,
    onEditLoan: (LoanEntity) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        loans.forEach { loan ->
            LoanChecklistRow(
                loan = loan,
                onToggleReturned = { onToggleReturned(loan) },
                onClick = { onEditLoan(loan) }
            )
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun LoanChecklistRow(
    loan: LoanEntity,
    onToggleReturned: () -> Unit,
    onClick: () -> Unit
) {
    val settled = loan.isReturned
    val isTaken = loan.direction == LoanDirection.TAKEN

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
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
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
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
            if (loan.note.isNotBlank()) {
                Text(
                    text = loan.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            loan.returnedAt?.let { returnedTime ->
                Text(
                    text = if (isTaken) {
                        "Returned ${Formatters.formatDateTime(returnedTime)}"
                    } else {
                        "Received ${Formatters.formatDateTime(returnedTime)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(start = 8.dp)
        ) {
            Text(
                text = Formatters.formatMoney(loan.amount, loan.currencyCode),
                style = MeBudgetMonoStyles.monoMedium,
                color = when {
                    settled -> MaterialTheme.colorScheme.onSurfaceVariant
                    isTaken -> MaterialTheme.colorScheme.error
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                text = Formatters.formatDateTime(loan.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CascadingDropCard(
    index: Int,
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val dropOffsetPx = with(LocalDensity.current) { (-28).dp.toPx() }
    val translationY = remember { Animatable(dropOffsetPx) }
    val alpha = remember { Animatable(0f) }
    val scaleY = remember { Animatable(0.92f) }

    LaunchedEffect(visible) {
        if (visible) {
            translationY.snapTo(dropOffsetPx)
            alpha.snapTo(0f)
            scaleY.snapTo(0.92f)
            delay(index * 45L)
            launch {
                translationY.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = 420f
                    )
                )
            }
            launch {
                scaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = 450f
                    )
                )
            }
            launch {
                alpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(160)
                )
            }
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.translationY = translationY.value
            this.alpha = alpha.value
            this.scaleY = scaleY.value
        }
    ) {
        content()
    }
}

private data class BudgetCardItem(
    val name: String,
    val spent: Double,
    val cap: Double?,
    val colorHex: String?,
    val onClick: () -> Unit
)

@Composable
private fun CategoryBudgetCard(
    item: BudgetCardItem,
    defaultCurrency: String,
    modifier: Modifier = Modifier
) {
    val hasCap = item.cap != null && item.cap > 0.0
    val overCap = hasCap && item.spent > item.cap!!
    val fraction = if (hasCap) (item.spent / item.cap!!).toFloat().coerceIn(0f, 1f) else 0f
    val accentColor = if (item.colorHex != null) {
        parseHexColor(item.colorHex)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = item.onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(
            1.dp,
            if (overCap) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = MeBudgetIcons.categoryIconFor(item.name),
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (hasCap) {
                        "${Formatters.formatMoney(item.spent, defaultCurrency)} / ${
                            Formatters.formatMoney(item.cap!!, "")
                        }".trim()
                    } else {
                        Formatters.formatMoney(item.spent, defaultCurrency)
                    },
                    style = MeBudgetMonoStyles.monoMedium,
                    color = if (overCap) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Fill bar shown strictly when a monthly limit is set
                if (hasCap) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(3.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(6.dp)
                                .background(
                                    color = if (overCap) MaterialTheme.colorScheme.error else accentColor,
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}
