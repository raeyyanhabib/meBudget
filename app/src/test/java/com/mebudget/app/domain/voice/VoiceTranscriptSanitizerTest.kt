package com.mebudget.app.domain.voice

import com.mebudget.app.domain.parser.TransactionParser
import com.mebudget.app.domain.parser.TriggerDictionary
import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceTranscriptSanitizerTest {

    private val defaultCategories = TriggerDictionary.defaultCategoryTemplates
        .mapIndexed { index, seed -> seed.toEntity().copy(id = index + 1) }

    @Test
    fun stripsInjectedDollarSymbolAndDefaultsToPkr() {
        val sanitized = VoiceTranscriptSanitizer.sanitize(listOf("spent \$500 on lunch"))
        assertEquals("spent 500 on lunch", sanitized)

        val parsed = TransactionParser.parse(sanitized, "PKR", defaultCategories, true)
        assertEquals("EXPENSE", parsed.type)
        assertEquals(500.0, parsed.amount!!, 0.001)
        assertEquals("PKR", parsed.currencyCode)
    }

    @Test
    fun stripsInjectedSymbolFromLoansAndKeepsPkr() {
        val sanitized = VoiceTranscriptSanitizer.sanitize(listOf("loaned \$1,500 to Ali"))
        assertEquals("loaned 1,500 to Ali", sanitized)

        val parsed = TransactionParser.parse(sanitized, "PKR", defaultCategories, true)
        assertEquals("LOAN", parsed.type)
        assertEquals(1500.0, parsed.amount!!, 0.001)
        assertEquals("PKR", parsed.currencyCode)
        assertEquals("Ali", parsed.personName)
    }

    @Test
    fun stripsInjectedPoundSymbolAndDefaultsToPkr() {
        val sanitized = VoiceTranscriptSanitizer.sanitize(listOf("paid £200 for petrol"))
        assertEquals("paid 200 for petrol", sanitized)

        val parsed = TransactionParser.parse(sanitized, "PKR", defaultCategories, true)
        assertEquals(200.0, parsed.amount!!, 0.001)
        assertEquals("PKR", parsed.currencyCode)
    }

    @Test
    fun prefersHypothesisWithExplicitSpokenCurrencyWord() {
        val sanitized = VoiceTranscriptSanitizer.sanitize(
            listOf("spent \$5 on coffee", "spent 5 dollars on coffee")
        )
        assertEquals("spent 5 dollars on coffee", sanitized)

        val parsed = TransactionParser.parse(sanitized, "PKR", defaultCategories, true)
        assertEquals(5.0, parsed.amount!!, 0.001)
        assertEquals("USD", parsed.currencyCode)
    }

    @Test
    fun keepsExplicitCurrencyCodesAndWords() {
        val usd = VoiceTranscriptSanitizer.sanitize(listOf("spent 1 USD coffee"))
        assertEquals("spent 1 USD coffee", usd)
        assertEquals("USD", TransactionParser.parse(usd, "PKR", defaultCategories, true).currencyCode)

        val eur = VoiceTranscriptSanitizer.sanitize(listOf("spent 20 euros dinner"))
        assertEquals("spent 20 euros dinner", eur)
        assertEquals("EUR", TransactionParser.parse(eur, "PKR", defaultCategories, true).currencyCode)
    }
}
