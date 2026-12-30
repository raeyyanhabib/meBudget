package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity
import com.mebudget.app.data.local.LoanDirection
import java.util.Locale

data class ParsedTransaction(
    val type: String,          // "EXPENSE" | "ALLOWANCE" | "LOAN"
    val amount: Double?,
    val currencyCode: String,
    val categoryId: Int?,
    val displayText: String,
    val personName: String? = null,
    val loanDirection: String = LoanDirection.GIVEN
)

object TransactionParser {
    private val whitespaceRegex = Regex("""\s+""")
    private val timeRegex = Regex("""\b\d{1,2}:\d{2}\b""")
    private val amountCandidateRegex = Regex(
        """(?i)(?<![a-z0-9])(?<prefix>[$€£]|rs\.?\s*)?(?<num>\d{1,3}(?:,\d{3})+(?:\.\d{1,2})?|\d+(?:\.\d{1,2})?)(?<suffix>[a-z$€£]+)?"""
    )
    private val punctuationTrimChars = charArrayOf('.', ',', '!', '?', ';', ':', '\'', '\u2019')

    private data class AmountCandidate(
        val value: Double,
        val currencyCode: String?,
        val score: Int,
        val startIndex: Int
    )

    fun parse(
        input: String,
        defaultCurrency: String,
        categories: List<CategoryEntity>,
        autocorrectEnabled: Boolean
    ): ParsedTransaction = parse(
        input = input,
        defaultCurrency = defaultCurrency,
        keywordIndex = CategoryKeywordIndex.from(categories),
        autocorrectEnabled = autocorrectEnabled
    )

    fun parse(
        input: String,
        defaultCurrency: String,
        keywordIndex: CategoryKeywordIndex,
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

        val words = cleanInput.split(whitespaceRegex).toMutableList()
        val normalizedTokens = words.map { normalizeToken(it) }

        // 1. Smart amount + currency extraction (handles multiple numbers, units, times, & attached currency)
        val (amount, attachedCurrency) = extractAmountAndCurrency(cleanInput)

        // 2. Detect currency override (prefer currency bound to the winning amount, then standalone token)
        val detectedCurrency = attachedCurrency
            ?: normalizedTokens.firstNotNullOfOrNull { token ->
                TriggerDictionary.currencyAliases[token]
            }
            ?: defaultCurrency

        // 3. Detect LOAN vs ALLOWANCE vs EXPENSE (any word containing/starting with "loan" routes to Loans)
        val isLoan = normalizedTokens.any {
            it in TriggerDictionary.loanTriggerWords || it.startsWith("loan")
        }
        val isAllowance = !isLoan && normalizedTokens.any { it in TriggerDictionary.allowanceTriggerWords }
        val type = when {
            isLoan -> "LOAN"
            isAllowance -> "ALLOWANCE"
            else -> "EXPENSE"
        }

        // 4. For loans, detect direction (TAKEN vs GIVEN) and extract person name
        if (isLoan) {
            val isTaken = normalizedTokens.any { it in TriggerDictionary.loanTakenCueWords }
            val direction = if (isTaken) LoanDirection.TAKEN else LoanDirection.GIVEN
            val personName = extractPersonName(words, normalizedTokens)
            return ParsedTransaction(
                type = "LOAN",
                amount = amount,
                currencyCode = detectedCurrency,
                categoryId = null,
                displayText = cleanInput,
                personName = personName,
                loanDirection = direction
            )
        }

        // 5. Two-pass automatic categorization using precomputed keyword index.
        var matchedCategoryId: Int? = null

        exactPass@ for (entry in keywordIndex.entries) {
            val keywords = entry.keywords
            for (i in normalizedTokens.indices) {
                val token = normalizedTokens[i]
                if (token.isEmpty()) continue
                if (keywordIndex.exactKeywordToCategoryId[token] == entry.categoryId) {
                    for (kw in keywords) {
                        if (token == kw) {
                            matchedCategoryId = entry.categoryId
                            if (autocorrectEnabled) words[i] = kw
                            break@exactPass
                        }
                    }
                }
            }
        }

        if (matchedCategoryId == null) {
            fuzzyPass@ for (entry in keywordIndex.entries) {
                val keywords = entry.keywords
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
                        if (FuzzyMatcher.isFuzzyMatchNormalized(token, kw)) {
                            matchedCategoryId = entry.categoryId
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

    /**
     * Scores every numeric candidate when an input contains multiple numbers
     * (e.g., quantities, measurements like "200ml" / "2 kg", or clock times like "9:15 am")
     * so the actual price wins over incidental numbers.
     */
    private fun extractAmountAndCurrency(
        cleanInput: String
    ): Pair<Double?, String?> {
        val timeRanges = timeRegex.findAll(cleanInput).map { it.range }.toList()
        val candidates = mutableListOf<AmountCandidate>()

        for (match in amountCandidateRegex.findAll(cleanInput)) {
            if (timeRanges.any { match.range.first <= it.last && match.range.last >= it.first }) {
                continue
            }

            val rawNum = match.groups["num"]?.value ?: continue
            val value = rawNum.replace(",", "").toDoubleOrNull() ?: continue

            val rawPrefix = match.groups["prefix"]?.value?.trim()?.trimEnd('.')?.lowercase(Locale.ROOT).orEmpty()
            val rawSuffix = match.groups["suffix"]?.value?.trim(*punctuationTrimChars)?.lowercase(Locale.ROOT).orEmpty()

            val prevWord = cleanInput.substring(0, match.range.first)
                .trimEnd()
                .substringAfterLast(' ')
                .trim(*punctuationTrimChars)
                .lowercase(Locale.ROOT)
            val nextWord = cleanInput.substring((match.range.last + 1).coerceAtMost(cleanInput.length))
                .trimStart()
                .substringBefore(' ')
                .trim(*punctuationTrimChars)
                .lowercase(Locale.ROOT)

            val attachedCurrency = TriggerDictionary.currencyAliases[rawPrefix]
                ?: TriggerDictionary.currencyAliases[rawSuffix]
            val adjacentCurrency = TriggerDictionary.currencyAliases[prevWord]
                ?: TriggerDictionary.currencyAliases[nextWord]
            val currencyCode = attachedCurrency ?: adjacentCurrency

            val hasNonPriceUnit = rawSuffix in TriggerDictionary.nonPriceUnitWords ||
                rawSuffix in TriggerDictionary.ordinalSuffixes ||
                nextWord in TriggerDictionary.nonPriceUnitWords

            var score = 0
            if (currencyCode != null) {
                score += 100
            }
            if (!hasNonPriceUnit && prevWord in TriggerDictionary.priceCueWords) {
                score += 50
            }
            if (rawNum.contains(',') || rawNum.contains('.')) {
                score += 15
            }
            if (hasNonPriceUnit) {
                score -= 80
            }
            val isSmallWholeInt = !rawNum.contains(',') && !rawNum.contains('.') && value in 1.0..20.0
            if (isSmallWholeInt && currencyCode == null && !hasNonPriceUnit &&
                nextWord.isNotEmpty() && nextWord !in TriggerDictionary.priceCueWords
            ) {
                score -= 40
            }

            candidates.add(
                AmountCandidate(
                    value = value,
                    currencyCode = currencyCode,
                    score = score,
                    startIndex = match.range.first
                )
            )
        }

        if (candidates.isEmpty()) return null to null
        if (candidates.size == 1) {
            val only = candidates.first()
            return only.value to only.currencyCode
        }

        val winner = candidates.maxWith(
            compareBy<AmountCandidate>({ it.score }, { it.value }, { it.startIndex })
        )
        return winner.value to winner.currencyCode
    }

    private fun extractPersonName(rawWords: List<String>, normalized: List<String>): String? {
        // Pattern 1: "... from <Name>" (e.g., "borrowed 2000 from Sara", "loan 500 from Ali")
        val fromIndex = normalized.indexOf("from")
        if (fromIndex >= 0 && fromIndex + 1 < rawWords.size) {
            val candidate = rawWords[fromIndex + 1].trim(*punctuationTrimChars)
            val norm = candidate.lowercase(Locale.ROOT)
            if (isValidPersonCandidate(candidate, norm)) {
                return formatPersonName(candidate)
            }
        }

        // Pattern 2: "... to <Name>" (e.g., "loaned 2000 to Ali", "owe 600 to Bilal")
        val toIndex = normalized.indexOf("to")
        if (toIndex >= 0 && toIndex + 1 < rawWords.size) {
            val candidate = rawWords[toIndex + 1].trim(*punctuationTrimChars)
            val norm = candidate.lowercase(Locale.ROOT)
            if (isValidPersonCandidate(candidate, norm)) {
                return formatPersonName(candidate)
            }
        }

        // Pattern 3: "<Name> se ..." (Roman Urdu borrowed)
        val seIndex = normalized.indexOf("se")
        if (seIndex > 0) {
            val candidate = rawWords[seIndex - 1].trim(*punctuationTrimChars)
            val norm = candidate.lowercase(Locale.ROOT)
            if (isValidPersonCandidate(candidate, norm)) {
                return formatPersonName(candidate)
            }
        }

        // Pattern 4: "<Name> ko ..." (Roman Urdu lent)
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
}
