package com.mebudget.app.ui.home

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.MeBudgetUiState
import com.mebudget.app.ui.SnackbarNotice
import com.mebudget.app.ui.components.PreviewConfirmCard
import com.mebudget.app.ui.components.SwipeableTransactionRow
import com.mebudget.app.ui.components.VoiceBar
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetMonoStyles

/**
 * Default, minimal Quick Entry screen (Papery Off-White Coffee).
 * - Centered "meBudget" title with no top-bar "+" or "Offline" badge.
 * - Shows Today's entries by default with an animated down-arrow to expand Yesterday,
 *   plus a "See all expenses" link inside the expanded section to browse/edit any past date.
 */
private enum class BottomBarMode { INPUT, VOICE, NOTICE }

@Composable
fun HomeScreen(
    uiState: MeBudgetUiState,
    isDarkTheme: Boolean,
    onEntryInputChange: (String) -> Unit,
    onStartVoiceClick: () -> Unit,
    onConfirmVoiceClick: () -> Unit,
    onCancelVoiceClick: () -> Unit,
    onEditPreviewClick: () -> Unit,
    onSavePreviewClick: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onUndoNoticeClick: () -> Unit,
    onDismissNotice: () -> Unit,
    onOpenAllExpensesClick: () -> Unit,
    onSwitchToMidMonthCycle: (Int) -> Unit,
    onKeepFirstOfMonthCycle: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Retain last non-null preview during exit animation so it shrinks cleanly.
    var lastPreview by remember { mutableStateOf<ParsedTransaction?>(null) }
    var lastRawInput by remember { mutableStateOf("") }
    if (uiState.parsedPreview != null) {
        lastPreview = uiState.parsedPreview
        lastRawInput = uiState.entryInput.trim()
    }

    var yesterdayExpanded by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        // Minimal centered brand header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        // Scrollable body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Minimal cycle balance header
            item(key = "cycle_balance") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.spent_this_cycle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = Formatters.formatMoney(
                            uiState.currentCycleSpent,
                            uiState.settings.defaultCurrency
                        ),
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    if (uiState.currentCycleAllowances > 0.0) {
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
                                    uiState.currentCycleNetRemaining,
                                    uiState.settings.defaultCurrency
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
                    if (uiState.todayTransactions.isNotEmpty() || uiState.parsedPreview != null) {
                        HorizontalDivider(
                            modifier = Modifier.padding(top = 18.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                    AnimatedVisibility(
                        visible = uiState.parsedPreview != null,
                        enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                        exit = fadeOut(tween(150)) + shrinkVertically(tween(180))
                    ) {
                        val active = uiState.parsedPreview ?: lastPreview
                        if (active != null) {
                            PreviewConfirmCard(
                                parsed = active,
                                categoryName = active.categoryId?.let { uiState.categoriesById[it]?.name },
                                rawInput = if (uiState.parsedPreview != null) {
                                    uiState.entryInput.trim()
                                } else {
                                    lastRawInput
                                },
                                onEdit = onEditPreviewClick,
                                onSave = onSavePreviewClick,
                                modifier = Modifier.padding(top = 16.dp)
                            )
                        }
                    }
                }
            }

            // Optional mid-month onboarding cycle prompt
            if (uiState.showMidMonthCyclePrompt) {
                val launchDay = (uiState.settings.firstLaunchDayOfMonth ?: 1).coerceIn(1, 28)
                item(key = "mid_month_prompt") {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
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

            // Today's entries section
            item(key = "today_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.today),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when (uiState.todayTransactions.size) {
                            0 -> "No entries"
                            1 -> "1 entry"
                            else -> "${uiState.todayTransactions.size} entries"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.todayTransactions.isEmpty()) {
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
                item(key = "today_list") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        uiState.todayTransactions.forEach { tx ->
                            SwipeableTransactionRow(
                                transaction = tx,
                                category = tx.categoryId?.let { uiState.categoriesById[it] },
                                onClick = { onEditTransaction(tx) },
                                onDelete = { onDeleteTransaction(tx) }
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }

            // Animated scroll-down control for Yesterday & older expenses
            if (uiState.hasPastTransactions) {
                item(key = "past_expenses_toggle") {
                    val yesterdayLabel = stringResource(R.string.yesterday)
                    val toggleLabel = when {
                        yesterdayExpanded -> "Hide ${yesterdayLabel.lowercase()}"
                        uiState.yesterdayTransactions.isNotEmpty() ->
                            "$yesterdayLabel (${uiState.yesterdayTransactions.size})"
                        else -> "Previous entries"
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        AnimatedDownArrowButton(
                            label = toggleLabel,
                            expanded = yesterdayExpanded,
                            onClick = { yesterdayExpanded = !yesterdayExpanded }
                        )

                        AnimatedVisibility(
                            visible = yesterdayExpanded,
                            enter = fadeIn(tween(180)) + expandVertically(tween(220)),
                            exit = fadeOut(tween(140)) + shrinkVertically(tween(180))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = yesterdayLabel,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = when (uiState.yesterdayTransactions.size) {
                                            0 -> "No entries"
                                            1 -> "1 entry"
                                            else -> "${uiState.yesterdayTransactions.size} entries"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (uiState.yesterdayTransactions.isEmpty()) {
                                    Text(
                                        text = "No entries yesterday.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp)
                                    )
                                } else {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant
                                        )
                                        uiState.yesterdayTransactions.forEach { tx ->
                                            SwipeableTransactionRow(
                                                transaction = tx,
                                                category = tx.categoryId?.let { uiState.categoriesById[it] },
                                                onClick = { onEditTransaction(tx) },
                                                onDelete = { onDeleteTransaction(tx) }
                                            )
                                            HorizontalDivider(
                                                thickness = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant
                                            )
                                        }
                                    }
                                }

                                AnimatedDownArrowButton(
                                    label = "See all expenses (${uiState.allTransactions.size})",
                                    expanded = false,
                                    onClick = onOpenAllExpensesClick,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Quick Entry / Voice / Inverted Undo bar (no overlapping snackbars)
        val barMode = when {
            uiState.snackbarNotice != null -> BottomBarMode.NOTICE
            uiState.isListening -> BottomBarMode.VOICE
            else -> BottomBarMode.INPUT
        }
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                AnimatedContent(
                    targetState = barMode,
                    transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                    label = "input_mode",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) { mode ->
                    when (mode) {
                        BottomBarMode.NOTICE -> {
                            val notice = uiState.snackbarNotice
                            if (notice != null) {
                                InlineUndoNoticeBar(
                                    notice = notice,
                                    isDarkTheme = isDarkTheme,
                                    onUndo = onUndoNoticeClick,
                                    onDismiss = onDismissNotice
                                )
                            }
                        }
                        BottomBarMode.VOICE -> VoiceBar(
                            partialText = uiState.partialVoiceText,
                            onConfirm = onConfirmVoiceClick,
                            onCancel = onCancelVoiceClick
                        )
                        BottomBarMode.INPUT -> QuickEntryInputRow(
                            value = uiState.entryInput,
                            onValueChange = onEntryInputChange,
                            onSubmit = onSavePreviewClick,
                            onMicClick = onStartVoiceClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineUndoNoticeBar(
    notice: SnackbarNotice,
    isDarkTheme: Boolean,
    onUndo: () -> Unit,
    onDismiss: () -> Unit
) {
    // Inverted contrast relative to the active app theme for unmistakable feedback
    val containerColor = if (isDarkTheme) Color(0xFFF8F4EC) else Color(0xFF2B221C)
    val borderColor = if (isDarkTheme) Color(0xFFE2D6C5) else Color(0xFF3E342D)
    val textColor = if (isDarkTheme) Color(0xFF2E221B) else Color(0xFFFAF6F1)
    val undoBgColor = if (isDarkTheme) Color(0xFF7C5A43) else Color(0xFFC8A98E)
    val undoTextColor = if (isDarkTheme) Color(0xFFFCF9F4) else Color(0xFF1E1A17)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = notice.message,
                style = MaterialTheme.typography.bodyMedium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (notice.undoLabel != null) {
                Button(
                    onClick = onUndo,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = undoBgColor,
                        contentColor = undoTextColor
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.heightIn(min = 40.dp)
                ) {
                    Text(
                        text = notice.undoLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = MeBudgetIcons.Close,
                    contentDescription = "Dismiss",
                    tint = textColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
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
    val bobOffset by rememberInfiniteTransition(label = "down_arrow_bob").animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_offset"
    )
    val rotation by animateFloatAsState(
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
                        translationY = if (expanded) 0f else bobOffset.dp.toPx()
                        rotationZ = rotation
                    }
            )
        }
    }
}

@Composable
private fun QuickEntryInputRow(
    value: String,
    onValueChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onMicClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            modifier = Modifier
                .weight(1f)
                .height(46.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.background,
            border = BorderStroke(
                width = 1.dp,
                color = if (focused) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = stringResource(R.string.quick_entry_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                )
            }
        }

        // Slightly larger, subtly raised mic button beside the 46dp text field
        Surface(
            onClick = onMicClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = MeBudgetIcons.Mic,
                    contentDescription = "Record voice entry",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }
}
