package com.mebudget.app.ui

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mebudget.app.AppContainer
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.DeletedTransactionEntity
import com.mebudget.app.data.local.ExchangeRateEntity
import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.data.prefs.UserSettings
import com.mebudget.app.domain.cycle.BillingCycle
import com.mebudget.app.domain.cycle.BillingCycleHelper
import com.mebudget.app.domain.cycle.LoanReminderHelper
import com.mebudget.app.domain.entry.SaveEntryResult
import com.mebudget.app.domain.parser.CategoryKeywordIndex
import com.mebudget.app.domain.parser.CategoryTemplateSeed
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.domain.parser.TransactionParser
import com.mebudget.app.domain.parser.TriggerDictionary
import com.mebudget.app.ui.state.AllExpensesUiState
import com.mebudget.app.ui.state.AppShellUiState
import com.mebudget.app.ui.state.BudgetUiState
import com.mebudget.app.ui.state.DayExpenseGroup
import com.mebudget.app.ui.state.EntryDockUiState
import com.mebudget.app.ui.state.HomeUiState
import com.mebudget.app.ui.state.SettingsUiState
import com.mebudget.app.util.AppLogger
import com.mebudget.app.widget.QuickLogWidgetUpdater
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab { LOG, BUDGET, SETTINGS }
enum class BudgetSubTab { EXPENSES, LOANS }

data class EditableDraft(
    val type: String,
    val amount: Double,
    val currencyCode: String,
    val categoryId: Int?,
    val note: String,
    val rawText: String,
    val personName: String = "",
    val loanDirection: String = LoanDirection.GIVEN,
    val existingTransactionId: Int? = null,
    val existingTimestamp: Long? = null,
    val existingTransaction: TransactionEntity? = null
)

data class CategorySpendSummary(
    val category: CategoryEntity,
    val spentInDefaultCurrency: Double
)

data class SnackbarNotice(
    val message: String,
    val undoLabel: String? = null,
    val id: Long = System.nanoTime()
)

private sealed interface UndoAction {
    data class RestoreTransaction(
        val transaction: TransactionEntity,
        val deletedRecordId: Int? = null
    ) : UndoAction
    data class DeleteInsertedTransaction(val transaction: TransactionEntity) : UndoAction
    data class RestoreCategory(
        val category: CategoryEntity,
        val linkedTransactionIds: List<Int>
    ) : UndoAction
    data class RestoreLoan(val loan: LoanEntity) : UndoAction
    data class DeleteInsertedLoan(val loan: LoanEntity) : UndoAction
}

private data class NavAndDialogState(
    val activeTab: AppTab = AppTab.LOG,
    val budgetSubTab: BudgetSubTab = BudgetSubTab.EXPENSES,
    val showTemplatesScreen: Boolean = false,
    val showAllExpensesScreen: Boolean = false,
    val showPrivacyScreen: Boolean = false,
    val selectedCycleOffset: Int = 0,
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val showLoanDialog: Boolean = false,
    val editingLoan: LoanEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,
    val snackbarNotice: SnackbarNotice? = null
)

private data class HomeTotals(
    val spent: Double,
    val allowances: Double
)

private data class SelectedCycleSnapshot(
    val selectedCycle: BillingCycle,
    val recentCyclesOldestFirst: List<BillingCycle>,
    val totals: HomeTotals,
    val categorySpends: Map<Int, Double>,
    val uncategorizedSpent: Double,
    val foreignCurrencies: List<String>,
    val ratesMap: Map<String, Double>
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MeBudgetViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val navState = MutableStateFlow(NavAndDialogState())
    private val _entryDockState = MutableStateFlow(EntryDockUiState())
    val entryDockState: StateFlow<EntryDockUiState> = _entryDockState.asStateFlow()

    private val allExpensesQuery = MutableStateFlow("")
    private var pendingUndo: UndoAction? = null

    private val settingsFlow = container.settingsDataStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserSettings()
        )

    private val categoriesFlow = container.categoryDao.observeAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val categoriesByIdFlow = categoriesFlow
        .map { list -> list.associateBy { it.id } }
        .flowOn(Dispatchers.Default)

    private val keywordIndexFlow = categoriesFlow
        .map { CategoryKeywordIndex.from(it) }
        .flowOn(Dispatchers.Default)

    private val currentCycleFlow = settingsFlow
        .map { BillingCycleHelper.recentCycles(it.cycleResetDay, count = 1).first() }
        .distinctUntilChanged()

    private val selectedCycleInfoFlow = combine(
        settingsFlow.map { it.cycleResetDay }.distinctUntilChanged(),
        navState.map { it.selectedCycleOffset }.distinctUntilChanged()
    ) { resetDay, offset ->
        val cycles = BillingCycleHelper.recentCycles(resetDay, count = 3)
        val safeOffset = offset.coerceIn(0, cycles.lastIndex)
        cycles[safeOffset] to cycles.reversed()
    }.distinctUntilChanged()

    private val selectedRatesMapFlow = selectedCycleInfoFlow
        .flatMapLatest { (selectedCycle, _) ->
            container.exchangeRateDao.observeRatesForCycle(selectedCycle.cycleKey)
        }
        .map { list -> list.associate { it.fromCurrency.uppercase(Locale.ROOT) to it.toDefaultRate } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val shellState: StateFlow<AppShellUiState> = combine(
        settingsFlow,
        categoriesFlow,
        categoriesByIdFlow,
        selectedRatesMapFlow,
        navState
    ) { settings, categories, categoriesById, selectedRates, nav ->
        AppShellUiState(
            isReady = true,
            activeTab = nav.activeTab,
            showTemplatesScreen = nav.showTemplatesScreen,
            showAllExpensesScreen = nav.showAllExpensesScreen,
            showPrivacyScreen = nav.showPrivacyScreen,
            settings = settings,
            categories = categories,
            categoriesById = categoriesById,
            showAddBudgetDialog = nav.showAddBudgetDialog,
            editingCategory = nav.editingCategory,
            showLoanDialog = nav.showLoanDialog,
            editingLoan = nav.editingLoan,
            editingDraft = nav.editingDraft,
            exchangeRatePromptCurrency = nav.exchangeRatePromptCurrency,
            selectedCycleRates = selectedRates,
            snackbarNotice = nav.snackbarNotice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppShellUiState()
    )

    private val debouncedEntryInput = _entryDockState
        .map { it.entryInput }
        .distinctUntilChanged()
        .debounce { text ->
            if (text.isBlank() || text.none { it.isDigit() }) 0L else PREVIEW_DEBOUNCE_MS
        }

    val parsedPreview: StateFlow<ParsedTransaction?> = combine(
        debouncedEntryInput,
        keywordIndexFlow,
        settingsFlow.map { it.defaultCurrency to it.autocorrectEnabled }.distinctUntilChanged()
    ) { input, index, (defaultCurrency, autocorrect) ->
        if (input.isBlank() || input.none { it.isDigit() }) {
            null
        } else {
            TransactionParser.parse(
                input = input,
                defaultCurrency = defaultCurrency,
                keywordIndex = index,
                autocorrectEnabled = autocorrect
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val homeTotalsFlow = currentCycleFlow.flatMapLatest { cycle ->
        combine(
            container.transactionDao.observeCycleTotalsByCurrency(cycle.startMillis, cycle.endMillis),
            container.exchangeRateDao.observeRatesForCycle(cycle.cycleKey),
            settingsFlow.map { it.defaultCurrency }.distinctUntilChanged()
        ) { totals, rates, defaultCurrency ->
            val ratesMap = rates.associate { it.fromCurrency.uppercase(Locale.ROOT) to it.toDefaultRate }
            var spent = 0.0
            var allowances = 0.0
            for (row in totals) {
                val converted = convertTotal(row.total, row.currencyCode, defaultCurrency, ratesMap)
                if (row.type == "ALLOWANCE") allowances += converted else spent += converted
            }
            HomeTotals(spent = spent, allowances = allowances)
        }
    }

    val homeState: StateFlow<HomeUiState> = run {
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val todayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val tomorrowStart = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val yesterdayStart = today.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        combine(
            settingsFlow.map {
                Triple(it.defaultCurrency, it.firstLaunchDayOfMonth, it.midMonthPromptHandled)
            }.distinctUntilChanged(),
            homeTotalsFlow,
            container.transactionDao.observeByRange(todayStart, tomorrowStart),
            container.transactionDao.observeByRange(yesterdayStart, todayStart),
            container.transactionDao.observeHasTransactionsBefore(todayStart)
        ) { (defaultCurrency, firstLaunchDay, midMonthHandled), totals, todayTxs, yestTxs, hasPast ->
            val showMidMonthPrompt = firstLaunchDay != null &&
                !midMonthHandled &&
                BillingCycleHelper.shouldPromptMidMonthCycle(firstLaunchDay)

            HomeUiState(
                defaultCurrency = defaultCurrency,
                firstLaunchDayOfMonth = firstLaunchDay,
                currentCycleSpent = totals.spent,
                currentCycleAllowances = totals.allowances,
                currentCycleNetRemaining = totals.allowances - totals.spent,
                todayTransactions = todayTxs,
                yesterdayTransactions = yestTxs,
                hasPastTransactions = hasPast,
                showMidMonthCyclePrompt = showMidMonthPrompt
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState()
        )
    }

    private val selectedCycleSnapshotFlow = selectedCycleInfoFlow.flatMapLatest { (selectedCycle, oldestFirst) ->
        combine(
            container.transactionDao.observeCycleTotalsByCurrency(selectedCycle.startMillis, selectedCycle.endMillis),
            container.transactionDao.observeCategoryTotalsByCurrency(selectedCycle.startMillis, selectedCycle.endMillis),
            container.exchangeRateDao.observeRatesForCycle(selectedCycle.cycleKey),
            settingsFlow.map { it.defaultCurrency }.distinctUntilChanged()
        ) { cycleTotals, catTotals, rates, defaultCurrency ->
            val ratesMap = rates.associate { it.fromCurrency.uppercase(Locale.ROOT) to it.toDefaultRate }
            val defaultUpper = defaultCurrency.uppercase(Locale.ROOT)

            var spent = 0.0
            var allowances = 0.0
            val foreignSet = sortedSetOf<String>()
            for (row in cycleTotals) {
                val cur = row.currencyCode.uppercase(Locale.ROOT)
                if (cur != defaultUpper) foreignSet.add(cur)
                val converted = convertTotal(row.total, cur, defaultCurrency, ratesMap)
                if (row.type == "ALLOWANCE") allowances += converted else spent += converted
            }

            val spendByCategory = mutableMapOf<Int, Double>()
            var uncategorized = 0.0
            for (row in catTotals) {
                val converted = convertTotal(row.total, row.currencyCode, defaultCurrency, ratesMap)
                val catId = row.categoryId
                if (catId != null) {
                    spendByCategory[catId] = (spendByCategory[catId] ?: 0.0) + converted
                } else {
                    uncategorized += converted
                }
            }

            SelectedCycleSnapshot(
                selectedCycle = selectedCycle,
                recentCyclesOldestFirst = oldestFirst,
                totals = HomeTotals(spent = spent, allowances = allowances),
                categorySpends = spendByCategory,
                uncategorizedSpent = uncategorized,
                foreignCurrencies = foreignSet.toList(),
                ratesMap = ratesMap
            )
        }
    }

    val budgetState: StateFlow<BudgetUiState> = combine(
        selectedCycleSnapshotFlow,
        categoriesFlow,
        container.loanDao.observeAll(),
        navState.map { it.budgetSubTab }.distinctUntilChanged(),
        combine(
            settingsFlow.map {
                Triple(it.defaultCurrency, it.cycleResetDay, it.lastLoanReminderDismissedCycleKey)
            }.distinctUntilChanged(),
            currentCycleFlow,
            ::Pair
        )
    ) { snapshot, categories, loans, subTab, (settingsTuple, currentCycle) ->
        val (defaultCurrency, cycleResetDay, dismissedCycleKey) = settingsTuple
        val categorySummaries = categories.map { cat ->
            CategorySpendSummary(
                category = cat,
                spentInDefaultCurrency = snapshot.categorySpends[cat.id] ?: 0.0
            )
        }.sortedByDescending { it.spentInDefaultCurrency }

        val activeLoans = loans.filter { !it.isReturned }
        val activeGiven = activeLoans.filter { it.direction != LoanDirection.TAKEN }
        val activeTaken = activeLoans.filter { it.direction == LoanDirection.TAKEN }

        val outstandingByCurrency = activeLoans
            .groupBy { it.currencyCode.uppercase(Locale.ROOT) }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
        val toReceiveByCurrency = activeGiven
            .groupBy { it.currencyCode.uppercase(Locale.ROOT) }
            .mapValues { (_, items) -> items.sumOf { it.amount } }
        val toGiveBackByCurrency = activeTaken
            .groupBy { it.currencyCode.uppercase(Locale.ROOT) }
            .mapValues { (_, items) -> items.sumOf { it.amount } }

        val showResetReminder = LoanReminderHelper.shouldShowResetDayReminder(
            today = LocalDate.now(),
            cycleResetDay = cycleResetDay,
            currentCycleKey = currentCycle.cycleKey,
            currentCycleStartMillis = currentCycle.startMillis,
            dismissedCycleKey = dismissedCycleKey,
            pendingLoans = activeLoans
        )

        BudgetUiState(
            budgetSubTab = subTab,
            defaultCurrency = defaultCurrency,
            recentCyclesOldestFirst = snapshot.recentCyclesOldestFirst,
            selectedCycleKey = snapshot.selectedCycle.cycleKey,
            selectedCycleSpent = snapshot.totals.spent,
            selectedCycleAllowances = snapshot.totals.allowances,
            selectedCycleNetRemaining = snapshot.totals.allowances - snapshot.totals.spent,
            selectedCycleCategorySpends = categorySummaries,
            selectedCycleUncategorizedSpent = snapshot.uncategorizedSpent,
            selectedCycleForeignCurrencies = snapshot.foreignCurrencies,
            selectedCycleRates = snapshot.ratesMap,
            loans = loans,
            activeLoanCount = activeLoans.size,
            settledLoanCount = loans.size - activeLoans.size,
            outstandingLoansByCurrency = outstandingByCurrency,
            toReceiveByCurrency = toReceiveByCurrency,
            toGiveBackByCurrency = toGiveBackByCurrency,
            openToReceiveCount = activeGiven.size,
            openToGiveBackCount = activeTaken.size,
            showResetDayLoanReminder = showResetReminder,
            reminderCycleKey = currentCycle.cycleKey,
            cycleResetDay = cycleResetDay
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BudgetUiState()
        )

    // Full transactions table is observed ONLY while All Expenses is open.
    val allExpensesState: StateFlow<AllExpensesUiState> = navState
        .map { it.showAllExpensesScreen }
        .distinctUntilChanged()
        .flatMapLatest { isOpen ->
            if (!isOpen) {
                flowOf(AllExpensesUiState())
            } else {
                combine(
                    container.transactionDao.observeAll(),
                    categoriesByIdFlow,
                    allExpensesQuery
                ) { allTxs, categoriesById, rawQuery ->
                    val q = rawQuery.trim().lowercase(Locale.ROOT)
                    val filtered = if (q.isEmpty()) {
                        allTxs
                    } else {
                        allTxs.filter { tx ->
                            val categoryName = tx.categoryId?.let { categoriesById[it]?.name }.orEmpty()
                            val typeLabel = if (tx.type == "ALLOWANCE") "allowance" else "expense"
                            val amountText = if (tx.amount % 1.0 == 0.0) {
                                tx.amount.toLong().toString()
                            } else {
                                tx.amount.toString()
                            }
                            tx.note.lowercase(Locale.ROOT).contains(q) ||
                                tx.rawText.lowercase(Locale.ROOT).contains(q) ||
                                categoryName.lowercase(Locale.ROOT).contains(q) ||
                                typeLabel.contains(q) ||
                                amountText.contains(q) ||
                                tx.currencyCode.lowercase(Locale.ROOT).contains(q)
                        }
                    }

                    val zoneId = ZoneId.systemDefault()
                    val groups = filtered
                        .groupBy { tx -> Instant.ofEpochMilli(tx.timestamp).atZone(zoneId).toLocalDate() }
                        .entries
                        .sortedByDescending { it.key }
                        .map { (date, items) ->
                            DayExpenseGroup(
                                dateEpochDay = date.toEpochDay(),
                                headerLabel = Formatters.formatDayHeader(items.first().timestamp, zoneId),
                                transactions = items
                            )
                        }

                    AllExpensesUiState(
                        searchQuery = rawQuery,
                        groupedDays = groups,
                        totalCount = filtered.size
                    )
                }.flowOn(Dispatchers.Default)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AllExpensesUiState()
        )

    val settingsState: StateFlow<SettingsUiState> = combine(
        settingsFlow,
        categoriesFlow.map { it.size }.distinctUntilChanged(),
        container.deletedTransactionDao.observeRecent()
    ) { settings, categoryCount, recentlyDeleted ->
        SettingsUiState(
            settings = settings,
            categoryCount = categoryCount,
            recentlyDeletedTransactions = recentlyDeleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsDataStore.recordFirstLaunchDayIfUnset(LocalDate.now().dayOfMonth)
        }
    }

    private fun convertTotal(
        total: Double,
        currencyCode: String,
        defaultCurrency: String,
        rates: Map<String, Double>
    ): Double =
        if (currencyCode.equals(defaultCurrency, ignoreCase = true)) {
            total
        } else {
            total * (rates[currencyCode.uppercase(Locale.ROOT)] ?: 0.0)
        }

    fun completeOnboarding(
        selectedSeeds: List<CategoryTemplateSeed>,
        customCategories: List<CategoryEntity>,
        defaultCurrency: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsDataStore.setDefaultCurrency(defaultCurrency)
            val entities = selectedSeeds.map { it.toEntity() } + customCategories
            if (entities.isNotEmpty()) {
                container.categoryDao.insertAll(entities)
            }
            container.settingsDataStore.setOnboardingComplete(true)
            QuickLogWidgetUpdater.updateAll(container.appContext)
            AppLogger.action(
                "onboarding_complete",
                "currency=$defaultCurrency categories=${entities.size}"
            )
        }
    }

    fun selectTab(tab: AppTab) {
        AppLogger.action("tab_selected", "tab=${tab.name}")
        navState.value = navState.value.copy(
            activeTab = tab,
            showTemplatesScreen = false,
            showAllExpensesScreen = false,
            showPrivacyScreen = false
        )
    }

    fun selectBudgetSubTab(subTab: BudgetSubTab) {
        AppLogger.action("budget_subtab_selected", "subTab=${subTab.name}")
        navState.value = navState.value.copy(budgetSubTab = subTab)
    }

    fun openTemplatesScreen() {
        AppLogger.action("open_templates")
        navState.value = navState.value.copy(
            showTemplatesScreen = true,
            showAllExpensesScreen = false,
            showPrivacyScreen = false
        )
    }

    fun closeTemplatesScreen() {
        AppLogger.action("close_templates")
        navState.value = navState.value.copy(showTemplatesScreen = false)
    }

    fun openAllExpensesScreen() {
        AppLogger.action("open_all_expenses")
        navState.value = navState.value.copy(
            showAllExpensesScreen = true,
            showPrivacyScreen = false
        )
    }

    fun closeAllExpensesScreen() {
        AppLogger.action("close_all_expenses")
        allExpensesQuery.value = ""
        navState.value = navState.value.copy(showAllExpensesScreen = false)
    }

    fun openPrivacyScreen() {
        AppLogger.action("open_privacy_about")
        navState.value = navState.value.copy(
            showPrivacyScreen = true,
            showTemplatesScreen = false,
            showAllExpensesScreen = false
        )
    }

    fun closePrivacyScreen() {
        AppLogger.action("close_privacy_about")
        navState.value = navState.value.copy(showPrivacyScreen = false)
    }

    fun onAllExpensesSearchChange(query: String) {
        allExpensesQuery.value = query
    }

    fun selectCycleKey(cycleKey: String) {
        val current = budgetState.value.recentCyclesOldestFirst
        val indexFromOldest = current.indexOfFirst { it.cycleKey == cycleKey }
        if (indexFromOldest >= 0) {
            val offsetFromNewest = (current.lastIndex - indexFromOldest).coerceAtLeast(0)
            AppLogger.action("cycle_selected", "cycle=$cycleKey offset=$offsetFromNewest")
            navState.value = navState.value.copy(selectedCycleOffset = offsetFromNewest)
        }
    }

    fun onEntryInputChange(value: String) {
        _entryDockState.value = _entryDockState.value.copy(entryInput = value)
    }

    fun setVoiceListening(listening: Boolean, partialText: String = "") {
        _entryDockState.value = _entryDockState.value.copy(
            isListening = listening,
            partialVoiceText = partialText
        )
    }

    fun onVoiceFinalResult(transcript: String) {
        AppLogger.action("voice_final_applied", "chars=${transcript.trim().length}")
        _entryDockState.value = _entryDockState.value.copy(
            isListening = false,
            partialVoiceText = "",
            entryInput = transcript.trim()
        )
    }

    fun openEditDraftFromPreview() {
        val raw = _entryDockState.value.entryInput.trim()
        if (raw.isEmpty()) return
        val currentSettings = settingsFlow.value
        val preview = TransactionParser.parse(
            input = raw,
            defaultCurrency = currentSettings.defaultCurrency,
            categories = categoriesFlow.value,
            autocorrectEnabled = currentSettings.autocorrectEnabled
        )
        AppLogger.action("preview_edit_open", "type=${preview.type} currency=${preview.currencyCode}")
        navState.value = navState.value.copy(
            editingDraft = EditableDraft(
                type = preview.type,
                amount = preview.amount ?: 0.0,
                currencyCode = preview.currencyCode,
                categoryId = preview.categoryId,
                note = preview.displayText,
                rawText = raw,
                personName = preview.personName.orEmpty(),
                loanDirection = preview.loanDirection
            )
        )
    }

    fun openEditTransactionDialog(tx: TransactionEntity) {
        AppLogger.action("transaction_edit_open", "id=${tx.id} type=${tx.type}")
        navState.value = navState.value.copy(
            editingDraft = EditableDraft(
                type = tx.type,
                amount = tx.amount,
                currencyCode = tx.currencyCode,
                categoryId = tx.categoryId,
                note = tx.note,
                rawText = tx.rawText,
                existingTransactionId = tx.id,
                existingTimestamp = tx.timestamp,
                existingTransaction = tx
            )
        )
    }

    fun dismissEditDraft() {
        AppLogger.action("edit_draft_dismiss")
        navState.value = navState.value.copy(editingDraft = null)
    }

    fun clearEntryInput() {
        AppLogger.action("preview_discard_click")
        _entryDockState.value = _entryDockState.value.copy(entryInput = "")
    }

    fun discardEditingDraft() {
        AppLogger.action("edit_draft_discard")
        navState.value = navState.value.copy(editingDraft = null)
        _entryDockState.value = _entryDockState.value.copy(entryInput = "")
    }

    fun savePreviewEntry() {
        val raw = _entryDockState.value.entryInput.trim()
        if (raw.isEmpty()) return
        viewModelScope.launch {
            when (val result = container.saveEntryUseCase.execute(raw)) {
                is SaveEntryResult.Saved.Transaction -> {
                    val tx = result.entity
                    AppLogger.action("transaction_saved", "id=${tx.id} type=${tx.type} currency=${tx.currencyCode}")
                    pendingUndo = UndoAction.DeleteInsertedTransaction(tx)
                    _entryDockState.value = _entryDockState.value.copy(entryInput = "")
                    navState.value = navState.value.copy(
                        snackbarNotice = SnackbarNotice(
                            message = "Saved ${Formatters.formatMoney(tx.amount, tx.currencyCode)}",
                            undoLabel = "Undo"
                        )
                    )
                }
                is SaveEntryResult.Saved.Loan -> {
                    val loan = result.entity
                    AppLogger.action("loan_saved", "id=${loan.id} currency=${loan.currencyCode}")
                    pendingUndo = UndoAction.DeleteInsertedLoan(loan)
                    _entryDockState.value = _entryDockState.value.copy(entryInput = "")
                    navState.value = navState.value.copy(
                        snackbarNotice = SnackbarNotice(
                            message = "Loan logged for ${loan.personName}",
                            undoLabel = "Undo"
                        )
                    )
                }
                SaveEntryResult.NoAmount -> {
                    AppLogger.warn("savePreviewEntry rejected: invalid amount")
                    showMessage("Enter a valid amount to save.")
                }
                is SaveEntryResult.Failed -> {
                    AppLogger.error("savePreviewEntry failed", result.cause)
                    showMessage("Could not save entry.")
                }
            }
        }
    }

    fun saveEditedDraft(draft: EditableDraft) {
        if (!draft.amount.isFinite() || draft.amount <= 0.0) {
            AppLogger.warn("saveEditedDraft rejected: invalid amount")
            showMessage("Enter a valid amount.")
            return
        }
        navState.value = navState.value.copy(editingDraft = null)

        val existingId = draft.existingTransactionId
        if (existingId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                container.transactionDao.update(
                    TransactionEntity(
                        id = existingId,
                        type = draft.type,
                        amount = draft.amount,
                        currencyCode = draft.currencyCode.uppercase(Locale.ROOT),
                        categoryId = draft.categoryId,
                        rawText = draft.rawText.ifBlank { draft.note },
                        note = draft.note.ifBlank { draft.rawText },
                        timestamp = draft.existingTimestamp ?: System.currentTimeMillis()
                    )
                )
                AppLogger.action("transaction_updated", "id=$existingId type=${draft.type} currency=${draft.currencyCode}")
                withContext(Dispatchers.Main) {
                    showMessage("Entry updated")
                }
            }
        } else if (draft.type == "LOAN") {
            val person = draft.personName.trim().ifEmpty { "Unspecified" }
            commitNewLoan(
                personName = person,
                amount = draft.amount,
                currencyCode = draft.currencyCode,
                note = draft.note.ifBlank { draft.rawText },
                direction = draft.loanDirection
            )
        } else {
            AppLogger.action("draft_save_new", "type=${draft.type} currency=${draft.currencyCode}")
            commitTransaction(
                type = draft.type,
                amount = draft.amount,
                currencyCode = draft.currencyCode,
                categoryId = draft.categoryId,
                rawText = draft.rawText.ifBlank { draft.note },
                note = draft.note.ifBlank { draft.rawText }
            )
        }
    }

    private fun commitTransaction(
        type: String,
        amount: Double,
        currencyCode: String,
        categoryId: Int?,
        rawText: String,
        note: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = TransactionEntity(
                type = type,
                amount = amount,
                currencyCode = currencyCode.uppercase(Locale.ROOT),
                categoryId = categoryId,
                rawText = rawText,
                note = note,
                timestamp = System.currentTimeMillis()
            )
            val insertedId = container.transactionDao.insert(entity)
            AppLogger.action("transaction_saved", "id=$insertedId type=$type currency=${currencyCode.uppercase(Locale.ROOT)}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.DeleteInsertedTransaction(entity.copy(id = insertedId.toInt()))
                _entryDockState.value = _entryDockState.value.copy(entryInput = "")
                navState.value = navState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Saved ${Formatters.formatMoney(amount, currencyCode)}",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    private fun commitNewLoan(
        personName: String,
        amount: Double,
        currencyCode: String,
        note: String,
        direction: String = LoanDirection.GIVEN
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = LoanEntity(
                personName = personName,
                amount = amount,
                currencyCode = currencyCode.uppercase(Locale.ROOT),
                note = note,
                timestamp = System.currentTimeMillis(),
                isReturned = false,
                returnedAt = null,
                direction = direction
            )
            val id = container.loanDao.insert(entity)
            AppLogger.action("loan_saved", "id=$id currency=${currencyCode.uppercase(Locale.ROOT)}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.DeleteInsertedLoan(entity.copy(id = id.toInt()))
                _entryDockState.value = _entryDockState.value.copy(entryInput = "")
                navState.value = navState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Loan logged for $personName",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        val categoryName = shellState.value.categoriesById[tx.categoryId]?.name
        navState.value = navState.value.copy(editingDraft = null)
        viewModelScope.launch(Dispatchers.IO) {
            container.transactionDao.delete(tx)
            val deletedRecordId = container.deletedTransactionDao.insert(
                DeletedTransactionEntity(
                    originalId = tx.id,
                    type = tx.type,
                    amount = tx.amount,
                    currencyCode = tx.currencyCode,
                    categoryId = tx.categoryId,
                    categoryName = categoryName,
                    rawText = tx.rawText,
                    note = tx.note,
                    timestamp = tx.timestamp,
                    deletedAt = System.currentTimeMillis()
                )
            ).toInt()
            container.deletedTransactionDao.trimToLastTen()
            AppLogger.action("transaction_deleted", "id=${tx.id} type=${tx.type}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.RestoreTransaction(tx, deletedRecordId)
                navState.value = navState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Entry deleted",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    fun restoreDeletedTransaction(item: DeletedTransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val validCategoryIds = container.categoryDao.getAll().map { it.id }.toSet()
            val safeCategoryId = item.categoryId?.takeIf { it in validCategoryIds }
            container.transactionDao.insert(
                TransactionEntity(
                    id = 0,
                    type = item.type,
                    amount = item.amount,
                    currencyCode = item.currencyCode,
                    categoryId = safeCategoryId,
                    rawText = item.rawText,
                    note = item.note,
                    timestamp = item.timestamp
                )
            )
            container.deletedTransactionDao.deleteById(item.id)
            AppLogger.action("deleted_entry_restored", "type=${item.type}")
            withContext(Dispatchers.Main) {
                showMessage("Entry restored")
            }
        }
    }

    fun openAddLoanDialog() {
        AppLogger.action("loan_add_dialog_open")
        navState.value = navState.value.copy(showLoanDialog = true, editingLoan = null)
    }

    fun openEditLoanDialog(loan: LoanEntity) {
        AppLogger.action("loan_edit_dialog_open", "id=${loan.id}")
        navState.value = navState.value.copy(showLoanDialog = true, editingLoan = loan)
    }

    fun dismissLoanDialog() {
        AppLogger.action("loan_dialog_dismiss")
        navState.value = navState.value.copy(showLoanDialog = false, editingLoan = null)
    }

    fun upsertLoan(
        existingId: Int?,
        existingTimestamp: Long?,
        existingIsReturned: Boolean,
        existingReturnedAt: Long?,
        personName: String,
        amount: Double,
        currencyCode: String,
        note: String,
        direction: String = LoanDirection.GIVEN
    ) {
        val cleanPerson = personName.trim()
        if (cleanPerson.isEmpty() || !amount.isFinite() || amount <= 0.0) {
            AppLogger.warn("upsertLoan rejected: invalid input")
            showMessage("Enter a person name and valid amount.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val entity = LoanEntity(
                id = existingId ?: 0,
                personName = cleanPerson,
                amount = amount,
                currencyCode = currencyCode.uppercase(Locale.ROOT),
                note = note.trim(),
                timestamp = existingTimestamp ?: System.currentTimeMillis(),
                isReturned = existingIsReturned,
                returnedAt = existingReturnedAt,
                direction = direction
            )
            val insertedId = if (existingId == null) {
                val id = container.loanDao.insert(entity)
                AppLogger.action("loan_created", "id=$id currency=${currencyCode.uppercase(Locale.ROOT)}")
                id.toInt()
            } else {
                container.loanDao.update(entity)
                AppLogger.action("loan_updated", "id=$existingId currency=${currencyCode.uppercase(Locale.ROOT)}")
                null
            }
            withContext(Dispatchers.Main) {
                pendingUndo = insertedId?.let { UndoAction.DeleteInsertedLoan(entity.copy(id = it)) }
                navState.value = navState.value.copy(
                    showLoanDialog = false,
                    editingLoan = null,
                    snackbarNotice = SnackbarNotice(
                        message = if (existingId == null) "Loan added for $cleanPerson" else "Loan updated",
                        undoLabel = if (existingId == null) "Undo" else null
                    )
                )
            }
        }
    }

    fun toggleLoanReturned(loan: LoanEntity) {
        val nowReturned = !loan.isReturned
        val isTaken = loan.direction == LoanDirection.TAKEN
        viewModelScope.launch(Dispatchers.IO) {
            container.loanDao.update(
                loan.copy(
                    isReturned = nowReturned,
                    returnedAt = if (nowReturned) System.currentTimeMillis() else null
                )
            )
            AppLogger.action("loan_returned_toggled", "id=${loan.id} returned=$nowReturned dir=${loan.direction}")
            withContext(Dispatchers.Main) {
                showMessage(
                    when {
                        nowReturned && isTaken -> "Marked ${loan.personName} as returned"
                        nowReturned -> "Marked ${loan.personName} as received"
                        else -> "Marked ${loan.personName} as pending"
                    }
                )
            }
        }
    }

    fun dismissLoanResetReminder() {
        val cycleKey = budgetState.value.reminderCycleKey
        if (cycleKey.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsDataStore.setLoanReminderDismissedCycleKey(cycleKey)
            AppLogger.action("loan_reset_reminder_dismissed", "cycle=$cycleKey")
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        navState.value = navState.value.copy(showLoanDialog = false, editingLoan = null)
        viewModelScope.launch(Dispatchers.IO) {
            container.loanDao.delete(loan)
            AppLogger.action("loan_deleted", "id=${loan.id}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.RestoreLoan(loan)
                navState.value = navState.value.copy(
                    snackbarNotice = SnackbarNotice(message = "Loan deleted", undoLabel = "Undo")
                )
            }
        }
    }

    fun openAddBudgetDialog() {
        AppLogger.action("budget_add_dialog_open")
        navState.value = navState.value.copy(showAddBudgetDialog = true, editingCategory = null)
    }

    fun openEditCategoryDialog(category: CategoryEntity) {
        AppLogger.action("category_edit_dialog_open", "id=${category.id}")
        navState.value = navState.value.copy(showAddBudgetDialog = true, editingCategory = category)
    }

    fun dismissCategoryDialog() {
        AppLogger.action("category_dialog_dismiss")
        navState.value = navState.value.copy(showAddBudgetDialog = false, editingCategory = null)
    }

    fun upsertCategory(
        existingId: Int?,
        name: String,
        monthlyLimit: Double?,
        keywords: String,
        colorHex: String
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            AppLogger.warn("upsertCategory rejected: empty name")
            showMessage("Category name is required.")
            return
        }
        val cleanKeywords = TriggerDictionary.normalizeKeywords(keywords, cleanName)

        viewModelScope.launch(Dispatchers.IO) {
            val entity = CategoryEntity(
                id = existingId ?: 0,
                name = cleanName,
                keywords = cleanKeywords,
                monthlyLimit = monthlyLimit?.takeIf { it.isFinite() && it > 0.0 },
                colorHex = colorHex
            )
            if (existingId == null) {
                val id = container.categoryDao.insert(entity)
                AppLogger.action("category_created", "id=$id")
            } else {
                container.categoryDao.update(entity)
                AppLogger.action("category_updated", "id=$existingId")
            }
            withContext(Dispatchers.Main) {
                pendingUndo = null
                navState.value = navState.value.copy(
                    showAddBudgetDialog = false,
                    editingCategory = null,
                    snackbarNotice = SnackbarNotice(message = "Budget saved")
                )
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        navState.value = navState.value.copy(showAddBudgetDialog = false, editingCategory = null)
        viewModelScope.launch(Dispatchers.IO) {
            val linkedIds = container.transactionDao.getIdsByCategory(category.id)
            container.categoryDao.delete(category)
            AppLogger.action("category_deleted", "id=${category.id} unlinked=${linkedIds.size}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.RestoreCategory(category, linkedIds)
                navState.value = navState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Deleted \"${category.name}\"",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    fun openExchangeRateDialog(fromCurrency: String) {
        AppLogger.action("exchange_rate_dialog_open", "from=$fromCurrency cycle=${budgetState.value.selectedCycleKey}")
        navState.value = navState.value.copy(exchangeRatePromptCurrency = fromCurrency)
    }

    fun dismissExchangeRateDialog() {
        AppLogger.action("exchange_rate_dialog_dismiss")
        navState.value = navState.value.copy(exchangeRatePromptCurrency = null)
    }

    fun saveExchangeRate(fromCurrency: String, rate: Double) {
        val cycleKey = budgetState.value.selectedCycleKey
        if (cycleKey.isEmpty() || !rate.isFinite() || rate <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            container.exchangeRateDao.upsert(
                ExchangeRateEntity(
                    cycleKey = cycleKey,
                    fromCurrency = fromCurrency.uppercase(Locale.ROOT),
                    toDefaultRate = rate
                )
            )
            AppLogger.action("exchange_rate_saved", "cycle=$cycleKey from=${fromCurrency.uppercase(Locale.ROOT)}")
            withContext(Dispatchers.Main) {
                pendingUndo = null
                navState.value = navState.value.copy(
                    exchangeRatePromptCurrency = null,
                    snackbarNotice = SnackbarNotice(message = "Saved $fromCurrency rate for $cycleKey")
                )
            }
        }
    }

    fun updateDefaultCurrency(currencyCode: String) {
        viewModelScope.launch {
            container.settingsDataStore.setDefaultCurrency(currencyCode)
            AppLogger.action("setting_default_currency", "currency=$currencyCode")
            showMessage("Default currency set to $currencyCode")
        }
    }

    fun updateCycleResetDay(day: Int) {
        viewModelScope.launch {
            container.settingsDataStore.setCycleResetDay(day)
            container.settingsDataStore.setMidMonthPromptHandled(true)
            AppLogger.action("setting_reset_day", "day=$day")
            showMessage("Cycle resets on the ${Formatters.formatOrdinalDay(day)}")
        }
    }

    fun keepFirstOfMonthCycle() {
        viewModelScope.launch {
            container.settingsDataStore.setCycleResetDay(1)
            container.settingsDataStore.setMidMonthPromptHandled(true)
            AppLogger.action("mid_month_prompt_keep_first")
        }
    }

    fun updateUiLanguage(tag: String) {
        viewModelScope.launch {
            container.settingsDataStore.setUiLanguageTag(tag)
            QuickLogWidgetUpdater.updateAll(container.appContext)
            AppLogger.action("setting_ui_language", "tag=$tag")
        }
    }

    fun updateVoiceLanguage(tag: String) {
        viewModelScope.launch {
            container.settingsDataStore.setVoiceLanguageTag(tag)
            AppLogger.action("setting_voice_language", "tag=$tag")
            showMessage("Voice language updated")
        }
    }

    fun updateThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            container.settingsDataStore.setThemeMode(mode)
            QuickLogWidgetUpdater.updateAll(container.appContext)
            AppLogger.action("setting_theme_mode", "mode=${mode.name}")
        }
    }

    fun setAutocorrectEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAutocorrectEnabled(enabled)
            AppLogger.action("setting_autocorrect", "enabled=$enabled")
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAppLockEnabled(enabled)
            AppLogger.action("setting_app_lock", "enabled=$enabled")
        }
    }

    fun exportCsv(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val stream = contentResolver.openOutputStream(uri)
                    ?: error("Could not open destination file.")
                stream.use { out ->
                    val categoriesById = container.categoryDao.getAll().associate { it.id to it.name }
                    val transactions = container.transactionDao.getAll()
                    container.csvExporter.export(transactions, categoriesById, out)
                    transactions.size
                }
            }.onSuccess { count ->
                AppLogger.action("csv_export_success", "rows=$count")
                withContext(Dispatchers.Main) {
                    showMessage("Exported $count entries to CSV")
                }
            }.onFailure { err ->
                AppLogger.error("CSV export failed", err)
                withContext(Dispatchers.Main) {
                    showMessage("Export failed: ${err.localizedMessage ?: "unknown error"}")
                }
            }
        }
    }

    fun importCsv(contentResolver: ContentResolver, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val stream = contentResolver.openInputStream(uri)
                    ?: error("Could not read selected CSV file.")
                stream.use { input ->
                    container.csvImporter.import(input)
                }
            }.onSuccess { result ->
                AppLogger.action(
                    "csv_import_success",
                    "imported=${result.importedCount} skipped=${result.skippedDuplicates} createdCategories=${result.createdCategories}"
                )
                withContext(Dispatchers.Main) {
                    showMessage(
                        "Imported ${result.importedCount} entries" +
                            if (result.skippedDuplicates > 0) " (${result.skippedDuplicates} skipped)" else ""
                    )
                }
            }.onFailure { err ->
                AppLogger.error("CSV import failed", err)
                withContext(Dispatchers.Main) {
                    showMessage("Import failed: ${err.localizedMessage ?: "invalid CSV"}")
                }
            }
        }
    }

    fun undoLastAction() {
        val action = pendingUndo ?: return
        pendingUndo = null
        navState.value = navState.value.copy(snackbarNotice = null)
        viewModelScope.launch(Dispatchers.IO) {
            when (action) {
                is UndoAction.RestoreTransaction -> {
                    val validCategoryIds = container.categoryDao.getAll().map { it.id }.toSet()
                    val safeTx = action.transaction.copy(
                        categoryId = action.transaction.categoryId?.takeIf { it in validCategoryIds }
                    )
                    container.transactionDao.insert(safeTx)
                    action.deletedRecordId?.let { container.deletedTransactionDao.deleteById(it) }
                    AppLogger.action("undo_restore_transaction", "id=${action.transaction.id}")
                    withContext(Dispatchers.Main) { showMessage("Entry restored") }
                }
                is UndoAction.DeleteInsertedTransaction -> {
                    container.transactionDao.delete(action.transaction)
                    AppLogger.action("undo_delete_inserted_transaction", "id=${action.transaction.id}")
                    withContext(Dispatchers.Main) { showMessage("Entry undone") }
                }
                is UndoAction.RestoreCategory -> {
                    val restoredId = container.categoryDao.insert(action.category).toInt()
                    if (action.linkedTransactionIds.isNotEmpty()) {
                        container.transactionDao.reassignCategory(action.linkedTransactionIds, restoredId)
                    }
                    AppLogger.action("undo_restore_category", "id=$restoredId relinked=${action.linkedTransactionIds.size}")
                    withContext(Dispatchers.Main) { showMessage("Budget restored") }
                }
                is UndoAction.RestoreLoan -> {
                    container.loanDao.insert(action.loan)
                    AppLogger.action("undo_restore_loan", "id=${action.loan.id}")
                    withContext(Dispatchers.Main) { showMessage("Loan restored") }
                }
                is UndoAction.DeleteInsertedLoan -> {
                    container.loanDao.delete(action.loan)
                    AppLogger.action("undo_delete_inserted_loan", "id=${action.loan.id}")
                    withContext(Dispatchers.Main) { showMessage("Loan undone") }
                }
            }
        }
    }

    fun showMessage(message: String, undoLabel: String? = null) {
        if (undoLabel == null) {
            pendingUndo = null
        }
        navState.value = navState.value.copy(
            snackbarNotice = SnackbarNotice(message = message, undoLabel = undoLabel)
        )
    }

    fun clearMessage() {
        pendingUndo = null
        navState.value = navState.value.copy(snackbarNotice = null)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeBudgetViewModel(container) as T
        }
    }

    private companion object {
        const val PREVIEW_DEBOUNCE_MS = 90L
    }
}
