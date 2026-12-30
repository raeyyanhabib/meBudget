package com.mebudget.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mebudget.app.AppContainer
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.DeletedTransactionEntity
import com.mebudget.app.data.local.ExchangeRateEntity
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.data.prefs.AppThemeMode
import com.mebudget.app.data.prefs.UserSettings
import com.mebudget.app.domain.cycle.BillingCycle
import com.mebudget.app.domain.cycle.BillingCycleHelper
import com.mebudget.app.domain.parser.CategoryTemplateSeed
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.domain.parser.TransactionParser
import com.mebudget.app.domain.parser.TriggerDictionary
import com.mebudget.app.util.AppLogger
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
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

data class MeBudgetUiState(
    val isReady: Boolean = false,
    val activeTab: AppTab = AppTab.LOG,
    val budgetSubTab: BudgetSubTab = BudgetSubTab.EXPENSES,
    val showTemplatesScreen: Boolean = false,
    val showAllExpensesScreen: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Int, CategoryEntity> = emptyMap(),

    // Home (current cycle)
    val currentCycleSpent: Double = 0.0,
    val currentCycleAllowances: Double = 0.0,
    val currentCycleNetRemaining: Double = 0.0,
    val todayTransactions: List<TransactionEntity> = emptyList(),
    val yesterdayTransactions: List<TransactionEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val hasPastTransactions: Boolean = false,
    val showMidMonthCyclePrompt: Boolean = false,

    // Summary (selected cycle from last 3 months, oldest -> newest)
    val recentCyclesOldestFirst: List<BillingCycle> = emptyList(),
    val selectedCycleKey: String = "",
    val selectedCycleSpent: Double = 0.0,
    val selectedCycleAllowances: Double = 0.0,
    val selectedCycleNetRemaining: Double = 0.0,
    val selectedCycleCategorySpends: List<CategorySpendSummary> = emptyList(),
    val selectedCycleUncategorizedSpent: Double = 0.0,
    val selectedCycleForeignCurrencies: List<String> = emptyList(),
    val selectedCycleRates: Map<String, Double> = emptyMap(),

    // Loans sub-tab inside Budget
    val loans: List<LoanEntity> = emptyList(),
    val activeLoanCount: Int = 0,
    val settledLoanCount: Int = 0,
    val outstandingLoansByCurrency: Map<String, Double> = emptyMap(),

    // Undo history (last 10 deleted entries, shown in Settings)
    val recentlyDeletedTransactions: List<DeletedTransactionEntity> = emptyList(),

    // Quick entry & voice
    val entryInput: String = "",
    val parsedPreview: ParsedTransaction? = null,
    val isListening: Boolean = false,
    val partialVoiceText: String = "",

    // Modals
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val showLoanDialog: Boolean = false,
    val editingLoan: LoanEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,

    // Feedback
    val snackbarNotice: SnackbarNotice? = null
)

private data class TransientUiState(
    val activeTab: AppTab = AppTab.LOG,
    val budgetSubTab: BudgetSubTab = BudgetSubTab.EXPENSES,
    val showTemplatesScreen: Boolean = false,
    val showAllExpensesScreen: Boolean = false,
    val selectedCycleOffset: Int = 0, // 0 = current, 1 = prev, 2 = two months ago
    val entryInput: String = "",
    val isListening: Boolean = false,
    val partialVoiceText: String = "",
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val showLoanDialog: Boolean = false,
    val editingLoan: LoanEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,
    val snackbarNotice: SnackbarNotice? = null
)

private data class CycleDataSnapshot(
    val currentCycle: BillingCycle,
    val selectedCycle: BillingCycle,
    val recentCyclesOldestFirst: List<BillingCycle>,
    val currentTransactions: List<TransactionEntity>,
    val currentRates: List<ExchangeRateEntity>,
    val selectedTransactions: List<TransactionEntity>,
    val selectedRates: List<ExchangeRateEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class MeBudgetViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientUiState())
    private var pendingUndo: UndoAction? = null

    private val cycleDataFlow = combine(
        container.settingsDataStore.settingsFlow.map { it.cycleResetDay }.distinctUntilChanged(),
        transientState.map { it.selectedCycleOffset }.distinctUntilChanged()
    ) { cycleResetDay, selectedCycleOffset ->
        val cycles = BillingCycleHelper.recentCycles(cycleResetDay, count = 3)
        val safeOffset = selectedCycleOffset.coerceIn(0, cycles.lastIndex)
        Triple(cycles.first(), cycles[safeOffset], cycles.reversed())
    }.flatMapLatest { (currentCycle, selectedCycle, oldestFirst) ->
        combine(
            container.transactionDao.observeByRange(currentCycle.startMillis, currentCycle.endMillis),
            container.exchangeRateDao.observeRatesForCycle(currentCycle.cycleKey),
            container.transactionDao.observeByRange(selectedCycle.startMillis, selectedCycle.endMillis),
            container.exchangeRateDao.observeRatesForCycle(selectedCycle.cycleKey)
        ) { currentTxs, currentRates, selectedTxs, selectedRates ->
            CycleDataSnapshot(
                currentCycle = currentCycle,
                selectedCycle = selectedCycle,
                recentCyclesOldestFirst = oldestFirst,
                currentTransactions = currentTxs,
                currentRates = currentRates,
                selectedTransactions = selectedTxs,
                selectedRates = selectedRates
            )
        }
    }

    val uiState: StateFlow<MeBudgetUiState> = combine(
        container.settingsDataStore.settingsFlow,
        container.categoryDao.observeAll(),
        combine(
            container.loanDao.observeAll(),
            container.deletedTransactionDao.observeRecent(),
            container.transactionDao.observeAll(),
            ::Triple
        ),
        cycleDataFlow,
        transientState
    ) { settings, categories, (loans, recentlyDeleted, allTxs), cycleData, ui ->
        val categoriesById = categories.associateBy { it.id }
        val defaultCurrency = settings.defaultCurrency
        val currentRatesMap = cycleData.currentRates.associate { it.fromCurrency to it.toDefaultRate }
        val selectedRatesMap = cycleData.selectedRates.associate { it.fromCurrency to it.toDefaultRate }

        fun convertAmount(tx: TransactionEntity, rates: Map<String, Double>): Double =
            if (tx.currencyCode.equals(defaultCurrency, ignoreCase = true)) {
                tx.amount
            } else {
                tx.amount * (rates[tx.currencyCode] ?: 0.0)
            }

        // Current cycle totals (Home screen)
        val currentSpent = cycleData.currentTransactions
            .filter { it.type == "EXPENSE" }
            .sumOf { convertAmount(it, currentRatesMap) }
        val currentAllowances = cycleData.currentTransactions
            .filter { it.type == "ALLOWANCE" }
            .sumOf { convertAmount(it, currentRatesMap) }

        val zoneId = ZoneId.systemDefault()
        val todayDate = LocalDate.now(zoneId)
        val todayStartMillis = todayDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val yesterdayStartMillis = todayDate.minusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val todayTransactions = allTxs.filter { it.timestamp >= todayStartMillis }
        val yesterdayTransactions = allTxs.filter { it.timestamp in yesterdayStartMillis until todayStartMillis }
        val hasPastTransactions = allTxs.any { it.timestamp < todayStartMillis }

        // Selected cycle totals (Summary screen)
        val selectedSpent = cycleData.selectedTransactions
            .filter { it.type == "EXPENSE" }
            .sumOf { convertAmount(it, selectedRatesMap) }
        val selectedAllowances = cycleData.selectedTransactions
            .filter { it.type == "ALLOWANCE" }
            .sumOf { convertAmount(it, selectedRatesMap) }

        val foreignCurrencies = cycleData.selectedTransactions
            .map { it.currencyCode.uppercase() }
            .filter { !it.equals(defaultCurrency, ignoreCase = true) }
            .distinct()
            .sorted()

        val spendByCategory = mutableMapOf<Int, Double>()
        var uncategorizedSpent = 0.0
        for (tx in cycleData.selectedTransactions) {
            if (tx.type == "EXPENSE") {
                val amount = convertAmount(tx, selectedRatesMap)
                if (tx.categoryId != null) {
                    spendByCategory[tx.categoryId] = (spendByCategory[tx.categoryId] ?: 0.0) + amount
                } else {
                    uncategorizedSpent += amount
                }
            }
        }
        val categorySummaries = categories.map { cat ->
            CategorySpendSummary(
                category = cat,
                spentInDefaultCurrency = spendByCategory[cat.id] ?: 0.0
            )
        }.sortedByDescending { it.spentInDefaultCurrency }

        // Loans summary
        val activeLoans = loans.filter { !it.isReturned }
        val settledCount = loans.size - activeLoans.size
        val outstandingByCurrency = activeLoans
            .groupBy { it.currencyCode.uppercase() }
            .mapValues { (_, items) -> items.sumOf { it.amount } }

        val parsedPreview = if (ui.entryInput.isNotBlank() && ui.entryInput.any { it.isDigit() }) {
            TransactionParser.parse(
                input = ui.entryInput,
                defaultCurrency = defaultCurrency,
                categories = categories,
                autocorrectEnabled = settings.autocorrectEnabled
            )
        } else {
            null
        }

        val firstLaunchDay = settings.firstLaunchDayOfMonth
        val showMidMonthPrompt = firstLaunchDay != null &&
            !settings.midMonthPromptHandled &&
            BillingCycleHelper.shouldPromptMidMonthCycle(firstLaunchDay)

        MeBudgetUiState(
            isReady = true,
            activeTab = ui.activeTab,
            budgetSubTab = ui.budgetSubTab,
            showTemplatesScreen = ui.showTemplatesScreen,
            showAllExpensesScreen = ui.showAllExpensesScreen,
            settings = settings,
            categories = categories,
            categoriesById = categoriesById,
            currentCycleSpent = currentSpent,
            currentCycleAllowances = currentAllowances,
            currentCycleNetRemaining = currentAllowances - currentSpent,
            todayTransactions = todayTransactions,
            yesterdayTransactions = yesterdayTransactions,
            allTransactions = allTxs,
            hasPastTransactions = hasPastTransactions,
            showMidMonthCyclePrompt = showMidMonthPrompt,
            recentCyclesOldestFirst = cycleData.recentCyclesOldestFirst,
            selectedCycleKey = cycleData.selectedCycle.cycleKey,
            selectedCycleSpent = selectedSpent,
            selectedCycleAllowances = selectedAllowances,
            selectedCycleNetRemaining = selectedAllowances - selectedSpent,
            selectedCycleCategorySpends = categorySummaries,
            selectedCycleUncategorizedSpent = uncategorizedSpent,
            selectedCycleForeignCurrencies = foreignCurrencies,
            selectedCycleRates = selectedRatesMap,
            loans = loans,
            activeLoanCount = activeLoans.size,
            settledLoanCount = settledCount,
            outstandingLoansByCurrency = outstandingByCurrency,
            recentlyDeletedTransactions = recentlyDeleted,
            entryInput = ui.entryInput,
            parsedPreview = parsedPreview,
            isListening = ui.isListening,
            partialVoiceText = ui.partialVoiceText,
            showAddBudgetDialog = ui.showAddBudgetDialog,
            editingCategory = ui.editingCategory,
            showLoanDialog = ui.showLoanDialog,
            editingLoan = ui.editingLoan,
            editingDraft = ui.editingDraft,
            exchangeRatePromptCurrency = ui.exchangeRatePromptCurrency,
            snackbarNotice = ui.snackbarNotice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeBudgetUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsDataStore.recordFirstLaunchDayIfUnset(LocalDate.now().dayOfMonth)
        }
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
            AppLogger.action(
                "onboarding_complete",
                "currency=$defaultCurrency categories=${entities.size}"
            )
        }
    }

    fun selectTab(tab: AppTab) {
        AppLogger.action("tab_selected", "tab=${tab.name}")
        transientState.value = transientState.value.copy(
            activeTab = tab,
            showTemplatesScreen = false,
            showAllExpensesScreen = false
        )
    }

    fun selectBudgetSubTab(subTab: BudgetSubTab) {
        AppLogger.action("budget_subtab_selected", "subTab=${subTab.name}")
        transientState.value = transientState.value.copy(budgetSubTab = subTab)
    }

    fun openTemplatesScreen() {
        AppLogger.action("open_templates")
        transientState.value = transientState.value.copy(
            showTemplatesScreen = true,
            showAllExpensesScreen = false
        )
    }

    fun closeTemplatesScreen() {
        AppLogger.action("close_templates")
        transientState.value = transientState.value.copy(showTemplatesScreen = false)
    }

    fun openAllExpensesScreen() {
        AppLogger.action("open_all_expenses")
        transientState.value = transientState.value.copy(showAllExpensesScreen = true)
    }

    fun closeAllExpensesScreen() {
        AppLogger.action("close_all_expenses")
        transientState.value = transientState.value.copy(showAllExpensesScreen = false)
    }

    fun selectCycleKey(cycleKey: String) {
        val current = uiState.value.recentCyclesOldestFirst
        val indexFromOldest = current.indexOfFirst { it.cycleKey == cycleKey }
        if (indexFromOldest >= 0) {
            val offsetFromNewest = (current.lastIndex - indexFromOldest).coerceAtLeast(0)
            AppLogger.action("cycle_selected", "cycle=$cycleKey offset=$offsetFromNewest")
            transientState.value = transientState.value.copy(selectedCycleOffset = offsetFromNewest)
        }
    }

    fun onEntryInputChange(value: String) {
        transientState.value = transientState.value.copy(entryInput = value)
    }

    fun setVoiceListening(listening: Boolean, partialText: String = "") {
        transientState.value = transientState.value.copy(
            isListening = listening,
            partialVoiceText = partialText
        )
    }

    fun onVoiceFinalResult(transcript: String) {
        AppLogger.action("voice_final_applied", "chars=${transcript.trim().length}")
        transientState.value = transientState.value.copy(
            isListening = false,
            partialVoiceText = "",
            entryInput = transcript.trim()
        )
    }

    fun openEditDraftFromPreview() {
        val preview = uiState.value.parsedPreview ?: return
        AppLogger.action("preview_edit_open", "type=${preview.type} currency=${preview.currencyCode}")
        transientState.value = transientState.value.copy(
            editingDraft = EditableDraft(
                type = preview.type,
                amount = preview.amount ?: 0.0,
                currencyCode = preview.currencyCode,
                categoryId = preview.categoryId,
                note = preview.displayText,
                rawText = uiState.value.entryInput.trim(),
                personName = preview.personName.orEmpty()
            )
        )
    }

    fun openEditTransactionDialog(tx: TransactionEntity) {
        AppLogger.action("transaction_edit_open", "id=${tx.id} type=${tx.type}")
        transientState.value = transientState.value.copy(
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
        transientState.value = transientState.value.copy(editingDraft = null)
    }

    fun savePreviewEntry() {
        val preview = uiState.value.parsedPreview ?: return
        val amount = preview.amount
        if (amount == null || !amount.isFinite() || amount <= 0.0) {
            AppLogger.warn("savePreviewEntry rejected: invalid amount")
            showMessage("Enter a valid amount to save.")
            return
        }
        val raw = uiState.value.entryInput.trim()
        AppLogger.action("preview_save_click", "type=${preview.type} currency=${preview.currencyCode}")

        if (preview.type == "LOAN") {
            val person = preview.personName?.takeIf { it.isNotBlank() } ?: "Unspecified"
            commitNewLoan(
                personName = person,
                amount = amount,
                currencyCode = preview.currencyCode,
                note = raw
            )
            return
        }

        commitTransaction(
            type = preview.type,
            amount = amount,
            currencyCode = preview.currencyCode,
            categoryId = preview.categoryId,
            rawText = if (uiState.value.settings.autocorrectEnabled) preview.displayText else raw,
            note = preview.displayText
        )
    }

    fun saveEditedDraft(draft: EditableDraft) {
        if (!draft.amount.isFinite() || draft.amount <= 0.0) {
            AppLogger.warn("saveEditedDraft rejected: invalid amount")
            showMessage("Enter a valid amount.")
            return
        }
        transientState.value = transientState.value.copy(editingDraft = null)

        val existingId = draft.existingTransactionId
        if (existingId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                container.transactionDao.update(
                    TransactionEntity(
                        id = existingId,
                        type = draft.type,
                        amount = draft.amount,
                        currencyCode = draft.currencyCode.uppercase(),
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
                note = draft.note.ifBlank { draft.rawText }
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
                currencyCode = currencyCode.uppercase(),
                categoryId = categoryId,
                rawText = rawText,
                note = note,
                timestamp = System.currentTimeMillis()
            )
            val insertedId = container.transactionDao.insert(entity)
            AppLogger.action("transaction_saved", "id=$insertedId type=$type currency=${currencyCode.uppercase()}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.DeleteInsertedTransaction(entity.copy(id = insertedId.toInt()))
                transientState.value = transientState.value.copy(
                    entryInput = "",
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
        note: String
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = LoanEntity(
                personName = personName,
                amount = amount,
                currencyCode = currencyCode.uppercase(),
                note = note,
                timestamp = System.currentTimeMillis(),
                isReturned = false,
                returnedAt = null
            )
            val id = container.loanDao.insert(entity)
            AppLogger.action("loan_saved", "id=$id currency=${currencyCode.uppercase()}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.DeleteInsertedLoan(entity.copy(id = id.toInt()))
                transientState.value = transientState.value.copy(
                    entryInput = "",
                    snackbarNotice = SnackbarNotice(
                        message = "Loan logged for $personName",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        val categoryName = uiState.value.categoriesById[tx.categoryId]?.name
        transientState.value = transientState.value.copy(editingDraft = null)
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
                transientState.value = transientState.value.copy(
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

    // Loans CRUD
    fun openAddLoanDialog() {
        AppLogger.action("loan_add_dialog_open")
        transientState.value = transientState.value.copy(
            showLoanDialog = true,
            editingLoan = null
        )
    }

    fun openEditLoanDialog(loan: LoanEntity) {
        AppLogger.action("loan_edit_dialog_open", "id=${loan.id}")
        transientState.value = transientState.value.copy(
            showLoanDialog = true,
            editingLoan = loan
        )
    }

    fun dismissLoanDialog() {
        AppLogger.action("loan_dialog_dismiss")
        transientState.value = transientState.value.copy(
            showLoanDialog = false,
            editingLoan = null
        )
    }

    fun upsertLoan(
        existingId: Int?,
        existingTimestamp: Long?,
        existingIsReturned: Boolean,
        existingReturnedAt: Long?,
        personName: String,
        amount: Double,
        currencyCode: String,
        note: String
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
                currencyCode = currencyCode.uppercase(),
                note = note.trim(),
                timestamp = existingTimestamp ?: System.currentTimeMillis(),
                isReturned = existingIsReturned,
                returnedAt = existingReturnedAt
            )
            val insertedId = if (existingId == null) {
                val id = container.loanDao.insert(entity)
                AppLogger.action("loan_created", "id=$id currency=${currencyCode.uppercase()}")
                id.toInt()
            } else {
                container.loanDao.update(entity)
                AppLogger.action("loan_updated", "id=$existingId currency=${currencyCode.uppercase()}")
                null
            }
            withContext(Dispatchers.Main) {
                pendingUndo = insertedId?.let { UndoAction.DeleteInsertedLoan(entity.copy(id = it)) }
                transientState.value = transientState.value.copy(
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
        viewModelScope.launch(Dispatchers.IO) {
            container.loanDao.update(
                loan.copy(
                    isReturned = nowReturned,
                    returnedAt = if (nowReturned) System.currentTimeMillis() else null
                )
            )
            AppLogger.action("loan_returned_toggled", "id=${loan.id} returned=$nowReturned")
            withContext(Dispatchers.Main) {
                showMessage(
                    if (nowReturned) "Marked ${loan.personName} as received"
                    else "Marked ${loan.personName} as pending"
                )
            }
        }
    }

    fun deleteLoan(loan: LoanEntity) {
        transientState.value = transientState.value.copy(
            showLoanDialog = false,
            editingLoan = null
        )
        viewModelScope.launch(Dispatchers.IO) {
            container.loanDao.delete(loan)
            AppLogger.action("loan_deleted", "id=${loan.id}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.RestoreLoan(loan)
                transientState.value = transientState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Loan deleted",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    // Categories CRUD
    fun openAddBudgetDialog() {
        AppLogger.action("budget_add_dialog_open")
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = true,
            editingCategory = null
        )
    }

    fun openEditCategoryDialog(category: CategoryEntity) {
        AppLogger.action("category_edit_dialog_open", "id=${category.id}")
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = true,
            editingCategory = category
        )
    }

    fun dismissCategoryDialog() {
        AppLogger.action("category_dialog_dismiss")
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = false,
            editingCategory = null
        )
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
                transientState.value = transientState.value.copy(
                    showAddBudgetDialog = false,
                    editingCategory = null,
                    snackbarNotice = SnackbarNotice(message = "Budget saved")
                )
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = false,
            editingCategory = null
        )
        viewModelScope.launch(Dispatchers.IO) {
            val linkedIds = container.transactionDao.getIdsByCategory(category.id)
            container.categoryDao.delete(category)
            AppLogger.action("category_deleted", "id=${category.id} unlinked=${linkedIds.size}")
            withContext(Dispatchers.Main) {
                pendingUndo = UndoAction.RestoreCategory(category, linkedIds)
                transientState.value = transientState.value.copy(
                    snackbarNotice = SnackbarNotice(
                        message = "Deleted \"${category.name}\"",
                        undoLabel = "Undo"
                    )
                )
            }
        }
    }

    fun openExchangeRateDialog(fromCurrency: String) {
        AppLogger.action("exchange_rate_dialog_open", "from=$fromCurrency cycle=${uiState.value.selectedCycleKey}")
        transientState.value = transientState.value.copy(exchangeRatePromptCurrency = fromCurrency)
    }

    fun dismissExchangeRateDialog() {
        AppLogger.action("exchange_rate_dialog_dismiss")
        transientState.value = transientState.value.copy(exchangeRatePromptCurrency = null)
    }

    fun saveExchangeRate(fromCurrency: String, rate: Double) {
        val cycleKey = uiState.value.selectedCycleKey
        if (cycleKey.isEmpty() || !rate.isFinite() || rate <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            container.exchangeRateDao.upsert(
                ExchangeRateEntity(
                    cycleKey = cycleKey,
                    fromCurrency = fromCurrency.uppercase(),
                    toDefaultRate = rate
                )
            )
            AppLogger.action("exchange_rate_saved", "cycle=$cycleKey from=${fromCurrency.uppercase()}")
            withContext(Dispatchers.Main) {
                pendingUndo = null
                transientState.value = transientState.value.copy(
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

    fun exportCsv(outputStream: OutputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                outputStream.use { stream ->
                    val categoriesById = container.categoryDao.getAll().associate { it.id to it.name }
                    val transactions = container.transactionDao.getAll()
                    container.csvExporter.export(transactions, categoriesById, stream)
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

    fun importCsv(inputStream: InputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                inputStream.use { stream ->
                    container.csvImporter.import(stream)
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
        transientState.value = transientState.value.copy(snackbarNotice = null)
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
        transientState.value = transientState.value.copy(
            snackbarNotice = SnackbarNotice(message = message, undoLabel = undoLabel)
        )
    }

    fun clearMessage() {
        pendingUndo = null
        transientState.value = transientState.value.copy(snackbarNotice = null)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeBudgetViewModel(container) as T
        }
    }
}
