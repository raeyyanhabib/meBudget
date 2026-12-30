package com.mebudget.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetMonoStyles

/**
 * Crisp Latte & Espresso Preview & Confirm card shown only when text/voice input is active.
 * Supports Expense, Allowance, and Loan previews.
 */
@Composable
fun PreviewConfirmCard(
    parsed: ParsedTransaction,
    categoryName: String?,
    rawInput: String,
    onEdit: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAllowance = parsed.type == "ALLOWANCE"
    val isLoan = parsed.type == "LOAN"
    val isBorrowedLoan = isLoan && parsed.loanDirection == LoanDirection.TAKEN
    val displayTitle = when {
        isBorrowedLoan -> "Loan from ${parsed.personName ?: "Person"}"
        isLoan -> "Loan to ${parsed.personName ?: "Person"}"
        categoryName != null -> categoryName
        isAllowance -> "Allowance"
        else -> "Uncategorized"
    }
    val iconVector = if (isLoan) MeBudgetIcons.Handshake else MeBudgetIcons.categoryIconFor(displayTitle)
    val amountText = parsed.amount?.let {
        Formatters.formatMoney(it, parsed.currencyCode, showPlus = isAllowance)
    } ?: "${parsed.currencyCode} --"
    val typeLabel = when {
        isBorrowedLoan -> "Loan to give back"
        isLoan -> "Loan to receive"
        isAllowance -> "Allowance"
        else -> "Expense"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = amountText,
                    style = MeBudgetMonoStyles.monoLarge,
                    color = if (isAllowance) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            Text(
                text = "$typeLabel parsed from \"$rawInput\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDiscard,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = MeBudgetIcons.Delete,
                        contentDescription = stringResource(R.string.action_delete),
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.heightIn(min = 42.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.action_edit),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = onSave,
                        enabled = parsed.amount != null && parsed.amount > 0.0,
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .heightIn(min = 42.dp)
                    ) {
                        Text(
                            text = if (isLoan) "Save loan" else stringResource(R.string.action_save),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}
