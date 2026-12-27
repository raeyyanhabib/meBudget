package com.mebudget.app.data.backup

import com.mebudget.app.data.local.CategoryDao
import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.TransactionDao
import com.mebudget.app.data.local.TransactionEntity
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

data class CsvImportResult(
    val importedCount: Int,
    val skippedDuplicates: Int,
    val createdCategories: Int
)

/**
 * Restores transactions from a CSV stream exported by [CsvExporter].
 * Validates header, creates missing categories, and deduplicates on (timestamp + amount + rawText).
 */
class CsvImporter(
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao
) {
    suspend fun import(inputStream: InputStream): CsvImportResult {
        var importedCount = 0
        var skippedDuplicates = 0
        var createdCategories = 0

        BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8)).use { reader ->
            val header = reader.readLine()?.trim()
                ?: throw IllegalArgumentException("CSV file is empty.")
            if (header != CsvExporter.CSV_HEADER) {
                throw IllegalArgumentException("Invalid CSV header. Expected: ${CsvExporter.CSV_HEADER}")
            }

            val categoryCache = categoryDao.getAll()
                .associate { it.name.lowercase() to it.id }
                .toMutableMap()
            reader.lineSequence()
                .filter { it.isNotBlank() }
                .forEach { line ->
                    val columns = parseCsvLine(line)
                    if (columns.size < 7) return@forEach

                    val timestamp = columns[0].toLongOrNull()?.takeIf { it > 0L } ?: return@forEach
                    val type = columns[1].trim().uppercase()
                    if (type !in VALID_TRANSACTION_TYPES) return@forEach
                    val amount = columns[2].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
                        ?: return@forEach
                    val currencyCode = columns[3].trim().uppercase()
                    if (currencyCode.isEmpty()) return@forEach
                    val categoryName = unsanitizeFormulaPrefix(columns[4]).trim()
                    val rawText = unsanitizeFormulaPrefix(columns[5])
                    val note = unsanitizeFormulaPrefix(columns[6])

                    if (transactionDao.existsDuplicate(timestamp, amount, rawText)) {
                        skippedDuplicates++
                        return@forEach
                    }

                    val categoryId = if (categoryName.isNotEmpty()) {
                        val key = categoryName.lowercase()
                        categoryCache[key] ?: run {
                            createdCategories++
                            val id = categoryDao.insert(
                                CategoryEntity(
                                    name = categoryName,
                                    keywords = key,
                                    monthlyLimit = null,
                                    colorHex = DEFAULT_IMPORTED_COLOR
                                )
                            ).toInt()
                            categoryCache[key] = id
                            id
                        }
                    } else {
                        null
                    }

                    transactionDao.insert(
                        TransactionEntity(
                            type = type,
                            amount = amount,
                            currencyCode = currencyCode,
                            categoryId = categoryId,
                            rawText = rawText,
                            note = note,
                            timestamp = timestamp
                        )
                    )
                    importedCount++
                }
        }

        return CsvImportResult(
            importedCount = importedCount,
            skippedDuplicates = skippedDuplicates,
            createdCategories = createdCategories
        )
    }

    /** Reverses [CsvExporter]'s formula-injection neutralization so restored text stays exact. */
    private fun unsanitizeFormulaPrefix(value: String): String =
        if (value.length >= 2 && value[0] == '\'' && value[1] in CsvExporter.FORMULA_PREFIXES) {
            value.substring(1)
        } else {
            value
        }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    current.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private companion object {
        const val DEFAULT_IMPORTED_COLOR = "#607D8B"
        val VALID_TRANSACTION_TYPES = setOf("EXPENSE", "ALLOWANCE")
    }
}
