package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity

data class ParsedTransaction(
    val type: String,          // "EXPENSE" | "ALLOWANCE"
    val amount: Double?,
    val currencyCode: String,
    val categoryId: Int?,
    val displayText: String
)

object TransactionParser {
    private val amountRegex = Regex("""(\d+(?:[.,]\d{1,2})?)""")
    private val currencyMap = mapOf(
        "usd" to "USD", "dollar" to "USD", "dollars" to "USD", "$" to "USD",
        "eur" to "EUR", "euro" to "EUR", "€" to "EUR",
        "gbp" to "GBP", "pound" to "GBP", "£" to "GBP",
        "pkr" to "PKR", "rs" to "PKR", "rupees" to "PKR",
        "aed" to "AED", "dirham" to "AED",
        "sar" to "SAR", "riyal" to "SAR"
    )
    private val allowanceHints = setOf("allowance", "income", "received", "got", "salary", "pocket")

    fun parse(
        input: String,
        defaultCurrency: String,
        categories: List<CategoryEntity>,
        autocorrectEnabled: Boolean
    ): ParsedTransaction {
        val cleanInput = input.trim()
        val words = cleanInput.split(Regex("""\s+""")).toMutableList()

        // 1. Extract amount
        val amount = amountRegex.find(cleanInput)?.value?.replace(",", "")?.toDoubleOrNull()

        // 2. Detect currency override
        val detectedCurrency = words.firstNotNullOfOrNull { word ->
            currencyMap[word.lowercase().trimEnd('.', ',')]
        } ?: defaultCurrency

        // 3. Detect Expense vs Allowance
        val isAllowance = words.any { it.lowercase() in allowanceHints }
        val type = if (isAllowance) "ALLOWANCE" else "EXPENSE"

        // 4. Match category template with fuzzy tolerance & optional autocorrect
        var matchedCategoryId: Int? = null
        outer@ for (cat in categories) {
            val keywords = cat.keywords.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            for (i in words.indices) {
                val token = words[i].trimEnd('.', ',')
                for (kw in keywords) {
                    if (FuzzyMatcher.isFuzzyMatch(token, kw)) {
                        matchedCategoryId = cat.id
                        if (autocorrectEnabled) words[i] = kw
                        break@outer
                    }
                }
            }
        }

        return ParsedTransaction(
            type = type,
            amount = amount,
            currencyCode = detectedCurrency,
            categoryId = matchedCategoryId,
            displayText = if (autocorrectEnabled) words.joinToString(" ") else cleanInput
        )
    }
}
