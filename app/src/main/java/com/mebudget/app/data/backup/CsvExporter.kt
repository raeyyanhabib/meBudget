package com.mebudget.app.data.backup

import com.mebudget.app.data.local.TransactionEntity
import java.io.BufferedWriter
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

/**
 * Exports local transactions to an RFC-4180 CSV stream (used with Android SAF).
 * Neutralizes spreadsheet formula injection (OWASP) by prefixing leading trigger
 * characters (=, +, -, @, tab, CR) with a single quote on text fields.
 */
class CsvExporter {
    fun export(
        transactions: List<TransactionEntity>,
        categoriesById: Map<Int, String>,
        outputStream: OutputStream
    ) {
        BufferedWriter(OutputStreamWriter(outputStream, StandardCharsets.UTF_8)).use { writer ->
            writer.write(CSV_HEADER)
            writer.newLine()
            for (tx in transactions) {
                val categoryName = tx.categoryId?.let { categoriesById[it] }.orEmpty()
                val row = listOf(
                    tx.timestamp.toString(),
                    escapeCsv(tx.type),
                    tx.amount.toString(),
                    escapeCsv(tx.currencyCode),
                    escapeCsv(sanitizeFormulaPrefix(categoryName)),
                    escapeCsv(sanitizeFormulaPrefix(tx.rawText)),
                    escapeCsv(sanitizeFormulaPrefix(tx.note))
                ).joinToString(",")
                writer.write(row)
                writer.newLine()
            }
        }
    }

    private fun sanitizeFormulaPrefix(value: String): String =
        if (value.isNotEmpty() && value[0] in FORMULA_PREFIXES) {
            "'$value"
        } else {
            value
        }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') ||
            value.contains('\n') || value.contains('\r')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    companion object {
        const val CSV_HEADER = "timestamp,type,amount,currencyCode,categoryName,rawText,note"
        val FORMULA_PREFIXES: Set<Char> = setOf('=', '+', '-', '@', '\t', '\r')
    }
}
