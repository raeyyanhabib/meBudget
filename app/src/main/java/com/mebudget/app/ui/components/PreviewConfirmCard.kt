package com.mebudget.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.domain.parser.ParsedTransaction

/**
 * Placeholder for the one-tap Preview & Confirm card displayed after text or voice entry.
 */
@Composable
fun PreviewConfirmCard(
    parsed: ParsedTransaction,
    categoryName: String?,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = "${parsed.type}: ${parsed.currencyCode} ${parsed.amount ?: "--"}")
            Text(text = "Category: ${categoryName ?: "Uncategorized"}")
            Text(text = parsed.displayText)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(onClick = onSave) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
