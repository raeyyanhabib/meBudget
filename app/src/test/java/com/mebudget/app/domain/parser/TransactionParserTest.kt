package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.LoanDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionParserTest {

    private val defaultCategories = TriggerDictionary.defaultCategoryTemplates
        .mapIndexed { index, seed -> seed.toEntity().copy(id = index + 1) }

    private fun categoryNameFor(id: Int?): String? =
        defaultCategories.firstOrNull { it.id == id }?.name

    @Test
    fun dictionary_hasTenCategoriesWithTenToTwentyKeywordsEach() {
        assertEquals(10, TriggerDictionary.defaultCategoryTemplates.size)
        val names = TriggerDictionary.defaultCategoryTemplates.map { it.name }
        assertTrue("Sports" in names)
        assertTrue("Travelling" in names)
        assertFalse("Football" in names)
        TriggerDictionary.defaultCategoryTemplates.forEach { seed ->
            assertTrue(
                "Category ${seed.name} has ${seed.keywords.size} keywords",
                seed.keywords.size in 10..20
            )
        }
    }

    @Test
    fun fuzzyMatcher_acceptsMinorTyposAndRejectsShortMismatches() {
        assertTrue(FuzzyMatcher.isFuzzyMatch("univrsity", "university"))
        assertTrue(FuzzyMatcher.isFuzzyMatch("fotbal", "football"))
        assertTrue(FuzzyMatcher.isFuzzyMatch("petrl", "petrol"))
        assertFalse(FuzzyMatcher.isFuzzyMatch("uno", "uni"))
    }

    @Test
    fun parse_autoCategorizesFromPlaceAndAmount() {
        val cases = listOf(
            "450 canteen" to "University",
            "1,200 petrol" to "Travelling",
            "800 turf" to "Sports",
            "600 burger" to "Food & Dining",
            "2500 imtiaz" to "Groceries",
            "900 office" to "Work & Office"
        )
        cases.forEach { (input, expectedCategory) ->
            val parsed = TransactionParser.parse(
                input = input,
                defaultCurrency = "PKR",
                categories = defaultCategories,
                autocorrectEnabled = true
            )
            assertEquals("EXPENSE", parsed.type)
            assertEquals("Input: $input", expectedCategory, categoryNameFor(parsed.categoryId))
        }
    }

    @Test
    fun parse_expenseWithFuzzyCategoryAndAutocorrectToggle() {
        val corrected = TransactionParser.parse(
            input = "450 univrsity",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("EXPENSE", corrected.type)
        assertEquals(450.0, corrected.amount!!, 0.001)
        assertEquals("University", categoryNameFor(corrected.categoryId))
        assertEquals("450 university", corrected.displayText)

        val preserved = TransactionParser.parse(
            input = "450 univrsity",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = false
        )
        assertEquals("University", categoryNameFor(preserved.categoryId))
        assertEquals("450 univrsity", preserved.displayText)
    }

    @Test
    fun parse_exactMatchTakesPriorityOverFuzzyMatch() {
        val parsed = TransactionParser.parse(
            input = "450 lunch univrsity",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("EXPENSE", parsed.type)
        assertEquals(450.0, parsed.amount!!, 0.001)
        assertEquals("Food & Dining", categoryNameFor(parsed.categoryId))
    }

    @Test
    fun parse_detectsForeignCurrencyAndAllowance() {
        val usd = TransactionParser.parse(
            input = "spent 1 USD coffee",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("EXPENSE", usd.type)
        assertEquals(1.0, usd.amount!!, 0.001)
        assertEquals("USD", usd.currencyCode)
        assertEquals("Food & Dining", categoryNameFor(usd.categoryId))

        val allowance = TransactionParser.parse(
            input = "got 15000 allowance",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("ALLOWANCE", allowance.type)
        assertEquals(15000.0, allowance.amount!!, 0.001)
        assertEquals("PKR", allowance.currencyCode)
    }

    @Test
    fun parse_detectsLoanAndExtractsPersonName() {
        val english = TransactionParser.parse(
            input = "loaned 2000 to Ali",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("LOAN", english.type)
        assertEquals(2000.0, english.amount!!, 0.001)
        assertEquals("Ali", english.personName)

        val withReason = TransactionParser.parse(
            input = "lent 500 to Hamza for lunch",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("LOAN", withReason.type)
        assertEquals(500.0, withReason.amount!!, 0.001)
        assertEquals("Hamza", withReason.personName)

        val romanUrdu = TransactionParser.parse(
            input = "Ali ko 1,500 udhar",
            defaultCurrency = "PKR",
            categories = defaultCategories,
            autocorrectEnabled = true
        )
        assertEquals("LOAN", romanUrdu.type)
        assertEquals(LoanDirection.GIVEN, romanUrdu.loanDirection)
        assertEquals(1500.0, romanUrdu.amount!!, 0.001)
        assertEquals("Ali", romanUrdu.personName)
    }

    @Test
    fun parse_detectsLoanDirectionsAndVariants() {
        val simpleLoan = TransactionParser.parse("loan 500 to Ali", "PKR", defaultCategories, true)
        assertEquals("LOAN", simpleLoan.type)
        assertEquals(LoanDirection.GIVEN, simpleLoan.loanDirection)
        assertEquals("Ali", simpleLoan.personName)

        val loaning = TransactionParser.parse("loaning 800 to Hamza", "PKR", defaultCategories, true)
        assertEquals("LOAN", loaning.type)
        assertEquals(LoanDirection.GIVEN, loaning.loanDirection)
        assertEquals("Hamza", loaning.personName)

        val borrowed = TransactionParser.parse("borrowed 2000 from Sara", "PKR", defaultCategories, true)
        assertEquals("LOAN", borrowed.type)
        assertEquals(LoanDirection.TAKEN, borrowed.loanDirection)
        assertEquals(2000.0, borrowed.amount!!, 0.001)
        assertEquals("Sara", borrowed.personName)

        val tookLoan = TransactionParser.parse("took loan 1000 from Ahmed", "PKR", defaultCategories, true)
        assertEquals("LOAN", tookLoan.type)
        assertEquals(LoanDirection.TAKEN, tookLoan.loanDirection)
        assertEquals("Ahmed", tookLoan.personName)

        val owe = TransactionParser.parse("owe 600 to Bilal", "PKR", defaultCategories, true)
        assertEquals("LOAN", owe.type)
        assertEquals(LoanDirection.TAKEN, owe.loanDirection)
        assertEquals("Bilal", owe.personName)

        val romanTaken = TransactionParser.parse("Sara se 1500 udhar liya", "PKR", defaultCategories, true)
        assertEquals("LOAN", romanTaken.type)
        assertEquals(LoanDirection.TAKEN, romanTaken.loanDirection)
        assertEquals("Sara", romanTaken.personName)
    }

    @Test
    fun parse_multiNumberPicksPriceOverQuantityMeasurementAndTime() {
        val cases = listOf(
            Triple("bought 2 burgers for 900", 900.0, "PKR"),
            Triple("2 burgers 900", 900.0, "PKR"),
            Triple("3 samosas 150 rupees", 150.0, "PKR"),
            Triple("200ml juice 120", 120.0, "PKR"),
            Triple("3 liters petrol 850", 850.0, "PKR"),
            Triple("2 kg chicken 1200", 1200.0, "PKR"),
            Triple("at 5 pm spent 450 lunch", 450.0, "PKR"),
            Triple("9:15 am petrol 1200", 1200.0, "PKR"),
            Triple("2 coffees \$5", 5.0, "USD"),
            Triple("\$5 for 2 coffees", 5.0, "USD"),
            Triple("500 rs for 2 shirts", 500.0, "PKR")
        )
        cases.forEach { (input, expectedAmount, expectedCurrency) ->
            val parsed = TransactionParser.parse(
                input = input,
                defaultCurrency = "PKR",
                categories = defaultCategories,
                autocorrectEnabled = true
            )
            assertEquals("Amount for: $input", expectedAmount, parsed.amount!!, 0.001)
            assertEquals("Currency for: $input", expectedCurrency, parsed.currencyCode)
        }
    }

    @Test
    fun parse_supportsShorthandMultipliersAndUsCoins() {
        val cases = listOf(
            Triple("5k shopping", 5000.0, "PKR"),
            Triple("2.5k petrol", 2500.0, "PKR"),
            Triple("5 grand rent", 5000.0, "PKR"),
            Triple("a grand taxi", 1000.0, "PKR"),
            Triple("half a grand lunch", 500.0, "PKR"),
            Triple("5m house", 5_000_000.0, "PKR"),
            Triple("1.5 million car", 1_500_000.0, "PKR"),
            Triple("50 cents gum", 0.50, "USD"),
            Triple("50¢ gum", 0.50, "USD"),
            Triple("a quarter parking", 0.25, "USD"),
            Triple("3 quarters parking", 0.75, "USD"),
            Triple("three quarters arcade", 0.75, "USD"),
            Triple("2 dimes candy", 0.20, "USD"),
            Triple("2 dollars 50 cents coffee", 2.50, "USD"),
            Triple("2 dollars and 50 cents coffee", 2.50, "USD"),
            Triple("5 dollars and a quarter lunch", 5.25, "USD")
        )
        cases.forEach { (input, expectedAmount, expectedCurrency) ->
            val parsed = TransactionParser.parse(
                input = input,
                defaultCurrency = "PKR",
                categories = defaultCategories,
                autocorrectEnabled = true
            )
            assertEquals("Amount for: $input", expectedAmount, parsed.amount!!, 0.001)
            assertEquals("Currency for: $input", expectedCurrency, parsed.currencyCode)
        }

        val loanGrand = TransactionParser.parse("loaned 5 grand to Ali", "PKR", defaultCategories, true)
        assertEquals("LOAN", loanGrand.type)
        assertEquals(5000.0, loanGrand.amount!!, 0.001)
        assertEquals("Ali", loanGrand.personName)
        assertEquals("PKR", loanGrand.currencyCode)
    }
}
