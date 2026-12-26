package com.mebudget.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.mebudget.app.R

/**
 * Placeholder dialog prompting the user for an offline exchange rate for the current cycle.
 */
@Composable
fun ExchangeRateDialog(
    fromCurrency: String,
    defaultCurrency: String,
    onConfirmRate: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var rateInput by remember { mutableStateOf("") }
    val parsedRate = rateInput.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exchange rate") },
        text = {
            OutlinedTextField(
                value = rateInput,
                onValueChange = { rateInput = it },
                label = { Text("1 $fromCurrency = ? $defaultCurrency") },
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(
                onClick = { parsedRate?.let(onConfirmRate) },
                enabled = parsedRate != null && parsedRate > 0.0
            ) {
                Text(stringResource(R.string.action_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
