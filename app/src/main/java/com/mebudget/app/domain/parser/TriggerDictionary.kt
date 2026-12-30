package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity
import java.util.Locale

/**
 * Built-in offline dictionary of transaction trigger words and default category templates.
 * Used during first-launch onboarding and for automatic categorization during quick entry.
 */
data class CategoryTemplateSeed(
    val name: String,
    val keywords: List<String>,
    val colorHex: String,
    val selectedByDefault: Boolean
) {
    fun toEntity(): CategoryEntity = CategoryEntity(
        name = name,
        keywords = keywords.joinToString(","),
        monthlyLimit = null,
        colorHex = colorHex
    )
}

object TriggerDictionary {

    fun normalizeKeywords(raw: String, fallbackName: String): String =
        raw.split(",")
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(fallbackName.trim().lowercase(Locale.ROOT)) }
            .joinToString(",")

    val expenseTriggerWords: Set<String> = setOf(
        "spent", "spend", "paid", "pay", "bought", "buy", "purchased", "purchase",
        "cost", "billed", "bill", "charged", "expense", "kharch", "kharcha",
        "diya", "diye", "dépensé", "ausgegeben", "gastado"
    )

    val allowanceTriggerWords: Set<String> = setOf(
        "allowance", "income", "received", "got", "salary", "pocket", "stipend",
        "bonus", "refund", "earned", "wage", "paycheck", "grant", "award",
        "mila", "mili", "tankhwa", "tanqwa", "reçu", "gehalt", "ingreso"
    )

    val loanTriggerWords: Set<String> = setOf(
        "loan", "loans", "loaned", "loaning", "lend", "lent", "lending",
        "borrow", "borrowed", "borrowing", "owe", "owed", "owes",
        "udhar", "udhaar", "qarz", "qarza", "advance", "fronted",
        "prêt", "verliehen", "prestado", "قرض", "ادھار"
    )

    val loanTakenCueWords: Set<String> = setOf(
        "borrow", "borrowed", "borrowing", "owe", "owed", "owes",
        "took", "take", "taken", "from", "return", "repay", "repaying",
        "payback", "se", "liya", "liye", "lena"
    )

    val loanGivenCueWords: Set<String> = setOf(
        "lent", "lend", "lending", "loaned", "diya", "diye", "dena"
    )

    val currencyAliases: Map<String, String> = mapOf(
        "usd" to "USD", "dollar" to "USD", "dollars" to "USD", "$" to "USD",
        "eur" to "EUR", "euro" to "EUR", "euros" to "EUR", "€" to "EUR",
        "gbp" to "GBP", "pound" to "GBP", "pounds" to "GBP", "£" to "GBP",
        "pkr" to "PKR", "rs" to "PKR", "rupee" to "PKR", "rupees" to "PKR",
        "aed" to "AED", "dirham" to "AED", "dirhams" to "AED",
        "sar" to "SAR", "riyal" to "SAR", "riyals" to "SAR",
        "cad" to "CAD", "aud" to "AUD", "inr" to "INR",
        "lira" to "TRY", "myr" to "MYR", "ringgit" to "MYR",
        "jpy" to "JPY", "yen" to "JPY"
    )

    val spokenCurrencyWords: Set<String> = currencyAliases.keys
        .filterNot { it == "$" || it == "€" || it == "£" }
        .toSet() + setOf("ڈالر", "روپے", "روپیہ", "ریال", "درہم", "دولار", "يورو", "جنيه")

    val personStopWords: Set<String> = setOf(
        "to", "for", "from", "the", "a", "an", "my", "on", "at", "in",
        "of", "and", "with", "by", "ko", "ne", "ka", "ki", "ke", "se",
        "today", "yesterday", "tomorrow", "money", "cash", "bucks", "friend",
        "took", "take", "taken", "give", "gave", "back", "return", "repay",
        "returning", "payback", "liya", "liye", "diya", "diye", "lena", "dena",
        "borrowed", "borrow", "loan", "loans", "loaning"
    )

    val priceCueWords: Set<String> = setOf(
        "for", "of", "cost", "worth", "total", "price", "spent", "spend",
        "paid", "pay", "bill", "billed", "charged", "loaned", "lent", "loan",
        "borrowed", "borrow", "owe", "owed", "took",
        "got", "received", "allowance", "salary", "income"
    )

    val nonPriceUnitWords: Set<String> = setOf(
        "kg", "kgs", "g", "gm", "gram", "grams", "mg",
        "l", "ltr", "ltrs", "liter", "liters", "litre", "litres", "ml",
        "km", "kms", "m", "cm", "ft", "oz", "lb", "lbs", "gb", "mb",
        "am", "pm", "hr", "hrs", "hour", "hours", "min", "mins", "minute", "minutes",
        "sec", "day", "days", "week", "weeks", "month", "months",
        "x", "pc", "pcs", "piece", "pieces", "pack", "packs", "box", "boxes",
        "bottle", "bottles", "cup", "cups", "plate", "plates", "slice", "slices",
        "ticket", "tickets", "pair", "pairs", "dozen", "item", "items",
        "people", "persons", "friends"
    )

    val ordinalSuffixes: Set<String> = setOf("st", "nd", "rd", "th")

    /**
     * 10 default category templates with 17–19 resembling trigger words each.
     * Users pick the categories they need during first-launch onboarding.
     */
    val defaultCategoryTemplates: List<CategoryTemplateSeed> = listOf(
        CategoryTemplateSeed(
            name = "University",
            selectedByDefault = true,
            colorHex = "#6F4E37",
            keywords = listOf(
                "uni", "university", "college", "campus", "tuition", "semester",
                "course", "lecture", "lab", "books", "textbook", "notes",
                "photocopy", "printing", "assignment", "exam", "hostel", "canteen",
                "جامعہ"
            )
        ),
        CategoryTemplateSeed(
            name = "Travelling",
            selectedByDefault = true,
            colorHex = "#4A6670",
            keywords = listOf(
                "petrol", "fuel", "gas", "diesel", "cng", "uber", "careem",
                "indrive", "yango", "rickshaw", "taxi", "cab", "bus", "metro",
                "train", "flight", "ticket", "toll", "parking"
            )
        ),
        CategoryTemplateSeed(
            name = "Food & Dining",
            selectedByDefault = true,
            colorHex = "#9A6B4C",
            keywords = listOf(
                "food", "lunch", "dinner", "breakfast", "brunch", "meal",
                "snack", "snacks", "chai", "tea", "coffee", "cafe", "burger",
                "pizza", "biryani", "shawarma", "restaurant", "takeaway", "khana"
            )
        ),
        CategoryTemplateSeed(
            name = "Groceries",
            selectedByDefault = true,
            colorHex = "#5D6E5E",
            keywords = listOf(
                "grocery", "groceries", "mart", "supermarket", "imtiaz", "carrefour",
                "alfatah", "milk", "bread", "eggs", "fruit", "fruits", "veggies",
                "vegetables", "sabzi", "chicken", "meat", "ration", "pantry"
            )
        ),
        CategoryTemplateSeed(
            name = "Sports",
            selectedByDefault = true,
            colorHex = "#3B2314",
            keywords = listOf(
                "sports", "sport", "football", "futsal", "cricket", "badminton",
                "tennis", "basketball", "gym", "fitness", "workout", "turf",
                "ground", "court", "match", "tournament", "jersey", "swim",
                "khel"
            )
        ),
        CategoryTemplateSeed(
            name = "Work & Office",
            selectedByDefault = false,
            colorHex = "#7A6A4F",
            keywords = listOf(
                "job", "office", "work", "workplace", "client", "meeting",
                "stationery", "supplies", "desk", "laptop", "charger", "software",
                "subscription", "coworking", "badge", "uniform", "printing",
                "commute"
            )
        ),
        CategoryTemplateSeed(
            name = "Home & Bills",
            selectedByDefault = false,
            colorHex = "#5E5468",
            keywords = listOf(
                "home", "house", "rent", "utility", "utilities", "electricity",
                "wapda", "water", "internet", "wifi", "broadband", "phone",
                "mobile", "recharge", "easyload", "package", "maintenance",
                "repair", "ghar"
            )
        ),
        CategoryTemplateSeed(
            name = "Health & Pharmacy",
            selectedByDefault = false,
            colorHex = "#8C4A3E",
            keywords = listOf(
                "health", "medical", "doctor", "clinic", "hospital", "pharmacy",
                "medicine", "meds", "tablet", "checkup", "dentist", "dental",
                "glasses", "labtest", "vitamin", "vitamins", "bandage", "dawa"
            )
        ),
        CategoryTemplateSeed(
            name = "Shopping & Personal",
            selectedByDefault = false,
            colorHex = "#6E5648",
            keywords = listOf(
                "shopping", "clothes", "clothing", "shirt", "shoes", "jacket",
                "jeans", "barber", "haircut", "salon", "grooming", "skincare",
                "perfume", "watch", "bag", "accessory", "daraz", "amazon",
                "kapray"
            )
        ),
        CategoryTemplateSeed(
            name = "Leisure & Outing",
            selectedByDefault = false,
            colorHex = "#4A3222",
            keywords = listOf(
                "leisure", "outing", "hangout", "movie", "cinema", "concert",
                "show", "netflix", "spotify", "gaming", "game", "ps5", "arcade",
                "bowling", "park", "trip", "gift", "party"
            )
        )
    )
}
