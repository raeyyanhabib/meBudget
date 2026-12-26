package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionParserTest {

    private val sampleCategories = listOf(
        CategoryEntity(
            id = 1,
            name = "University",
            keywords = "uni,university,canteen",
            monthlyLimit = null,
            colorHex = "#4CAF50"
        ),
        CategoryEntity(
            id = 2,
            name = "Football / Sports",
            keywords = "football,futsal,sports",
            monthlyLimit = null,
            colorHex = "#2196F3"
        ),
        CategoryEntity(
            id = 3,
            name = "Petrol",
            keywords = "petrol,fuel,gas",
            monthlyLimit = null,
            colorHex = "#FF9800"
        )
    )

    @Test
    fun fuzzyMatcher_acceptsMinorTyposAndRejectsShortMismatches() {
        assertTrue(FuzzyMatcher.isFuzzyMatch("univrsity", "university"))
        assertTrue(FuzzyMatcher.isFuzzyMatch("fotbal", "football"))
        assertTrue(FuzzyMatcher.isFuzzyMatch("petrl", "petrol"))
        assertFalse(FuzzyMatcher.isFuzzyMatch("uno", "uni"))
    }

    @Test
    fun parse_expenseWithFuzzyCategoryAndAutocorrectOn() {
        val parsed = TransactionParser.parse(
            input = "450 lunch univrsity",
            defaultCurrency = "PKR",
            categories = sampleCategories,
            autocorrectEnabled = true
        )

        assertEquals("EXPENSE", parsed.type)
        assertEquals(450.0, parsed.amount!!, 0.001)
        assertEquals("PKR", parsed.currencyCode)
        assertEquals(1, parsed.categoryId)
        assertEquals("450 lunch university", parsed.displayText)
    }

    @Test
    fun parse_expenseWithAutocorrectOffPreservesRawText() {
        val parsed = TransactionParser.parse(
            input = "450 lunch univrsity",
            defaultCurrency = "PKR",
            categories = sampleCategories,
            autocorrectEnabled = false
        )

        assertEquals(1, parsed.categoryId)
        assertEquals("450 lunch univrsity", parsed.displayText)
    }

    @Test
    fun parse_detectsForeignCurrencyOverride() {
        val parsed = TransactionParser.parse(
            input = "spent 1 USD coffee",
            defaultCurrency = "PKR",
            categories = sampleCategories,
            autocorrectEnabled = true
        )

        assertEquals("EXPENSE", parsed.type)
        assertEquals(1.0, parsed.amount!!, 0.001)
        assertEquals("USD", parsed.currencyCode)
    }

    @Test
    fun parse_detectsAllowanceEntry() {
        val parsed = TransactionParser.parse(
            input = "got 15000 allowance",
            defaultCurrency = "PKR",
            categories = sampleCategories,
            autocorrectEnabled = true
        )

        assertEquals("ALLOWANCE", parsed.type)
        assertEquals(15000.0, parsed.amount!!, 0.001)
        assertEquals("PKR", parsed.currencyCode)
    }
}
