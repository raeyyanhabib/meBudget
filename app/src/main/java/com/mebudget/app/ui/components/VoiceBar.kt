package com.mebudget.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mebudget.app.R

/**
 * Placeholder for the Gemini-style live audio bar with manual OK/Confirm button
 * and 3-second silence auto-finalize feedback.
 */
@Composable
fun VoiceBar(
    isListening: Boolean,
    partialText: String,
    onStartListening: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = when {
                isListening && partialText.isNotBlank() -> partialText
                isListening -> "Listening..."
                else -> "Voice input ready"
            }
        )
        Row {
            if (isListening) {
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.action_cancel))
                }
                TextButton(onClick = onConfirm) {
                    Text(stringResource(R.string.action_confirm))
                }
            } else {
                TextButton(onClick = onStartListening) {
                    Text("Mic")
                }
            }
        }
    }
}
