package com.mebudget.app.domain.entry

import com.mebudget.app.data.local.CategoryCurrencyTotal
import com.mebudget.app.data.local.CategoryDao
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.CurrencyTypeTotal
import com.mebudget.app.data.local.LoanDao
import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.local.TransactionDao
import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.data.prefs.UserSettings
import com.mebudget.app.data.prefs.UserSettingsReader
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveEntryUseCaseTest {

    private class FakeSettingsReader(
        private val settings: UserSettings,
        private val delayMs: Long = 0L
    ) : UserSettingsReader {
        override suspend fun readSettings(): UserSettings {
            if (delayMs > 0L) delay(delayMs)
            return settings
        }
    }

    private class FakeCategoryDao(
        initial: List<CategoryEntity>,
        private val delayMs: Long = 0L
    ) : CategoryDao {
        private val items = initial.toMutableList()
        override fun observeAll(): Flow<List<CategoryEntity>> = MutableStateFlow(items.toList())
        override suspend fun getAll(): List<CategoryEntity> {
            if (delayMs > 0L) delay(delayMs)
            return items.toList()
        }
        override suspend fun insert(category: CategoryEntity): Long {
            items.add(category)
            return category.id.toLong()
        }
        override suspend fun insertAll(categories: List<CategoryEntity>) {
            items.addAll(categories)
        }
        override suspend fun update(category: CategoryEntity) {}
        override suspend fun delete(category: CategoryEntity) {}
    }

    private class FakeTransactionDao(
        private val failOnInsert: Throwable? = null
    ) : TransactionDao {
        private var nextId = 1
        val items = mutableListOf<TransactionEntity>()
        override fun observeByRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> =
            MutableStateFlow(emptyList())
        override fun observeAll(): Flow<List<TransactionEntity>> = MutableStateFlow(items.toList())
        override fun observeCycleTotalsByCurrency(startMillis: Long, endMillis: Long): Flow<List<CurrencyTypeTotal>> =
            MutableStateFlow(emptyList())
        override fun observeCategoryTotalsByCurrency(startMillis: Long, endMillis: Long): Flow<List<CategoryCurrencyTotal>> =
            MutableStateFlow(emptyList())
        override fun observeHasTransactionsBefore(beforeMillis: Long): Flow<Boolean> = MutableStateFlow(false)
        override suspend fun getAll(): List<TransactionEntity> = items.toList()
        override suspend fun existsDuplicate(timestamp: Long, amount: Double, rawText: String): Boolean = false
        override suspend fun insert(transaction: TransactionEntity): Long {
            failOnInsert?.let { throw it }
            val saved = transaction.copy(id = nextId++)
            items.add(saved)
            return saved.id.toLong()
        }
        override suspend fun update(transaction: TransactionEntity) {}
        override suspend fun getIdsByCategory(categoryId: Int): List<Int> = emptyList()
        override suspend fun reassignCategory(transactionIds: List<Int>, categoryId: Int) {}
        override suspend fun delete(transaction: TransactionEntity) {}
    }

    private class FakeLoanDao : LoanDao {
        private var nextId = 1
        val items = mutableListOf<LoanEntity>()
        override fun observeAll(): Flow<List<LoanEntity>> = MutableStateFlow(items.toList())
        override suspend fun insert(loan: LoanEntity): Long {
            val saved = loan.copy(id = nextId++)
            items.add(saved)
            return saved.id.toLong()
        }
        override suspend fun update(loan: LoanEntity) {}
        override suspend fun delete(loan: LoanEntity) {}
    }

    private val sampleCategories = listOf(
        CategoryEntity(id = 1, name = "University", keywords = "uni,university,lunch,campus", monthlyLimit = 5000.0, colorHex = "#7C5A43"),
        CategoryEntity(id = 2, name = "Food & Coffee", keywords = "coffee,cafe,espresso,chai", monthlyLimit = 3000.0, colorHex = "#9A7557")
    )

    private fun buildUseCase(
        settings: UserSettings = UserSettings(defaultCurrency = "PKR", autocorrectEnabled = true),
        txDao: FakeTransactionDao = FakeTransactionDao(),
        loanDao: FakeLoanDao = FakeLoanDao(),
        settingsDelayMs: Long = 0L,
        catDelayMs: Long = 0L
    ): Triple<SaveEntryUseCase, FakeTransactionDao, FakeLoanDao> {
        val useCase = SaveEntryUseCase(
            settingsReader = FakeSettingsReader(settings, settingsDelayMs),
            categoryDao = FakeCategoryDao(sampleCategories, catDelayMs),
            transactionDao = txDao,
            loanDao = loanDao
        )
        return Triple(useCase, txDao, loanDao)
    }

    @Test
    fun savesCategorizedExpenseAndAwaitsColdStartReads() = runBlocking {
        val (useCase, txDao, loanDao) = buildUseCase(settingsDelayMs = 25L, catDelayMs = 25L)
        val result = useCase.execute("450 lunch uni", nowMillis = 1234L)
        assertTrue(result is SaveEntryResult.Saved.Transaction)
        val saved = (result as SaveEntryResult.Saved.Transaction).entity
        assertEquals("EXPENSE", saved.type)
        assertEquals(450.0, saved.amount, 0.001)
        assertEquals("PKR", saved.currencyCode)
        assertEquals(1, saved.categoryId)
        assertEquals(1234L, saved.timestamp)
        assertEquals(1, txDao.items.size)
        assertEquals(0, loanDao.items.size)
    }

    @Test
    fun savesAllowanceToTransactions() = runBlocking {
        val (useCase, txDao, _) = buildUseCase()
        val result = useCase.execute("got 15000 allowance")
        assertTrue(result is SaveEntryResult.Saved.Transaction)
        val saved = (result as SaveEntryResult.Saved.Transaction).entity
        assertEquals("ALLOWANCE", saved.type)
        assertEquals(15000.0, saved.amount, 0.001)
        assertEquals(1, txDao.items.size)
    }

    @Test
    fun savesLoanToLoansTableOnly() = runBlocking {
        val (useCase, txDao, loanDao) = buildUseCase()
        val result = useCase.execute("loaned 1500 to Ali")
        assertTrue(result is SaveEntryResult.Saved.Loan)
        val saved = (result as SaveEntryResult.Saved.Loan).entity
        assertEquals("Ali", saved.personName)
        assertEquals(LoanDirection.GIVEN, saved.direction)
        assertEquals(1500.0, saved.amount, 0.001)
        assertEquals("PKR", saved.currencyCode)
        assertEquals(0, txDao.items.size)
        assertEquals(1, loanDao.items.size)
    }

    @Test
    fun savesBorrowedLoanWithTakenDirection() = runBlocking {
        val (useCase, txDao, loanDao) = buildUseCase()
        val result = useCase.execute("borrowed 2000 from Sara")
        assertTrue(result is SaveEntryResult.Saved.Loan)
        val saved = (result as SaveEntryResult.Saved.Loan).entity
        assertEquals("Sara", saved.personName)
        assertEquals(LoanDirection.TAKEN, saved.direction)
        assertEquals(2000.0, saved.amount, 0.001)
        assertEquals(0, txDao.items.size)
        assertEquals(1, loanDao.items.size)
    }

    @Test
    fun parseForConfirmationAwaitsRealCategoriesAndSettings() = runBlocking {
        val (useCase, _, _) = buildUseCase(settingsDelayMs = 15L, catDelayMs = 15L)
        val parsed = useCase.parseForConfirmation("450 lunch uni")
        assertEquals("EXPENSE", parsed?.type)
        assertEquals("University", parsed?.categoryName)
        assertEquals(450.0, parsed!!.amount, 0.001)
        assertNull(useCase.parseForConfirmation("lunch"))
    }

    @Test
    fun preservesForeignCurrencyOverride() = runBlocking {
        val (useCase, _, _) = buildUseCase()
        val result = useCase.execute("spent 1 USD coffee")
        val saved = (result as SaveEntryResult.Saved.Transaction).entity
        assertEquals("USD", saved.currencyCode)
        assertEquals(1.0, saved.amount, 0.001)
        assertEquals(2, saved.categoryId)
    }

    @Test
    fun savesUncategorizedWhenNoKeywordMatches() = runBlocking {
        val (useCase, _, _) = buildUseCase()
        val result = useCase.execute("250 mystery item")
        val saved = (result as SaveEntryResult.Saved.Transaction).entity
        assertNull(saved.categoryId)
        assertEquals(250.0, saved.amount, 0.001)
    }

    @Test
    fun fuzzyMatchRespectsAutocorrectFlag() = runBlocking {
        val (onUseCase, _, _) = buildUseCase(UserSettings(defaultCurrency = "PKR", autocorrectEnabled = true))
        val onSaved = (onUseCase.execute("300 cofee") as SaveEntryResult.Saved.Transaction).entity
        assertEquals(2, onSaved.categoryId)
        assertEquals("300 coffee", onSaved.rawText)
        assertEquals("300 coffee", onSaved.note)

        val (offUseCase, _, _) = buildUseCase(UserSettings(defaultCurrency = "PKR", autocorrectEnabled = false))
        val offSaved = (offUseCase.execute("300 cofee") as SaveEntryResult.Saved.Transaction).entity
        assertEquals(2, offSaved.categoryId)
        assertEquals("300 cofee", offSaved.rawText)
    }

    @Test
    fun returnsNoAmountForMissingOrZeroAmount() = runBlocking {
        val (useCase, txDao, loanDao) = buildUseCase()
        assertEquals(SaveEntryResult.NoAmount, useCase.execute("lunch"))
        assertEquals(SaveEntryResult.NoAmount, useCase.execute("0 coffee"))
        assertEquals(SaveEntryResult.NoAmount, useCase.execute("   "))
        assertEquals(0, txDao.items.size)
        assertEquals(0, loanDao.items.size)
    }

    @Test
    fun returnsFailedWhenDatabaseThrows() = runBlocking {
        val (useCase, _, _) = buildUseCase(txDao = FakeTransactionDao(failOnInsert = IllegalStateException("disk full")))
        val result = useCase.execute("500 coffee")
        assertTrue(result is SaveEntryResult.Failed)
    }
}
