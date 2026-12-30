package com.mebudget.app.domain.entry

import com.mebudget.app.data.local.CategoryDao
import com.mebudget.app.data.local.LoanDao
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.local.TransactionDao
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.data.prefs.UserSettingsReader
import com.mebudget.app.domain.parser.TransactionParser
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Single shared save path used by both [MeBudgetViewModel] and [QuickLogActivity].
 * Always awaits real settings from DataStore and real categories from Room before parsing,
 * so cold-start saves never fall back to empty defaults.
 */
class SaveEntryUseCase(
    private val settingsReader: UserSettingsReader,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val loanDao: LoanDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) {
    suspend fun execute(
        rawInput: String,
        nowMillis: Long = System.currentTimeMillis()
    ): SaveEntryResult = withContext(ioDispatcher) {
        val clean = rawInput.trim()
        if (clean.isEmpty()) return@withContext SaveEntryResult.NoAmount

        try {
            val settings = settingsReader.readSettings()
            val categories = categoryDao.getAll()
            val parsed = TransactionParser.parse(
                input = clean,
                defaultCurrency = settings.defaultCurrency,
                categories = categories,
                autocorrectEnabled = settings.autocorrectEnabled
            )
            val amount = parsed.amount
            if (amount == null || !amount.isFinite() || amount <= 0.0) {
                return@withContext SaveEntryResult.NoAmount
            }

            val currency = parsed.currencyCode.uppercase(Locale.ROOT)
            if (parsed.type == "LOAN") {
                val person = parsed.personName?.takeIf { it.isNotBlank() } ?: "Unspecified"
                val loan = LoanEntity(
                    personName = person,
                    amount = amount,
                    currencyCode = currency,
                    note = clean,
                    timestamp = nowMillis,
                    isReturned = false,
                    returnedAt = null,
                    direction = parsed.loanDirection
                )
                val insertedId = loanDao.insert(loan)
                SaveEntryResult.Saved.Loan(loan.copy(id = insertedId.toInt()))
            } else {
                val tx = TransactionEntity(
                    type = parsed.type,
                    amount = amount,
                    currencyCode = currency,
                    categoryId = parsed.categoryId,
                    rawText = if (settings.autocorrectEnabled) parsed.displayText else clean,
                    note = parsed.displayText,
                    timestamp = nowMillis
                )
                val insertedId = transactionDao.insert(tx)
                SaveEntryResult.Saved.Transaction(tx.copy(id = insertedId.toInt()))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            SaveEntryResult.Failed(t)
        }
    }

    /**
     * Parses input using real DataStore settings & Room categories so the home-screen
     * widget can render the inline confirmation bar before committing to SQLite.
     */
    suspend fun parseForConfirmation(rawInput: String): ParsedConfirmation? = withContext(ioDispatcher) {
        val clean = rawInput.trim()
        if (clean.isEmpty()) return@withContext null

        val settings = settingsReader.readSettings()
        val categories = categoryDao.getAll()
        val parsed = TransactionParser.parse(
            input = clean,
            defaultCurrency = settings.defaultCurrency,
            categories = categories,
            autocorrectEnabled = settings.autocorrectEnabled
        )
        val amount = parsed.amount ?: return@withContext null
        if (!amount.isFinite() || amount <= 0.0) return@withContext null

        val categoryName = parsed.categoryId?.let { id ->
            categories.firstOrNull { it.id == id }?.name
        }
        ParsedConfirmation(
            rawInput = clean,
            type = parsed.type,
            amount = amount,
            currencyCode = parsed.currencyCode.uppercase(Locale.ROOT),
            categoryName = categoryName,
            personName = parsed.personName,
            loanDirection = parsed.loanDirection,
            displayText = parsed.displayText
        )
    }
}
