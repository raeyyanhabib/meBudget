package com.mebudget.app.ui.settings

import android.content.Intent
import android.provider.Settings
import android.speech.SpeechRecognizer
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mebudget.app.R
import com.mebudget.app.data.local.DeletedTransactionEntity
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.ui.Formatters
import com.mebudget.app.ui.MeBudgetOptions
import com.mebudget.app.ui.state.SettingsUiState
import com.mebudget.app.ui.theme.MeBudgetIcons
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class SettingsPicker { CURRENCY, RESET_DAY }

/**
 * Single-page, non-scrollable Settings screen:
 * - Top: Important budget, security & backup controls as dedicated full-width rows.
 * - Bottom: Simpler UI & input preferences as compact icon + dropdown tiles.
 *
 * No "Offline" badge anywhere.
 */
@Composable
fun SettingsScreen(
    settingsState: SettingsUiState,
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
    onOpenPrivacyAboutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = settingsState.settings
    val onDeviceVoiceAvailable by produceState(initialValue = true, context) {
        value = withContext(Dispatchers.IO) {
            runCatching { SpeechRecognizer.isOnDeviceRecognitionAvailable(context) }
                .getOrDefault(false)
        }
    }

    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }
    var showRecentlyDeleted by remember { mutableStateOf(false) }

    var themeMenuOpen by remember { mutableStateOf(false) }
    var uiLangMenuOpen by remember { mutableStateOf(false) }
    var voiceLangMenuOpen by remember { mutableStateOf(false) }

    val innerDividerColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Unified centered top header matching Log & Budget pixel-for-pixel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Spacer(modifier = Modifier.weight(0.45f))

        // 1. Important: Budget & Cycle
        Text(
            text = stringResource(R.string.section_budget_cycle),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        SettingsImportantRow(
            icon = MeBudgetIcons.PieChart,
            title = stringResource(R.string.category_budgets),
            value = "${settingsState.categoryCount}",
            onClick = onManageCategoriesClick
        )
        HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
        SettingsImportantRow(
            icon = MeBudgetIcons.Payments,
            title = stringResource(R.string.default_currency),
            value = settings.defaultCurrency,
            onClick = { activePicker = SettingsPicker.CURRENCY }
        )
        HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
        SettingsImportantRow(
            icon = MeBudgetIcons.Calendar,
            title = stringResource(R.string.reset_day),
            value = Formatters.formatOrdinalDay(settings.cycleResetDay)
                .removeSuffix(" of every month"),
            onClick = { activePicker = SettingsPicker.RESET_DAY }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. Important: Security & Local Backup
        Text(
            text = stringResource(R.string.section_local_backup),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 2.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable { onToggleAppLock(!settings.appLockEnabled) }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = MeBudgetIcons.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.biometric_lock),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Switch(
                checked = settings.appLockEnabled,
                onCheckedChange = onToggleAppLock,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant
                )
            )
        }
        HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
        SettingsImportantRow(
            icon = MeBudgetIcons.Delete,
            title = stringResource(R.string.recently_deleted),
            value = if (settingsState.recentlyDeletedTransactions.isEmpty()) {
                "Empty"
            } else {
                "${settingsState.recentlyDeletedTransactions.size} saved"
            },
            onClick = { showRecentlyDeleted = true }
        )

        Spacer(modifier = Modifier.height(8.dp))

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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
            ) {
                Icon(
                    imageVector = MeBudgetIcons.Download,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp)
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
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 46.dp)
            ) {
                Icon(
                    imageVector = MeBudgetIcons.Upload,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(16.dp)
                )
                Text(
                    text = stringResource(R.string.import_csv),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Simpler UI & Input Preferences (compact 2x2 icon + dropdown grid)
        Text(
            text = stringResource(R.string.section_language_input),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CompactDropdownTile(
                    icon = MeBudgetIcons.Contrast,
                    label = stringResource(R.string.app_theme),
                    value = MeBudgetOptions.themeShortLabelFor(settings.themeMode),
                    onClick = { themeMenuOpen = true }
                )
                DropdownMenu(
                    expanded = themeMenuOpen,
                    onDismissRequest = { themeMenuOpen = false }
                ) {
                    MeBudgetOptions.themeModes.forEach { (raw, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            trailingIcon = if (settings.themeMode.name == raw) {
                                {
                                    Icon(
                                        imageVector = MeBudgetIcons.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                AppThemeMode.entries.firstOrNull { it.name == raw }?.let(onSelectThemeMode)
                                themeMenuOpen = false
                            }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                CompactDropdownTile(
                    icon = MeBudgetIcons.Globe,
                    label = stringResource(R.string.display_language),
                    value = MeBudgetOptions.languageShortLabelFor(
                        settings.uiLanguageTag,
                        MeBudgetOptions.uiLanguages
                    ),
                    onClick = { uiLangMenuOpen = true }
                )
                DropdownMenu(
                    expanded = uiLangMenuOpen,
                    onDismissRequest = { uiLangMenuOpen = false }
                ) {
                    MeBudgetOptions.uiLanguages.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            trailingIcon = if (settings.uiLanguageTag == option.tag) {
                                {
                                    Icon(
                                        imageVector = MeBudgetIcons.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectUiLanguage(option.tag)
                                uiLangMenuOpen = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                CompactDropdownTile(
                    icon = MeBudgetIcons.Mic,
                    label = stringResource(R.string.voice_language),
                    value = MeBudgetOptions.languageShortLabelFor(
                        settings.voiceLanguageTag,
                        MeBudgetOptions.voiceLanguages
                    ),
                    onClick = { voiceLangMenuOpen = true }
                )
                DropdownMenu(
                    expanded = voiceLangMenuOpen,
                    onDismissRequest = { voiceLangMenuOpen = false }
                ) {
                    MeBudgetOptions.voiceLanguages.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            trailingIcon = if (settings.voiceLanguageTag == option.tag) {
                                {
                                    Icon(
                                        imageVector = MeBudgetIcons.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                onSelectVoiceLanguage(option.tag)
                                voiceLangMenuOpen = false
                            }
                        )
                    }
                    if (!onDeviceVoiceAvailable) {
                        HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Voice settings",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            },
                            onClick = {
                                voiceLangMenuOpen = false
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_VOICE_INPUT_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        )
                    }
                }
            }

            val trackColor by animateColorAsState(
                targetValue = if (settings.autocorrectEnabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                animationSpec = tween(160),
                label = "autocorrect_track"
            )
            val thumbColor by animateColorAsState(
                targetValue = if (settings.autocorrectEnabled) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                animationSpec = tween(160),
                label = "autocorrect_thumb"
            )

            Surface(
                onClick = { onToggleAutocorrect(!settings.autocorrectEnabled) },
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .semantics {
                        role = Role.Switch
                        toggleableState = if (settings.autocorrectEnabled) {
                            ToggleableState.On
                        } else {
                            ToggleableState.Off
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = MeBudgetIcons.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.autocorrect_keywords),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (settings.autocorrectEnabled) "On" else "Off",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(18.dp)
                                .background(trackColor, RoundedCornerShape(999.dp))
                                .padding(2.dp),
                            contentAlignment = if (settings.autocorrectEnabled) {
                                Alignment.CenterEnd
                            } else {
                                Alignment.CenterStart
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .background(thumbColor, RoundedCornerShape(999.dp))
                            )
                        }
                    }
                }
            }
        }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(thickness = 1.dp, color = innerDividerColor)
            SettingsImportantRow(
                icon = MeBudgetIcons.Shield,
                title = stringResource(R.string.privacy_about_row),
                value = "",
                onClick = onOpenPrivacyAboutClick
            )

            Spacer(modifier = Modifier.weight(1f))
        }
    }

    if (showRecentlyDeleted) {
        RecentlyDeletedDialog(
            items = settingsState.recentlyDeletedTransactions,
            onRestore = onRestoreDeletedTransaction,
            onDismiss = { showRecentlyDeleted = false }
        )
    }

    when (activePicker) {
        SettingsPicker.CURRENCY -> {
            SimpleListPickerDialog(
                title = stringResource(R.string.default_currency),
                items = MeBudgetOptions.currencyOptions.map { it.code to "${it.code} — ${it.name}" },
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

        null -> Unit
    }
}

@Composable
private fun SettingsImportantRow(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
private fun CompactDropdownTile(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = MeBudgetIcons.ChevronDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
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
    helperText: String? = null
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
        confirmButton = {},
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
