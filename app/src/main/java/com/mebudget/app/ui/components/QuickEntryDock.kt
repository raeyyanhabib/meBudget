package com.mebudget.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.ui.SnackbarNotice
import com.mebudget.app.ui.theme.MeBudgetIcons

/**
 * Global Quick Entry dock pinned above the bottom navigation bar across all screens.
 * When an Undo/status notice appears, it expands underneath so the typing bar and mic
 * slide smoothly upward and remain immediately usable.
 */
@Composable
fun QuickEntryDock(
    entryInput: String,
    isListening: Boolean,
    partialVoiceText: String,
    snackbarNotice: SnackbarNotice?,
    isDarkTheme: Boolean,
    onInputFocused: () -> Unit,
    onEntryInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onMicClick: () -> Unit,
    onConfirmVoiceClick: () -> Unit,
    onCancelVoiceClick: () -> Unit,
    onUndoNoticeClick: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Retain last non-null notice so exit animation shrinks cleanly with text intact.
    var lastNotice by remember { mutableStateOf<SnackbarNotice?>(null) }
    if (snackbarNotice != null) {
        lastNotice = snackbarNotice
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Typing / Voice bar (always visible & slides upward when Undo appears below)
            AnimatedContent(
                targetState = isListening,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "dock_input_mode",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) { listening ->
                if (listening) {
                    VoiceBar(
                        partialText = partialVoiceText,
                        onConfirm = onConfirmVoiceClick,
                        onCancel = onCancelVoiceClick
                    )
                } else {
                    QuickEntryInputRow(
                        value = entryInput,
                        onInputFocused = onInputFocused,
                        onValueChange = onEntryInputChange,
                        onSubmit = onSubmit,
                        onMicClick = onMicClick
                    )
                }
            }

            // Inverted-contrast Undo bar expanding below (slides input + mic upward)
            AnimatedVisibility(
                visible = snackbarNotice != null,
                enter = expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = tween(220)
                ) + fadeIn(tween(180)),
                exit = shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = tween(180)
                ) + fadeOut(tween(140))
            ) {
                val active = snackbarNotice ?: lastNotice
                if (active != null) {
                    InlineUndoNoticeBar(
                        notice = active,
                        isDarkTheme = isDarkTheme,
                        onUndo = onUndoNoticeClick,
                        onDismiss = onDismissNotice,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickEntryInputRow(
    value: String,
    onInputFocused: () -> Unit,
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
                        .onFocusChanged {
                            val gainedFocus = it.isFocused && !focused
                            focused = it.isFocused
                            if (gainedFocus) onInputFocused()
                        }
                )
            }
        }

        // Slightly larger, raised mic button beside the 46dp text field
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

@Composable
private fun InlineUndoNoticeBar(
    notice: SnackbarNotice,
    isDarkTheme: Boolean,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Inverted contrast relative to the active theme for unmistakable feedback
    val containerColor = if (isDarkTheme) Color(0xFFF8F4EC) else Color(0xFF2B221C)
    val borderColor = if (isDarkTheme) Color(0xFFE2D6C5) else Color(0xFF3E342D)
    val textColor = if (isDarkTheme) Color(0xFF2E221B) else Color(0xFFFAF6F1)
    val undoBgColor = if (isDarkTheme) Color(0xFF7C5A43) else Color(0xFFC8A98E)
    val undoTextColor = if (isDarkTheme) Color(0xFFFCF9F4) else Color(0xFF1E1A17)

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 38.dp)
                ) {
                    Text(
                        text = notice.undoLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(40.dp)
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
