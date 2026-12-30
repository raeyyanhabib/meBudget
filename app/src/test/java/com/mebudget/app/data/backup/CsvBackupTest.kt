package com.mebudget.app.data.backup

import com.mebudget.app.data.local.CategoryCurrencyTotal
import com.mebudget.app.data.local.CategoryDao
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.CurrencyTypeTotal
import com.mebudget.app.data.local.TransactionDao
import com.mebudget.app.data.local.TransactionEntity
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CsvBackupTest {

    private class FakeCategoryDao : CategoryDao {
        private var nextId = 1
        val items = mutableListOf<CategoryEntity>()

        override fun observeAll(): Flow<List<CategoryEntity>> = MutableStateFlow(items.toList())
        override suspend fun getAll(): List<CategoryEntity> = items.toList()
        override suspend fun insert(category: CategoryEntity): Long {
            val saved = if (category.id == 0) category.copy(id = nextId++) else category
            items.removeAll { it.id == saved.id }
            items.add(saved)
            return saved.id.toLong()
        }
        override suspend fun insertAll(categories: List<CategoryEntity>) {
            categories.forEach { insert(it) }
        }
        override suspend fun update(category: CategoryEntity) {
            insert(category)
        }
        override suspend fun delete(category: CategoryEntity) {
            items.removeAll { it.id == category.id }
        }
    }

    private class FakeTransactionDao : TransactionDao {
        private var nextId = 1
        val items = mutableListOf<TransactionEntity>()

        override fun observeByRange(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> =
            MutableStateFlow(items.filter { it.timestamp in startMillis until endMillis })
        override fun observeAll(): Flow<List<TransactionEntity>> =
            MutableStateFlow(items.sortedByDescending { it.timestamp })
        override fun observeCycleTotalsByCurrency(
            startMillis: Long,
            endMillis: Long
        ): Flow<List<CurrencyTypeTotal>> = MutableStateFlow(emptyList())
        override fun observeCategoryTotalsByCurrency(
            startMillis: Long,
            endMillis: Long
        ): Flow<List<CategoryCurrencyTotal>> = MutableStateFlow(emptyList())
        override fun observeHasTransactionsBefore(beforeMillis: Long): Flow<Boolean> =
            MutableStateFlow(items.any { it.timestamp < beforeMillis })
        override suspend fun getAll(): List<TransactionEntity> = items.toList()
        override suspend fun existsDuplicate(timestamp: Long, amount: Double, rawText: String): Boolean =
            items.any { it.timestamp == timestamp && it.amount == amount && it.rawText == rawText }
        override suspend fun insert(transaction: TransactionEntity): Long {
            val saved = if (transaction.id == 0) transaction.copy(id = nextId++) else transaction
            items.removeAll { it.id == saved.id }
            items.add(saved)
            return saved.id.toLong()
        }
        override suspend fun update(transaction: TransactionEntity) {
            insert(transaction)
        }
        override suspend fun getIdsByCategory(categoryId: Int): List<Int> =
            items.filter { it.categoryId == categoryId }.map { it.id }
        override suspend fun reassignCategory(transactionIds: List<Int>, categoryId: Int) {
            val ids = transactionIds.toSet()
            items.replaceAll { tx -> if (tx.id in ids) tx.copy(categoryId = categoryId) else tx }
        }
        override suspend fun delete(transaction: TransactionEntity) {
            items.removeAll { it.id == transaction.id }
        }
    }

    @Test
    fun export_neutralizesFormulaInjectionPrefixes() {
        val exporter = CsvExporter()
        val tx = TransactionEntity(
            id = 1,
            type = "EXPENSE",
            amount = 500.0,
            currencyCode = "PKR",
            categoryId = 1,
            rawText = "=HYPERLINK(\"https://example.com\",\"click\")",
            note = "@SUM(A1:A2)",
            timestamp = 1766800000000L
        )
        val out = ByteArrayOutputStream()
        exporter.export(listOf(tx), mapOf(1 to "+Coffee"), out)
        val csv = out.toString(StandardCharsets.UTF_8.name())

        assertFalse(csv.contains(",=HYPERLINK"))
        assertFalse(csv.contains(",+Coffee"))
        assertFalse(csv.contains(",@SUM"))
    }

    @Test
    fun roundTrip_preservesQuotesFormulaStringsAndDeduplicates() = runBlocking {
        val exporter = CsvExporter()
        val sourceTx = TransactionEntity(
            id = 1,
            type = "EXPENSE",
            amount = 1250.5,
            currencyCode = "PKR",
            categoryId = 10,
            rawText = "=cmd, \"lunch\"",
            note = "-bonus, note",
            timestamp = 1766800001000L
        )

        val out = ByteArrayOutputStream()
        exporter.export(listOf(sourceTx), mapOf(10 to "Food & Dining"), out)
        val bytes = out.toByteArray()

        val catDao = FakeCategoryDao()
        val txDao = FakeTransactionDao()
        val importer = CsvImporter(catDao, txDao)

        val firstImport = importer.import(ByteArrayInputStream(bytes))
        assertEquals(1, firstImport.importedCount)
        assertEquals(0, firstImport.skippedDuplicates)
        assertEquals(1, firstImport.createdCategories)

        val restored = txDao.items.single()
        assertEquals(sourceTx.rawText, restored.rawText)
        assertEquals(sourceTx.note, restored.note)
        assertEquals(sourceTx.amount, restored.amount, 0.001)
        assertEquals("Food & Dining", catDao.items.single().name)

        // Second import deduplicates cleanly
        val secondImport = importer.import(ByteArrayInputStream(bytes))
        assertEquals(0, secondImport.importedCount)
        assertEquals(1, secondImport.skippedDuplicates)
        assertEquals(0, secondImport.createdCategories)
    }

    @Test
    fun import_skipsMalformedAndInvalidRows() = runBlocking {
        val csv = buildString {
            appendLine(CsvExporter.CSV_HEADER)
            appendLine("0,EXPENSE,100,PKR,Food,bad ts,note")
            appendLine("1766800002000,UNKNOWN,100,PKR,Food,bad type,note")
            appendLine("1766800003000,EXPENSE,-50,PKR,Food,negative,note")
            appendLine("1766800004000,EXPENSE,NaN,PKR,Food,nan,note")
            appendLine("1766800005000,ALLOWANCE,5000,PKR,,salary,monthly")
        }
        val importer = CsvImporter(FakeCategoryDao(), FakeTransactionDao())
        val result = importer.import(ByteArrayInputStream(csv.toByteArray(StandardCharsets.UTF_8)))

        assertEquals(1, result.importedCount)
        assertEquals(0, result.createdCategories)
    }
}
