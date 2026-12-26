package com.mebudget.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mebudget.app.AppContainer
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.ExchangeRateEntity
import com.mebudget.app.data.local.MeBudgetDatabase
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.data.prefs.UserSettings
import com.mebudget.app.domain.cycle.BillingCycle
import com.mebudget.app.domain.cycle.BillingCycleHelper
import com.mebudget.app.domain.parser.ParsedTransaction
import com.mebudget.app.domain.parser.TransactionParser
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab { LOG, BUDGET, SETTINGS }

data class EditableDraft(
    val type: String,
    val amount: Double,
    val currencyCode: String,
    val categoryId: Int?,
    val note: String,
    val rawText: String
)

data class CategorySpendSummary(
    val category: CategoryEntity,
    val spentInDefaultCurrency: Double
)

data class MeBudgetUiState(
    val activeTab: AppTab = AppTab.LOG,
    val showTemplatesScreen: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val categories: List<CategoryEntity> = emptyList(),
    val categoriesById: Map<Int, CategoryEntity> = emptyMap(),

    // Home (current cycle)
    val currentCycleSpent: Double = 0.0,
    val currentCycleAllowances: Double = 0.0,
    val currentCycleNetRemaining: Double = 0.0,
    val todayTransactions: List<TransactionEntity> = emptyList(),
    val showMidMonthCyclePrompt: Boolean = false,

    // Summary (selected cycle from last 3 months, oldest -> newest)
    val recentCyclesOldestFirst: List<BillingCycle> = emptyList(),
    val selectedCycleKey: String = "",
    val selectedCycleSpent: Double = 0.0,
    val selectedCycleAllowances: Double = 0.0,
    val selectedCycleNetRemaining: Double = 0.0,
    val selectedCycleCategorySpends: List<CategorySpendSummary> = emptyList(),
    val selectedCycleForeignCurrencies: List<String> = emptyList(),
    val selectedCycleRates: Map<String, Double> = emptyMap(),
    val missingRateCurrencies: List<String> = emptyList(),

    // Quick entry & voice
    val entryInput: String = "",
    val parsedPreview: ParsedTransaction? = null,
    val isListening: Boolean = false,
    val partialVoiceText: String = "",

    // Modals
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,

    // Feedback
    val statusMessage: String? = null
)

private data class TransientUiState(
    val activeTab: AppTab = AppTab.LOG,
    val showTemplatesScreen: Boolean = false,
    val selectedCycleOffset: Int = 0, // 0 = current, 1 = prev, 2 = two months ago
    val entryInput: String = "",
    val isListening: Boolean = false,
    val partialVoiceText: String = "",
    val showAddBudgetDialog: Boolean = false,
    val editingCategory: CategoryEntity? = null,
    val editingDraft: EditableDraft? = null,
    val exchangeRatePromptCurrency: String? = null,
    val statusMessage: String? = null
)

private data class CycleDataSnapshot(
    val currentCycle: BillingCycle,
    val selectedCycle: BillingCycle,
    val recentCyclesOldestFirst: List<BillingCycle>,
    val currentTransactions: List<TransactionEntity>,
    val selectedTransactions: List<TransactionEntity>,
    val selectedRates: List<ExchangeRateEntity>
)

@OptIn(ExperimentalCoroutinesApi::class)
class MeBudgetViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientUiState())

    private val cycleDataFlow = combine(
        container.settingsDataStore.settingsFlow,
        transientState
    ) { settings, ui ->
        val cycles = BillingCycleHelper.recentCycles(settings.cycleResetDay, count = 3)
        val safeOffset = ui.selectedCycleOffset.coerceIn(0, cycles.lastIndex)
        Triple(cycles.first(), cycles[safeOffset], cycles.reversed())
    }.flatMapLatest { (currentCycle, selectedCycle, oldestFirst) ->
        combine(
            container.transactionDao.observeByRange(currentCycle.startMillis, currentCycle.endMillis),
            container.transactionDao.observeByRange(selectedCycle.startMillis, selectedCycle.endMillis),
            container.exchangeRateDao.observeRatesForCycle(selectedCycle.cycleKey)
        ) { currentTxs, selectedTxs, selectedRates ->
            CycleDataSnapshot(
                currentCycle = currentCycle,
                selectedCycle = selectedCycle,
                recentCyclesOldestFirst = oldestFirst,
                currentTransactions = currentTxs,
                selectedTransactions = selectedTxs,
                selectedRates = selectedRates
            )
        }
    }

    val uiState: StateFlow<MeBudgetUiState> = combine(
        container.settingsDataStore.settingsFlow,
        container.categoryDao.observeAll(),
        cycleDataFlow,
        transientState
    ) { settings, categories, cycleData, ui ->
        val categoriesById = categories.associateBy { it.id }
        val defaultCurrency = settings.defaultCurrency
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
            .sumOf { convertAmount(it, selectedRatesMap) }
        val currentAllowances = cycleData.currentTransactions
            .filter { it.type == "ALLOWANCE" }
            .sumOf { convertAmount(it, selectedRatesMap) }

        val zoneId = ZoneId.systemDefault()
        val todayStartMillis = LocalDate.now(zoneId).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val todayTransactions = cycleData.currentTransactions.filter { it.timestamp >= todayStartMillis }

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
        val missingRates = foreignCurrencies.filter { !selectedRatesMap.containsKey(it) }

        val spendByCategory = mutableMapOf<Int, Double>()
        for (tx in cycleData.selectedTransactions) {
            if (tx.type == "EXPENSE" && tx.categoryId != null) {
                spendByCategory[tx.categoryId] =
                    (spendByCategory[tx.categoryId] ?: 0.0) + convertAmount(tx, selectedRatesMap)
            }
        }
        val categorySummaries = categories.map { cat ->
            CategorySpendSummary(
                category = cat,
                spentInDefaultCurrency = spendByCategory[cat.id] ?: 0.0
            )
        }.sortedByDescending { it.spentInDefaultCurrency }

        val parsedPreview = if (ui.entryInput.isNotBlank()) {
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
            activeTab = ui.activeTab,
            showTemplatesScreen = ui.showTemplatesScreen,
            settings = settings,
            categories = categories,
            categoriesById = categoriesById,
            currentCycleSpent = currentSpent,
            currentCycleAllowances = currentAllowances,
            currentCycleNetRemaining = currentAllowances - currentSpent,
            todayTransactions = todayTransactions,
            showMidMonthCyclePrompt = showMidMonthPrompt,
            recentCyclesOldestFirst = cycleData.recentCyclesOldestFirst,
            selectedCycleKey = cycleData.selectedCycle.cycleKey,
            selectedCycleSpent = selectedSpent,
            selectedCycleAllowances = selectedAllowances,
            selectedCycleNetRemaining = selectedAllowances - selectedSpent,
            selectedCycleCategorySpends = categorySummaries,
            selectedCycleForeignCurrencies = foreignCurrencies,
            selectedCycleRates = selectedRatesMap,
            missingRateCurrencies = missingRates,
            entryInput = ui.entryInput,
            parsedPreview = parsedPreview,
            isListening = ui.isListening,
            partialVoiceText = ui.partialVoiceText,
            showAddBudgetDialog = ui.showAddBudgetDialog,
            editingCategory = ui.editingCategory,
            editingDraft = ui.editingDraft,
            exchangeRatePromptCurrency = ui.exchangeRatePromptCurrency,
            statusMessage = ui.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeBudgetUiState()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            if (container.categoryDao.getAll().isEmpty()) {
                container.categoryDao.insertAll(MeBudgetDatabase.DEFAULT_CATEGORIES)
            }
            container.settingsDataStore.recordFirstLaunchDayIfUnset(LocalDate.now().dayOfMonth)
        }
    }

    fun selectTab(tab: AppTab) {
        transientState.value = transientState.value.copy(
            activeTab = tab,
            showTemplatesScreen = false
        )
    }

    fun openTemplatesScreen() {
        transientState.value = transientState.value.copy(showTemplatesScreen = true)
    }

    fun closeTemplatesScreen() {
        transientState.value = transientState.value.copy(showTemplatesScreen = false)
    }

    fun selectCycleKey(cycleKey: String) {
        val current = uiState.value.recentCyclesOldestFirst
        val indexFromOldest = current.indexOfFirst { it.cycleKey == cycleKey }
        if (indexFromOldest >= 0) {
            val offsetFromNewest = (current.lastIndex - indexFromOldest).coerceAtLeast(0)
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
        transientState.value = transientState.value.copy(
            isListening = false,
            partialVoiceText = "",
            entryInput = transcript.trim()
        )
    }

    fun openEditDraftFromPreview() {
        val preview = uiState.value.parsedPreview ?: return
        transientState.value = transientState.value.copy(
            editingDraft = EditableDraft(
                type = preview.type,
                amount = preview.amount ?: 0.0,
                currencyCode = preview.currencyCode,
                categoryId = preview.categoryId,
                note = preview.displayText,
                rawText = uiState.value.entryInput.trim()
            )
        )
    }

    fun dismissEditDraft() {
        transientState.value = transientState.value.copy(editingDraft = null)
    }

    fun savePreviewEntry() {
        val preview = uiState.value.parsedPreview ?: return
        val amount = preview.amount
        if (amount == null || amount <= 0.0) {
            showMessage("Enter a valid amount to save.")
            return
        }
        val raw = uiState.value.entryInput.trim()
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
        if (draft.amount <= 0.0) {
            showMessage("Enter a valid amount.")
            return
        }
        transientState.value = transientState.value.copy(editingDraft = null)
        commitTransaction(
            type = draft.type,
            amount = draft.amount,
            currencyCode = draft.currencyCode,
            categoryId = draft.categoryId,
            rawText = draft.rawText.ifBlank { draft.note },
            note = draft.note.ifBlank { draft.rawText }
        )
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
            container.transactionDao.insert(
                TransactionEntity(
                    type = type,
                    amount = amount,
                    currencyCode = currencyCode.uppercase(),
                    categoryId = categoryId,
                    rawText = rawText,
                    note = note,
                    timestamp = System.currentTimeMillis()
                )
            )
            withContext(Dispatchers.Main) {
                transientState.value = transientState.value.copy(
                    entryInput = "",
                    statusMessage = "Saved ${Formatters.formatMoney(amount, currencyCode)}"
                )
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            container.transactionDao.delete(tx)
            withContext(Dispatchers.Main) {
                showMessage("Entry removed")
            }
        }
    }

    fun openAddBudgetDialog() {
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = true,
            editingCategory = null
        )
    }

    fun openEditCategoryDialog(category: CategoryEntity) {
        transientState.value = transientState.value.copy(
            showAddBudgetDialog = true,
            editingCategory = category
        )
    }

    fun dismissCategoryDialog() {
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
            showMessage("Category name is required.")
            return
        }
        val cleanKeywords = keywords
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(cleanName.lowercase()) }
            .joinToString(",")

        viewModelScope.launch(Dispatchers.IO) {
            val entity = CategoryEntity(
                id = existingId ?: 0,
                name = cleanName,
                keywords = cleanKeywords,
                monthlyLimit = monthlyLimit?.takeIf { it > 0.0 },
                colorHex = colorHex
            )
            if (existingId == null) {
                container.categoryDao.insert(entity)
            } else {
                container.categoryDao.update(entity)
            }
            withContext(Dispatchers.Main) {
                transientState.value = transientState.value.copy(
                    showAddBudgetDialog = false,
                    editingCategory = null,
                    statusMessage = if (existingId == null) "Budget \"$cleanName\" added" else "Budget updated"
                )
            }
        }
    }

    fun deleteCategory(category: CategoryEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            container.categoryDao.delete(category)
            withContext(Dispatchers.Main) {
                showMessage("Deleted \"${category.name}\"")
            }
        }
    }

    fun openExchangeRateDialog(fromCurrency: String) {
        transientState.value = transientState.value.copy(exchangeRatePromptCurrency = fromCurrency)
    }

    fun dismissExchangeRateDialog() {
        transientState.value = transientState.value.copy(exchangeRatePromptCurrency = null)
    }

    fun saveExchangeRate(fromCurrency: String, rate: Double) {
        val cycleKey = uiState.value.selectedCycleKey
        if (cycleKey.isEmpty() || rate <= 0.0) return
        viewModelScope.launch(Dispatchers.IO) {
            container.exchangeRateDao.upsert(
                ExchangeRateEntity(
                    cycleKey = cycleKey,
                    fromCurrency = fromCurrency.uppercase(),
                    toDefaultRate = rate
                )
            )
            withContext(Dispatchers.Main) {
                transientState.value = transientState.value.copy(
                    exchangeRatePromptCurrency = null,
                    statusMessage = "Saved $fromCurrency rate for $cycleKey"
                )
            }
        }
    }

    fun updateDefaultCurrency(currencyCode: String) {
        viewModelScope.launch {
            container.settingsDataStore.setDefaultCurrency(currencyCode)
            showMessage("Default currency set to $currencyCode")
        }
    }

    fun updateCycleResetDay(day: Int) {
        viewModelScope.launch {
            container.settingsDataStore.setCycleResetDay(day)
            container.settingsDataStore.setMidMonthPromptHandled(true)
            showMessage("Cycle resets on the ${Formatters.formatOrdinalDay(day)}")
        }
    }

    fun keepFirstOfMonthCycle() {
        viewModelScope.launch {
            container.settingsDataStore.setCycleResetDay(1)
            container.settingsDataStore.setMidMonthPromptHandled(true)
        }
    }

    fun updateUiLanguage(tag: String) {
        viewModelScope.launch {
            container.settingsDataStore.setUiLanguageTag(tag)
        }
    }

    fun updateVoiceLanguage(tag: String) {
        viewModelScope.launch {
            container.settingsDataStore.setVoiceLanguageTag(tag)
            showMessage("Voice language updated")
        }
    }

    fun setAutocorrectEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAutocorrectEnabled(enabled)
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsDataStore.setAppLockEnabled(enabled)
        }
    }

    fun exportCsv(outputStream: OutputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val categoriesById = container.categoryDao.getAll().associate { it.id to it.name }
                val transactions = container.transactionDao.getAll()
                container.csvExporter.export(transactions, categoriesById, outputStream)
                transactions.size
            }.onSuccess { count ->
                withContext(Dispatchers.Main) {
                    showMessage("Exported $count entries to CSV")
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    showMessage("Export failed: ${err.localizedMessage ?: "unknown error"}")
                }
            }
        }
    }

    fun importCsv(inputStream: InputStream) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                container.csvImporter.import(inputStream)
            }.onSuccess { result ->
                withContext(Dispatchers.Main) {
                    showMessage(
                        "Imported ${result.importedCount} entries" +
                            if (result.skippedDuplicates > 0) " (${result.skippedDuplicates} skipped)" else ""
                    )
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    showMessage("Import failed: ${err.localizedMessage ?: "invalid CSV"}")
                }
            }
        }
    }

    fun showMessage(message: String) {
        transientState.value = transientState.value.copy(statusMessage = message)
    }

    fun clearMessage() {
        transientState.value = transientState.value.copy(statusMessage = null)
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeBudgetViewModel(container) as T
        }
    }
}
