package com.mebudget.app.ui.settings

import android.content.Intent
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.DeletedTransactionEntity
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.MeBudgetOptions
import com.mebudget.app.ui.MeBudgetUiState
import com.mebudget.app.ui.theme.MeBudgetIcons

private enum class SettingsPicker { CURRENCY, RESET_DAY, THEME, UI_LANGUAGE, VOICE_LANGUAGE }

/**
 * Calm, decluttered 4-section Settings screen:
 * 1. Budget & cycle (currency, reset day, category budgets)
 * 2. Language & input (appearance, display language, voice language, autocorrect)
 * 3. Privacy & security (biometric lock)
 * 4. Local backup (recently deleted recovery + Export CSV / Import CSV)
 *
 * No "Offline" badge anywhere.
 */
@Composable
fun SettingsScreen(
    uiState: MeBudgetUiState,
    onSelectDefaultCurrency: (String) -> Unit,
    onSelectResetDay: (Int) -> Unit,
    onManageCategoriesClick: () -> Unit,
    onSelectUiLanguage: (String) -> Unit,
    onSelectVoiceLanguage: (String) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleAutocorrect: (Boolean) -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onRestoreDeletedTransaction: (DeletedTransactionEntity) -> Unit,
    onExportCsvClick: () -> Unit,
    onImportCsvClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val onDeviceVoiceAvailable = remember(context) {
        SpeechRecognizer.isOnDeviceRecognitionAvailable(context)
    }

    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }
    var showRecentlyDeleted by remember { mutableStateOf(false) }
    val innerDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            // 1. Budget & cycle
            item(key = "section_budget_cycle") {
                SettingsSection(title = stringResource(R.string.section_budget_cycle)) {
                    SettingsActionRow(
                        title = stringResource(R.string.default_currency),
                        value = settings.defaultCurrency,
                        onClick = { activePicker = SettingsPicker.CURRENCY }
                    )
                    HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                    SettingsActionRow(
                        title = stringResource(R.string.reset_day),
                        value = Formatters.formatOrdinalDay(settings.cycleResetDay)
                            .removeSuffix(" of every month"),
                        onClick = { activePicker = SettingsPicker.RESET_DAY }
                    )
                    HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                    SettingsActionRow(
                        title = stringResource(R.string.category_budgets),
                        value = "${uiState.categories.size}",
                        onClick = onManageCategoriesClick
                    )
                }
            }

            // 2. Language & input
            item(key = "section_language_input") {
                SettingsSection(title = stringResource(R.string.section_language_input)) {
                    SettingsActionRow(
                        title = stringResource(R.string.app_theme),
                        value = MeBudgetOptions.themeModeLabelFor(settings.themeMode),
                        onClick = { activePicker = SettingsPicker.THEME }
                    )
                    HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                    SettingsActionRow(
                        title = stringResource(R.string.display_language),
                        value = MeBudgetOptions.languageLabelFor(
                            settings.uiLanguageTag,
                            MeBudgetOptions.uiLanguages
                        ),
                        onClick = { activePicker = SettingsPicker.UI_LANGUAGE }
                    )
                    HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                    SettingsActionRow(
                        title = stringResource(R.string.voice_language),
                        value = MeBudgetOptions.languageLabelFor(
                            settings.voiceLanguageTag,
                            MeBudgetOptions.voiceLanguages
                        ),
                        helper = if (!onDeviceVoiceAvailable) "Download offline pack" else null,
                        onClick = { activePicker = SettingsPicker.VOICE_LANGUAGE }
                    )
                    HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                    SettingsSwitchRow(
                        title = stringResource(R.string.autocorrect_keywords),
                        checked = settings.autocorrectEnabled,
                        onCheckedChange = onToggleAutocorrect
                    )
                }
            }

            // 3. Privacy & security
            item(key = "section_privacy_security") {
                SettingsSection(title = stringResource(R.string.section_privacy_security)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.biometric_lock),
                        subtitle = stringResource(R.string.biometric_lock_subtitle),
                        checked = settings.appLockEnabled,
                        onCheckedChange = onToggleAppLock
                    )
                }
            }

            // 4. Local backup & undo history
            item(key = "section_local_backup") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsSection(title = stringResource(R.string.section_local_backup)) {
                        SettingsActionRow(
                            title = stringResource(R.string.recently_deleted),
                            value = if (uiState.recentlyDeletedTransactions.isEmpty()) {
                                "Empty"
                            } else {
                                "${uiState.recentlyDeletedTransactions.size} saved"
                            },
                            onClick = { showRecentlyDeleted = true }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportCsvClick,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = MeBudgetIcons.Download,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.export_csv),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onImportCsvClick,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = MeBudgetIcons.Upload,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.import_csv),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRecentlyDeleted) {
        RecentlyDeletedDialog(
            items = uiState.recentlyDeletedTransactions,
            onRestore = onRestoreDeletedTransaction,
            onDismiss = { showRecentlyDeleted = false }
        )
    }

    when (activePicker) {
        SettingsPicker.CURRENCY -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.default_currency),
                items = MeBudgetOptions.currencies.map { it to it },
                selectedValue = settings.defaultCurrency,
                onSelect = {
                    onSelectDefaultCurrency(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPicker.RESET_DAY -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.reset_day),
                helperText = "Days 1–28 avoid missing dates in shorter months like February.",
                items = (1..28).map { it.toString() to Formatters.formatOrdinalDay(it) },
                selectedValue = settings.cycleResetDay.toString(),
                onSelect = {
                    onSelectResetDay(it.toInt())
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPicker.THEME -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.app_theme),
                items = MeBudgetOptions.themeModes,
                selectedValue = settings.themeMode.name,
                onSelect = { raw ->
                    AppThemeMode.entries.firstOrNull { it.name == raw }?.let(onSelectThemeMode)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPicker.UI_LANGUAGE -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.display_language),
                items = MeBudgetOptions.uiLanguages.map { it.tag to it.label },
                selectedValue = settings.uiLanguageTag,
                onSelect = {
                    onSelectUiLanguage(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        SettingsPicker.VOICE_LANGUAGE -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.voice_language),
                items = MeBudgetOptions.voiceLanguages.map { it.tag to it.label },
                selectedValue = settings.voiceLanguageTag,
                extraActionLabel = if (!onDeviceVoiceAvailable) "Open voice settings" else null,
                onExtraAction = if (!onDeviceVoiceAvailable) {
                    {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                } else {
                    null
                },
                onSelect = {
                    onSelectVoiceLanguage(it)
                    activePicker = null
                },
                onDismiss = { activePicker = null }
            )
        }

        null -> Unit
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    helper: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (helper != null) {
                Text(
                    text = helper,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = MeBudgetIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun RecentlyDeletedDialog(
    items: List<DeletedTransactionEntity>,
    onRestore: (DeletedTransactionEntity) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(10.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.recently_deleted),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Restore any of your last 10 deleted entries.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            if (items.isEmpty()) {
                Text(
                    text = "No recently deleted entries.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 340.dp)
                ) {
                    items(items, key = { it.id }) { item ->
                        val isAllowance = item.type == "ALLOWANCE"
                        val title = when {
                            isAllowance -> "Allowance"
                            !item.categoryName.isNullOrBlank() -> item.categoryName
                            else -> "Uncategorized"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$title  ${
                                        Formatters.formatMoney(
                                            item.amount,
                                            item.currencyCode,
                                            showPlus = isAllowance
                                        )
                                    }",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (item.note.isNotBlank()) {
                                    Text(
                                        text = item.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = Formatters.formatDateTime(item.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                            TextButton(
                                onClick = { onRestore(item) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Undo",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = "Close",
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    )
}

@Composable
private fun SimpleListPickerDialog(
    title: String,
    items: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    helperText: String? = null,
    extraActionLabel: String? = null,
    onExtraAction: (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(10.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (helperText != null) {
                    Text(
                        text = helperText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
            ) {
                items(items) { (value, label) ->
                    val selected = value == selectedValue
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .clickable { onSelect(value) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = if (selected) {
                                MaterialTheme.typography.labelLarge
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (selected) {
                            Icon(
                                imageVector = MeBudgetIcons.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }
            }
        },
        confirmButton = {
            if (extraActionLabel != null && onExtraAction != null) {
                TextButton(onClick = onExtraAction) {
                    Text(
                        text = extraActionLabel,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
