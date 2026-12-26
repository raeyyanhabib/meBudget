package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity
import java.util.Locale

data class ParsedTransaction(
    val type: String,          // "EXPENSE" | "ALLOWANCE" | "LOAN"
    val amount: Double?,
    val currencyCode: String,
    val categoryId: Int?,
    val displayText: String,
    val personName: String? = null
)

object TransactionParser {
    private val amountRegex = Regex("""(\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)""")
    private val punctuationTrimChars = charArrayOf('.', ',', '!', '?', ';', ':')

    fun parse(
        input: String,
        defaultCurrency: String,
        categories: List<CategoryEntity>,
        autocorrectEnabled: Boolean
    ): ParsedTransaction {
        val cleanInput = input.trim()
        if (cleanInput.isEmpty()) {
            return ParsedTransaction(
                type = "EXPENSE",
                amount = null,
                currencyCode = defaultCurrency,
                categoryId = null,
                displayText = ""
            )
        }

        val words = cleanInput.split(Regex("""\s+""")).toMutableList()
        val normalizedTokens = words.map { normalizeToken(it) }

        // 1. Extract amount (supports comma-grouped amounts like 1,500 or decimals like 450.50)
        val amount = amountRegex.find(cleanInput)
            ?.value
            ?.replace(",", "")
            ?.toDoubleOrNull()

        // 2. Detect currency override
        val detectedCurrency = normalizedTokens.firstNotNullOfOrNull { token ->
            TriggerDictionary.currencyAliases[token]
        } ?: defaultCurrency

        // 3. Detect LOAN vs ALLOWANCE vs EXPENSE
        val isLoan = normalizedTokens.any { it in TriggerDictionary.loanTriggerWords }
        val isAllowance = !isLoan && normalizedTokens.any { it in TriggerDictionary.allowanceTriggerWords }
        val type = when {
            isLoan -> "LOAN"
            isAllowance -> "ALLOWANCE"
            else -> "EXPENSE"
        }

        // 4. For loans, extract person name instead of matching an expense category
        if (isLoan) {
            val personName = extractPersonName(words, normalizedTokens)
            return ParsedTransaction(
                type = "LOAN",
                amount = amount,
                currencyCode = detectedCurrency,
                categoryId = null,
                displayText = cleanInput,
                personName = personName
            )
        }

        // 5. Two-pass automatic categorization:
        //    Pass 1: Exact keyword match across all categories (highest precision).
        //    Pass 2: Fuzzy Levenshtein match for minor typos / speech mishearings.
        var matchedCategoryId: Int? = null

        exactPass@ for (cat in categories) {
            val keywords = splitKeywords(cat.keywords)
            for (i in normalizedTokens.indices) {
                val token = normalizedTokens[i]
                if (token.isEmpty()) continue
                for (kw in keywords) {
                    if (token == kw) {
                        matchedCategoryId = cat.id
                        if (autocorrectEnabled) words[i] = kw
                        break@exactPass
                    }
                }
            }
        }

        if (matchedCategoryId == null) {
            fuzzyPass@ for (cat in categories) {
                val keywords = splitKeywords(cat.keywords)
                for (i in normalizedTokens.indices) {
                    val token = normalizedTokens[i]
                    if (token.isEmpty() || token.any { it.isDigit() }) continue
                    if (token in TriggerDictionary.expenseTriggerWords ||
                        token in TriggerDictionary.allowanceTriggerWords ||
                        token in TriggerDictionary.currencyAliases
                    ) {
                        continue
                    }
                    for (kw in keywords) {
                        if (FuzzyMatcher.isFuzzyMatch(token, kw)) {
                            matchedCategoryId = cat.id
                            if (autocorrectEnabled) words[i] = kw
                            break@fuzzyPass
                        }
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

    private fun extractPersonName(rawWords: List<String>, normalized: List<String>): String? {
        // Pattern 1: "... to <Name>" (e.g., "loaned 2000 to Ali", "lent 500 to Hamza for lunch")
        val toIndex = normalized.indexOf("to")
        if (toIndex >= 0 && toIndex + 1 < rawWords.size) {
            val candidate = rawWords[toIndex + 1].trim(*punctuationTrimChars)
            val norm = candidate.lowercase(Locale.ROOT)
            if (isValidPersonCandidate(candidate, norm)) {
                return formatPersonName(candidate)
            }
        }

        // Pattern 2: "<Name> ko ..." (Roman Urdu, e.g., "Ali ko 1500 udhar")
        val koIndex = normalized.indexOf("ko")
        if (koIndex > 0) {
            val candidate = rawWords[koIndex - 1].trim(*punctuationTrimChars)
            val norm = candidate.lowercase(Locale.ROOT)
            if (isValidPersonCandidate(candidate, norm)) {
                return formatPersonName(candidate)
            }
        }

        // Fallback: first non-numeric, non-trigger, non-currency, non-stopword token
        for (i in rawWords.indices) {
            val raw = rawWords[i].trim(*punctuationTrimChars)
            val norm = normalized[i]
            if (isValidPersonCandidate(raw, norm)) {
                return formatPersonName(raw)
            }
        }
        return null
    }

    private fun isValidPersonCandidate(raw: String, normalized: String): Boolean {
        if (raw.isBlank()) return false
        if (raw.any { it.isDigit() }) return false
        if (normalized in TriggerDictionary.loanTriggerWords) return false
        if (normalized in TriggerDictionary.expenseTriggerWords) return false
        if (normalized in TriggerDictionary.allowanceTriggerWords) return false
        if (normalized in TriggerDictionary.currencyAliases) return false
        if (normalized in TriggerDictionary.personStopWords) return false
        return true
    }

    private fun formatPersonName(raw: String): String =
        raw.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
        }

    private fun normalizeToken(raw: String): String =
        raw.trim(*punctuationTrimChars).lowercase(Locale.ROOT)

    private fun splitKeywords(rawKeywords: String): List<String> =
        rawKeywords.split(",")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
}
