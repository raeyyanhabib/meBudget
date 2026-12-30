package com.mebudget.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.domain.security.AppLockManager
import com.mebudget.app.domain.voice.OnDeviceVoiceManager
import com.mebudget.app.ui.AppTab
import com.mebudget.app.ui.BudgetSubTab
import com.mebudget.app.ui.MeBudgetViewModel
import com.mebudget.app.ui.components.AddEditCategoryDialog
import com.mebudget.app.ui.components.AddEditLoanDialog
import com.mebudget.app.ui.components.CoffeePaperBackground
import com.mebudget.app.ui.components.EditEntryDialog
import com.mebudget.app.ui.components.ExchangeRateDialog
import com.mebudget.app.ui.components.QuickEntryDock
import com.mebudget.app.ui.history.AllExpensesScreen
import com.mebudget.app.ui.home.HomeScreen
import com.mebudget.app.ui.onboarding.OnboardingScreen
import com.mebudget.app.ui.settings.PrivacyAboutScreen
import com.mebudget.app.ui.settings.SettingsScreen
import com.mebudget.app.ui.summary.SummaryScreen
import com.mebudget.app.ui.templates.TemplatesScreen
import com.mebudget.app.ui.theme.MeBudgetIcons
import com.mebudget.app.ui.theme.MeBudgetTheme
import com.mebudget.app.util.AppLogger
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Single-activity Compose host for meBudget.
 * Collects narrow [StateFlow]s at screen boundaries so typing never recomposes unrelated tabs.
 */
class MainActivity : AppCompatActivity() {

    private val viewModel: MeBudgetViewModel by viewModels {
        MeBudgetViewModel.Factory((application as MeBudgetApp).container)
    }

    private lateinit var voiceManager: OnDeviceVoiceManager
    private var appUnlocked by mutableStateOf(true)
    private var isAppLockEnabled = false
    private var lockPromptActive = false

    private val recordAudioLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        AppLogger.action("record_audio_permission_result", "granted=$granted")
        if (granted) {
            startVoiceCapture()
        } else {
            viewModel.showMessage("Microphone permission is needed for voice logging.")
        }
    }

    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) {
            AppLogger.action("csv_export_cancelled")
            return@registerForActivityResult
        }
        AppLogger.action("csv_export_uri_selected")
        viewModel.exportCsv(contentResolver, uri)
    }

    private val importCsvLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            AppLogger.action("csv_import_cancelled")
            return@registerForActivityResult
        }
        AppLogger.action("csv_import_uri_selected")
        viewModel.importCsv(contentResolver, uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        voiceManager = OnDeviceVoiceManager(
            context = this,
            onPartialResult = { partial -> viewModel.setVoiceListening(true, partial) },
            onFinalResult = { finalText -> viewModel.onVoiceFinalResult(finalText) },
            onNoSpeech = {
                AppLogger.action("voice_no_speech")
                viewModel.setVoiceListening(false, "")
                viewModel.showMessage("No speech detected.")
            },
            onError = { errorCode ->
                AppLogger.warn("Voice capture failed errorCode=$errorCode")
                viewModel.setVoiceListening(false, "")
                viewModel.showMessage("Offline voice unavailable. Check Voice language in Settings.")
            }
        )

        lifecycleScope.launch {
            val (lockEnabled, unlocked, canAuth) = withContext(Dispatchers.IO) {
                val initialSettings = (application as MeBudgetApp).container.settingsDataStore.settingsFlow.first()
                val enabled = initialSettings.appLockEnabled
                val sessionUnlocked = !enabled || AppLockManager.isUnlockedForCurrentSession(this@MainActivity)
                val authAvailable = enabled && AppLockManager.canAuthenticate(this@MainActivity)
                Triple(enabled, sessionUnlocked, authAvailable)
            }
            isAppLockEnabled = lockEnabled
            if (lockEnabled && !unlocked && canAuth) {
                appUnlocked = false
                triggerBiometricUnlock()
            }
        }

        setContent {
            val shell by viewModel.shellState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDarkTheme = when (shell.settings.themeMode) {
                AppThemeMode.SYSTEM -> systemDark
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            LaunchedEffect(resolvedDarkTheme) {
                val style = if (resolvedDarkTheme) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            MeBudgetTheme(darkTheme = resolvedDarkTheme) {
                val focusManager = LocalFocusManager.current

                LaunchedEffect(shell.settings.appLockEnabled) {
                    isAppLockEnabled = shell.settings.appLockEnabled
                }

                LaunchedEffect(shell.snackbarNotice?.id) {
                    val notice = shell.snackbarNotice ?: return@LaunchedEffect
                    delay(if (notice.undoLabel != null) 3_800L else 2_200L)
                    viewModel.clearMessage()
                }

                BackHandler(
                    enabled = appUnlocked && shell.isReady && shell.settings.onboardingComplete &&
                        (shell.showTemplatesScreen ||
                            shell.showAllExpensesScreen ||
                            shell.showPrivacyScreen ||
                            shell.activeTab != AppTab.LOG)
                ) {
                    when {
                        shell.showTemplatesScreen -> {
                            AppLogger.action("system_back_close_templates")
                            viewModel.closeTemplatesScreen()
                        }
                        shell.showAllExpensesScreen -> {
                            AppLogger.action("system_back_close_all_expenses")
                            viewModel.closeAllExpensesScreen()
                        }
                        shell.showPrivacyScreen -> {
                            AppLogger.action("system_back_close_privacy")
                            viewModel.closePrivacyScreen()
                        }
                        shell.activeTab == AppTab.BUDGET &&
                            viewModel.budgetState.value.budgetSubTab == BudgetSubTab.LOANS -> {
                            AppLogger.action("system_back_loans_to_expenses")
                            viewModel.selectBudgetSubTab(BudgetSubTab.EXPENSES)
                        }
                        else -> {
                            AppLogger.action("system_back_to_log")
                            viewModel.selectTab(AppTab.LOG)
                        }
                    }
                }

                CoffeePaperBackground(isDark = resolvedDarkTheme) {
                    when {
                        !appUnlocked -> LockedScreen(onUnlockClick = { triggerBiometricUnlock() })
                        !shell.isReady -> BrandedLoadingScreen()
                        !shell.settings.onboardingComplete -> OnboardingScreen(
                            initialCurrency = shell.settings.defaultCurrency,
                            onComplete = { seeds, customCategories, currency ->
                                viewModel.completeOnboarding(seeds, customCategories, currency)
                            }
                        )
                        else -> {
                            Scaffold(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .imePadding(),
                                containerColor = Color.Transparent,
                                bottomBar = {
                                    val showBottomNav = !shell.showTemplatesScreen &&
                                        !shell.showAllExpensesScreen &&
                                        !shell.showPrivacyScreen
                                    val dockState by viewModel.entryDockState.collectAsStateWithLifecycle()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (!showBottomNav) Modifier.navigationBarsPadding()
                                                else Modifier
                                            )
                                    ) {
                                        QuickEntryDock(
                                            entryInput = dockState.entryInput,
                                            isListening = dockState.isListening,
                                            partialVoiceText = dockState.partialVoiceText,
                                            snackbarNotice = shell.snackbarNotice,
                                            isDarkTheme = resolvedDarkTheme,
                                            onInputFocused = {
                                                if (shell.activeTab != AppTab.LOG ||
                                                    shell.showTemplatesScreen ||
                                                    shell.showAllExpensesScreen
                                                ) {
                                                    viewModel.selectTab(AppTab.LOG)
                                                }
                                            },
                                            onEntryInputChange = { text ->
                                                if (shell.activeTab != AppTab.LOG ||
                                                    shell.showTemplatesScreen ||
                                                    shell.showAllExpensesScreen
                                                ) {
                                                    viewModel.selectTab(AppTab.LOG)
                                                }
                                                viewModel.onEntryInputChange(text)
                                            },
                                            onSubmit = { viewModel.savePreviewEntry() },
                                            onMicClick = {
                                                if (shell.activeTab != AppTab.LOG ||
                                                    shell.showTemplatesScreen ||
                                                    shell.showAllExpensesScreen
                                                ) {
                                                    viewModel.selectTab(AppTab.LOG)
                                                }
                                                requestVoiceWithPermission()
                                            },
                                            onConfirmVoiceClick = {
                                                AppLogger.action("voice_manual_confirm_click")
                                                voiceManager.stopAndFinalize()
                                            },
                                            onCancelVoiceClick = {
                                                AppLogger.action("voice_cancel_click")
                                                voiceManager.destroy()
                                                viewModel.setVoiceListening(false, "")
                                            },
                                            onUndoNoticeClick = { viewModel.undoLastAction() },
                                            onDismissNotice = { viewModel.clearMessage() }
                                        )
                                        if (showBottomNav) {
                                            MeBudgetBottomBar(
                                                activeTab = shell.activeTab,
                                                onTabSelected = { tab ->
                                                    if (tab != AppTab.LOG) focusManager.clearFocus()
                                                    viewModel.selectTab(tab)
                                                }
                                            )
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                val contentModifier = Modifier.padding(innerPadding)

                                if (shell.showTemplatesScreen) {
                                    TemplatesScreen(
                                        categories = shell.categories,
                                        defaultCurrency = shell.settings.defaultCurrency,
                                        onBackClick = { viewModel.closeTemplatesScreen() },
                                        onAddClick = { viewModel.openAddBudgetDialog() },
                                        onEditClick = { viewModel.openEditCategoryDialog(it) },
                                        modifier = contentModifier
                                    )
                                } else if (shell.showAllExpensesScreen) {
                                    val allExpensesState by viewModel.allExpensesState.collectAsStateWithLifecycle()
                                    AllExpensesScreen(
                                        allExpensesState = allExpensesState,
                                        categoriesById = shell.categoriesById,
                                        onSearchQueryChange = { viewModel.onAllExpensesSearchChange(it) },
                                        onBackClick = { viewModel.closeAllExpensesScreen() },
                                        onEditTransaction = { viewModel.openEditTransactionDialog(it) },
                                        onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                        modifier = contentModifier
                                    )
                                } else if (shell.showPrivacyScreen) {
                                    PrivacyAboutScreen(
                                        onBackClick = { viewModel.closePrivacyScreen() },
                                        onShowMessage = { viewModel.showMessage(it) },
                                        modifier = contentModifier
                                    )
                                } else {
                                    Crossfade(
                                        targetState = shell.activeTab,
                                        animationSpec = tween(180),
                                        label = "main_tab"
                                    ) { tab ->
                                        when (tab) {
                                            AppTab.LOG -> {
                                                val homeState by viewModel.homeState.collectAsStateWithLifecycle()
                                                val parsedPreview by viewModel.parsedPreview.collectAsStateWithLifecycle()
                                                val dockState by viewModel.entryDockState.collectAsStateWithLifecycle()
                                                HomeScreen(
                                                    homeState = homeState,
                                                    categoriesById = shell.categoriesById,
                                                    parsedPreview = parsedPreview,
                                                    entryInput = dockState.entryInput,
                                                    onEditPreviewClick = { viewModel.openEditDraftFromPreview() },
                                                    onSavePreviewClick = { viewModel.savePreviewEntry() },
                                                    onDiscardPreviewClick = { viewModel.clearEntryInput() },
                                                    onEditTransaction = { viewModel.openEditTransactionDialog(it) },
                                                    onDeleteTransaction = { viewModel.deleteTransaction(it) },
                                                    onOpenAllExpensesClick = { viewModel.openAllExpensesScreen() },
                                                    onSwitchToMidMonthCycle = { viewModel.updateCycleResetDay(it) },
                                                    onKeepFirstOfMonthCycle = { viewModel.keepFirstOfMonthCycle() },
                                                    modifier = contentModifier
                                                )
                                            }

                                            AppTab.BUDGET -> {
                                                val budgetState by viewModel.budgetState.collectAsStateWithLifecycle()
                                                SummaryScreen(
                                                    uiState = budgetState,
                                                    onSelectBudgetSubTab = { viewModel.selectBudgetSubTab(it) },
                                                    onSelectCycleKey = { viewModel.selectCycleKey(it) },
                                                    onOpenExchangeRateDialog = { viewModel.openExchangeRateDialog(it) },
                                                    onEditCategoryClick = { viewModel.openEditCategoryDialog(it) },
                                                    onManageTemplatesClick = { viewModel.openTemplatesScreen() },
                                                    onOpenAllExpensesClick = { viewModel.openAllExpensesScreen() },
                                                    onAddLoanClick = { viewModel.openAddLoanDialog() },
                                                    onEditLoanClick = { viewModel.openEditLoanDialog(it) },
                                                    onToggleLoanReturned = { viewModel.toggleLoanReturned(it) },
                                                    onDismissLoanReminder = { viewModel.dismissLoanResetReminder() },
                                                    modifier = contentModifier
                                                )
                                            }

                                            AppTab.SETTINGS -> {
                                                val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
                                                SettingsScreen(
                                                    settingsState = settingsState,
                                                    onSelectDefaultCurrency = { viewModel.updateDefaultCurrency(it) },
                                                    onSelectResetDay = { viewModel.updateCycleResetDay(it) },
                                                    onManageCategoriesClick = { viewModel.openTemplatesScreen() },
                                                    onSelectUiLanguage = { tag ->
                                                        viewModel.updateUiLanguage(tag)
                                                        AppCompatDelegate.setApplicationLocales(
                                                            LocaleListCompat.forLanguageTags(tag)
                                                        )
                                                    },
                                                    onSelectVoiceLanguage = { viewModel.updateVoiceLanguage(it) },
                                                    onSelectThemeMode = { viewModel.updateThemeMode(it) },
                                                    onToggleAutocorrect = { viewModel.setAutocorrectEnabled(it) },
                                                    onToggleAppLock = { enabled ->
                                                        if (enabled && !AppLockManager.canAuthenticate(this@MainActivity)) {
                                                            AppLogger.warn("App lock toggle rejected: no biometric or screen lock configured")
                                                            viewModel.showMessage("Set up fingerprint or screen lock in Android Settings first.")
                                                        } else {
                                                            isAppLockEnabled = enabled
                                                            viewModel.setAppLockEnabled(enabled)
                                                            if (enabled) {
                                                                AppLockManager.markUnlocked(this@MainActivity)
                                                            } else {
                                                                AppLockManager.clearUnlockedSession(this@MainActivity)
                                                            }
                                                            appUnlocked = true
                                                        }
                                                    },
                                                    onRestoreDeletedTransaction = { viewModel.restoreDeletedTransaction(it) },
                                                    onExportCsvClick = {
                                                        AppLogger.action("csv_export_click")
                                                        exportCsvLauncher.launch("meBudget-${LocalDate.now()}.csv")
                                                    },
                                                    onImportCsvClick = {
                                                        AppLogger.action("csv_import_click")
                                                        importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*"))
                                                    },
                                                    onOpenPrivacyAboutClick = { viewModel.openPrivacyScreen() },
                                                    modifier = contentModifier
                                                )
                                            }
                                        }
                                    }
                                }

                                if (shell.showAddBudgetDialog) {
                                    AddEditCategoryDialog(
                                        defaultCurrency = shell.settings.defaultCurrency,
                                        existing = shell.editingCategory,
                                        onSave = { id, name, limit, keywords, colorHex ->
                                            viewModel.upsertCategory(id, name, limit, keywords, colorHex)
                                        },
                                        onDelete = { viewModel.deleteCategory(it) },
                                        onDismiss = { viewModel.dismissCategoryDialog() }
                                    )
                                }

                                if (shell.showLoanDialog) {
                                    AddEditLoanDialog(
                                        defaultCurrency = shell.settings.defaultCurrency,
                                        existing = shell.editingLoan,
                                        onSave = { id, timestamp, isReturned, returnedAt, person, amount, currency, note, direction ->
                                            viewModel.upsertLoan(
                                                existingId = id,
                                                existingTimestamp = timestamp,
                                                existingIsReturned = isReturned,
                                                existingReturnedAt = returnedAt,
                                                personName = person,
                                                amount = amount,
                                                currencyCode = currency,
                                                note = note,
                                                direction = direction
                                            )
                                        },
                                        onDelete = { viewModel.deleteLoan(it) },
                                        onDismiss = { viewModel.dismissLoanDialog() }
                                    )
                                }

                                shell.editingDraft?.let { draft ->
                                    val existingTx = draft.existingTransaction
                                    EditEntryDialog(
                                        draft = draft,
                                        categories = shell.categories,
                                        onSave = { viewModel.saveEditedDraft(it) },
                                        onDelete = {
                                            if (existingTx != null) {
                                                viewModel.deleteTransaction(existingTx)
                                            } else {
                                                viewModel.discardEditingDraft()
                                            }
                                        },
                                        onDismiss = { viewModel.dismissEditDraft() }
                                    )
                                }

                                shell.exchangeRatePromptCurrency?.let { foreignCurrency ->
                                    ExchangeRateDialog(
                                        fromCurrency = foreignCurrency,
                                        defaultCurrency = shell.settings.defaultCurrency,
                                        initialRate = shell.selectedCycleRates[foreignCurrency],
                                        onConfirmRate = { rate ->
                                            viewModel.saveExchangeRate(foreignCurrency, rate)
                                        },
                                        onDismiss = { viewModel.dismissExchangeRateDialog() }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        if (!isAppLockEnabled) return
        lifecycleScope.launch {
            val (canAuth, unlocked) = withContext(Dispatchers.IO) {
                val auth = AppLockManager.canAuthenticate(this@MainActivity)
                val ok = if (auth) AppLockManager.isUnlockedForCurrentSession(this@MainActivity) else true
                auth to ok
            }
            if (canAuth && !unlocked) {
                appUnlocked = false
                triggerBiometricUnlock()
            } else {
                appUnlocked = true
            }
        }
    }

    override fun onStop() {
        if (::voiceManager.isInitialized && viewModel.entryDockState.value.isListening) {
            AppLogger.action("voice_stopped_on_background")
            voiceManager.destroy()
            viewModel.setVoiceListening(false, "")
        }
        super.onStop()
    }

    private fun requestVoiceWithPermission() {
        AppLogger.action("voice_button_click")
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startVoiceCapture()
        } else {
            recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startVoiceCapture() {
        val langTag = viewModel.shellState.value.settings.voiceLanguageTag
        viewModel.setVoiceListening(true, "")
        voiceManager.startListening(langTag)
    }

    private fun triggerBiometricUnlock() {
        if (lockPromptActive) return
        if (!AppLockManager.canAuthenticate(this)) {
            appUnlocked = true
            return
        }
        lockPromptActive = true
        AppLockManager.authenticate(
            activity = this,
            title = getString(R.string.app_lock_title),
            subtitle = getString(R.string.app_lock_subtitle),
            onSuccess = {
                lockPromptActive = false
                AppLockManager.markUnlocked(this)
                appUnlocked = true
            },
            onFailure = {
                lockPromptActive = false
            }
        )
    }

    override fun onDestroy() {
        if (::voiceManager.isInitialized) {
            voiceManager.destroy()
        }
        super.onDestroy()
    }
}

@Composable
private fun MeBudgetBottomBar(
    activeTab: AppTab,
    onTabSelected: (AppTab) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BottomNavItem(
                    label = stringResource(R.string.nav_home),
                    icon = MeBudgetIcons.EditNote,
                    selected = activeTab == AppTab.LOG,
                    onClick = { onTabSelected(AppTab.LOG) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_summary),
                    icon = MeBudgetIcons.PieChart,
                    selected = activeTab == AppTab.BUDGET,
                    onClick = { onTabSelected(AppTab.BUDGET) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_settings),
                    icon = MeBudgetIcons.Tune,
                    selected = activeTab == AppTab.SETTINGS,
                    onClick = { onTabSelected(AppTab.SETTINGS) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = if (selected) {
                MaterialTheme.typography.labelLarge
            } else {
                MaterialTheme.typography.labelSmall
            },
            color = tint,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun BrandedLoadingScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun LockedScreen(onUnlockClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Icon(
                imageVector = MeBudgetIcons.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = stringResource(R.string.app_lock_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.app_lock_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onUnlockClick,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Unlock")
            }
        }
    }
}
