package com.mebudget.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.components.PreviewConfirmCard
import com.mebudget.app.ui.components.SwipeableTransactionRow
import com.mebudget.app.ui.state.HomeUiState
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetMonoStyles

/**
 * Default, minimal Quick Entry screen (Papery Off-White Coffee).
 * Uses keyed lazy rows for Today & Yesterday so large lists stay smooth.
 */
@Composable
fun HomeScreen(
    homeState: HomeUiState,
    categoriesById: Map<Int, CategoryEntity>,
    parsedPreview: ParsedTransaction?,
    entryInput: String,
    onEditPreviewClick: () -> Unit,
    onSavePreviewClick: () -> Unit,
    onDiscardPreviewClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onOpenAllExpensesClick: () -> Unit,
    onSwitchToMidMonthCycle: (Int) -> Unit,
    onKeepFirstOfMonthCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    var lastPreview by remember { mutableStateOf<ParsedTransaction?>(null) }
    var lastRawInput by remember { mutableStateOf("") }
    if (parsedPreview != null) {
        lastPreview = parsedPreview
        lastRawInput = entryInput.trim()
    }

    var yesterdayExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
        ) {
            item(key = "cycle_balance") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.spent_this_cycle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(
                            homeState.currentCycleSpent,
                            homeState.defaultCurrency
                        ),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    if (homeState.currentCycleAllowances > 0.0) {
                        Row(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Net remaining ",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = Formatters.formatMoney(
                                    homeState.currentCycleNetRemaining,
                                    homeState.defaultCurrency
                                ),
                                style = MeBudgetMonoStyles.monoMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = " from allowance",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (homeState.todayTransactions.isNotEmpty() || parsedPreview != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 18.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    AnimatedVisibility(
                        visible = parsedPreview != null,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                    ) {
                        val active = parsedPreview ?: lastPreview
                        if (active != null) {
                            PreviewConfirmCard(
                                parsed = active,
                                categoryName = active.categoryId?.let { categoriesById[it]?.name },
                                rawInput = if (parsedPreview != null) {
                                    entryInput.trim()
                                } else {
                                    lastRawInput
                                },
                                onEdit = onEditPreviewClick,
                                onSave = onSavePreviewClick,
                                onDiscard = onDiscardPreviewClick,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                        }
                    }
                }
            }

            if (homeState.showMidMonthCyclePrompt) {
                val launchDay = (homeState.firstLaunchDayOfMonth ?: 1).coerceIn(1, 28)
                item(key = "mid_month_prompt") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Switch to a ${Formatters.formatOrdinalDay(launchDay).removeSuffix(" of every month")} cycle, or stay on 1st–1st?",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = onKeepFirstOfMonthCycle) {
                                    Text(
                                        text = "Stay 1st",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    onClick = { onSwitchToMidMonthCycle(launchDay) },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Text("Use ${launchDay}th")
                                }
                            }
                        }
                    }
                }
            }

            item(key = "today_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.today),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (homeState.todayTransactions.size) {
                            0 -> "No entries"
                            1 -> "1 entry"
                            else -> "${homeState.todayTransactions.size} entries"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (homeState.todayTransactions.isEmpty()) {
                item(key = "today_empty") {
                    Text(
                        text = "Type or tap the mic below to log your first entry today.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDecoration = TextDecoration.None
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 28.dp)
                    )
                }
            } else {
                itemsIndexed(
                    items = homeState.todayTransactions,
                    key = { _, tx -> "today_${tx.id}" }
                ) { index, tx ->
                    if (index == 0) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    SwipeableTransactionRow(
                        transaction = tx,
                        category = tx.categoryId?.let { categoriesById[it] },
                        onClick = { onEditTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx) }
                    )
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }

            if (homeState.hasPastTransactions) {
                item(key = "past_expenses_toggle") {
                    val yesterdayLabel = stringResource(R.string.yesterday)
                    val toggleLabel = when {
                        yesterdayExpanded -> "Hide ${yesterdayLabel.lowercase()}"
                        homeState.yesterdayTransactions.isNotEmpty() ->
                            "$yesterdayLabel (${homeState.yesterdayTransactions.size})"
                        else -> "Previous entries"
                    }

                    AnimatedDownArrowButton(
                        label = toggleLabel,
                        expanded = yesterdayExpanded,
                        onClick = { yesterdayExpanded = !yesterdayExpanded },
                        modifier = Modifier.padding(top = 16.dp)
                    )
                }

                if (yesterdayExpanded) {
                    item(key = "yesterday_header") {
                        val yesterdayLabel = stringResource(R.string.yesterday)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = yesterdayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = when (homeState.yesterdayTransactions.size) {
                                    0 -> "No entries"
                                    1 -> "1 entry"
                                    else -> "${homeState.yesterdayTransactions.size} entries"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (homeState.yesterdayTransactions.isEmpty()) {
                        item(key = "yesterday_empty") {
                            Text(
                                text = "No entries yesterday.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = homeState.yesterdayTransactions,
                            key = { _, tx -> "yest_${tx.id}" }
                        ) { index, tx ->
                            if (index == 0) {
                                HorizontalDivider(
                                    thickness = 1.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant
                                )
                            }
                            SwipeableTransactionRow(
                                transaction = tx,
                                category = tx.categoryId?.let { categoriesById[it] },
                                onClick = { onEditTransaction(tx) },
                                onDelete = { onDeleteTransaction(tx) }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }

                    item(key = "see_all_expenses") {
                        AnimatedDownArrowButton(
                            label = "See all expenses",
                            expanded = false,
                            onClick = onOpenAllExpensesClick,
                            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedDownArrowButton(
    label: String,
    expanded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bobOffsetState = if (!expanded) {
        rememberInfiniteTransition(label = "down_arrow_bob").animateFloat(
            initialValue = 0f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bob_offset"
        )
    } else {
        null
    }
    val rotationState = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(200),
        label = "chevron_rotation"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Icon(
                imageVector = MeBudgetIcons.ChevronDown,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        translationY = bobOffsetState?.value?.dp?.toPx() ?: 0f
                        rotationZ = rotationState.value
                    }
            )
        }
    }
}
