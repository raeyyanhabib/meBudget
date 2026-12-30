package com.mebudget.app.ui

import com.mebudget.app.data.prefs.AppThemeMode
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class LanguageOption(val tag: String, val label: String)
data class CurrencyOption(val code: String, val name: String)

object MeBudgetOptions {
    val currencyOptions: List<CurrencyOption> = listOf(
        CurrencyOption("PKR", "Pakistani Rupee"),
        CurrencyOption("USD", "US Dollar"),
        CurrencyOption("EUR", "Euro"),
        CurrencyOption("GBP", "British Pound"),
        CurrencyOption("AED", "UAE Dirham"),
        CurrencyOption("SAR", "Saudi Riyal"),
        CurrencyOption("CAD", "Canadian Dollar"),
        CurrencyOption("AUD", "Australian Dollar"),
        CurrencyOption("INR", "Indian Rupee"),
        CurrencyOption("TRY", "Turkish Lira"),
        CurrencyOption("MYR", "Malaysian Ringgit"),
        CurrencyOption("JPY", "Japanese Yen")
    )

    val currencies: List<String> = currencyOptions.map { it.code }

    val uiLanguages: List<LanguageOption> = listOf(
        LanguageOption("en-US", "English (US)"),
        LanguageOption("en-GB", "English (UK)"),
        LanguageOption("fr", "Français"),
        LanguageOption("de", "Deutsch"),
        LanguageOption("es", "Español"),
        LanguageOption("ar", "العربية (RTL)"),
        LanguageOption("ur", "اردو (RTL)")
    )

    val voiceLanguages: List<LanguageOption> = listOf(
        LanguageOption("en-US", "English (US)"),
        LanguageOption("en-GB", "English (UK)"),
        LanguageOption("en-PK", "English (Pakistan)"),
        LanguageOption("ur-PK", "Urdu (Pakistan)"),
        LanguageOption("fr-FR", "French"),
        LanguageOption("de-DE", "German"),
        LanguageOption("es-ES", "Spanish"),
        LanguageOption("ar-SA", "Arabic")
    )

    val themeModes: List<Pair<String, String>> = listOf(
        AppThemeMode.SYSTEM.name to "System default",
        AppThemeMode.LIGHT.name to "Light (Coffee paper)",
        AppThemeMode.DARK.name to "Dark (Espresso)"
    )

    fun themeShortLabelFor(mode: AppThemeMode): String = when (mode) {
        AppThemeMode.SYSTEM -> "System"
        AppThemeMode.LIGHT -> "Light"
        AppThemeMode.DARK -> "Dark"
    }

    fun languageShortLabelFor(tag: String, options: List<LanguageOption>): String =
        options.firstOrNull { it.tag == tag }
            ?.label
            ?.substringBefore(" (")
            ?: tag
}

object Formatters {
    private class LocaleDateFormatters(locale: Locale) {
        val time: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm a", locale)
        val dateTime: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, h:mm a", locale)
        val dayHeader: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", locale)
        val dayHeaderWithYear: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, yyyy", locale)
        val shortMonth: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM", locale)
    }

    private val dateFormattersByLocale = ConcurrentHashMap<Locale, LocaleDateFormatters>()

    private val wholeNumberFormat: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
    }

    private val decimalNumberFormat: ThreadLocal<NumberFormat> = ThreadLocal.withInitial {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }

    private fun dateFormattersForCurrentLocale(): LocaleDateFormatters {
        val locale = Locale.getDefault()
        return dateFormattersByLocale.getOrPut(locale) { LocaleDateFormatters(locale) }
    }

    fun formatMoney(
        amount: Double,
        currencyCode: String,
        showPlus: Boolean = false
    ): String {
        val hasFraction = kotlin.math.abs(amount % 1.0) > 0.004
        val nf = (if (hasFraction) decimalNumberFormat.get() else wholeNumberFormat.get())
            ?: NumberFormat.getNumberInstance(Locale.US)
        val formattedNumber = nf.format(kotlin.math.abs(amount))
        val prefix = when {
            amount < 0.0 -> "-"
            showPlus -> "+"
            else -> ""
        }
        return "$prefix$currencyCode $formattedNumber"
    }

    fun formatRate(rate: Double): String {
        val nf = decimalNumberFormat.get() ?: NumberFormat.getNumberInstance(Locale.US)
        return nf.format(rate)
    }

    fun formatTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .toLocalTime()
            .format(dateFormattersForCurrentLocale().time)

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis)
            .atZone(zoneId)
            .toLocalDateTime()
            .format(dateFormattersForCurrentLocale().dateTime)

    fun formatDayHeader(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val date = Instant.ofEpochMilli(epochMillis).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        val fmts = dateFormattersForCurrentLocale()
        return when {
            date == today -> "Today"
            date == today.minusDays(1) -> "Yesterday"
            date.year == today.year -> date.format(fmts.dayHeader)
            else -> date.format(fmts.dayHeaderWithYear)
        }
    }

    fun formatCycleShortLabel(cycleKey: String): String = runCatching {
        val parts = cycleKey.split("-")
        val date = LocalDate.of(parts[0].toInt(), parts[1].toInt(), 1)
        date.format(dateFormattersForCurrentLocale().shortMonth)
    }.getOrDefault(cycleKey)

    fun formatOrdinalDay(day: Int): String {
        val suffix = when {
            day in 11..13 -> "th"
            day % 10 == 1 -> "st"
            day % 10 == 2 -> "nd"
            day % 10 == 3 -> "rd"
            else -> "th"
        }
        return "$day$suffix of every month"
    }
}
