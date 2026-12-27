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
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.MeBudgetOptions
import com.mebudget.app.ui.MeBudgetUiState
import com.mebudget.app.ui.theme.MeBudgetIcons

private enum class SettingsPicker { CURRENCY, RESET_DAY, THEME, UI_LANGUAGE, VOICE_LANGUAGE }

/**
 * Balanced 4-section Settings screen following natural action grouping:
 * 1. Budget & cycle (currency, reset day, category budgets)
 * 2. Language & input (display language, voice language, autocorrect)
 * 3. Privacy & security (biometric lock)
 * 4. Local backup (side-by-side Export CSV & Import CSV)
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
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. Budget & cycle
            item(key = "section_budget_cycle") {
                SettingsSection(title = stringResource(R.string.section_budget_cycle)) {
                    SettingsActionRow(
                        title = stringResource(R.string.default_currency),
                        subtitle = settings.defaultCurrency,
                        onClick = { activePicker = SettingsPicker.CURRENCY }
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = stringResource(R.string.reset_day),
                        subtitle = Formatters.formatOrdinalDay(settings.cycleResetDay),
                        onClick = { activePicker = SettingsPicker.RESET_DAY }
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = stringResource(R.string.category_budgets),
                        subtitle = "${uiState.categories.size} templates",
                        onClick = onManageCategoriesClick
                    )
                }
            }

            // 2. Language & input
            item(key = "section_language_input") {
                SettingsSection(title = stringResource(R.string.section_language_input)) {
                    SettingsActionRow(
                        title = stringResource(R.string.app_theme),
                        subtitle = MeBudgetOptions.themeModeLabelFor(settings.themeMode),
                        onClick = { activePicker = SettingsPicker.THEME }
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = stringResource(R.string.display_language),
                        subtitle = MeBudgetOptions.languageLabelFor(
                            settings.uiLanguageTag,
                            MeBudgetOptions.uiLanguages
                        ),
                        onClick = { activePicker = SettingsPicker.UI_LANGUAGE }
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        title = stringResource(R.string.voice_language),
                        subtitle = buildString {
                            append(
                                MeBudgetOptions.languageLabelFor(
                                    settings.voiceLanguageTag,
                                    MeBudgetOptions.voiceLanguages
                                )
                            )
                            append(if (onDeviceVoiceAvailable) " (Offline pack ready)" else " (Download offline pack)")
                        },
                        onClick = { activePicker = SettingsPicker.VOICE_LANGUAGE }
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.autocorrect_keywords),
                        subtitle = stringResource(R.string.autocorrect_subtitle),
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

            // 4. Local backup (side-by-side related action buttons)
            item(key = "section_local_backup") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.section_local_backup),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                .heightIn(min = 46.dp)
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
                                .heightIn(min = 46.dp)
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
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = MeBudgetIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
