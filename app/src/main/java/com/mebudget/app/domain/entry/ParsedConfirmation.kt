package com.mebudget.app.domain.entry

import com.mebudget.app.data.local.LoanDirection

/**
 * Lightweight parsed preview returned by [SaveEntryUseCase.parseForConfirmation]
 * so the home-screen widget can render its inline tick/cross confirmation bar.
 */
data class ParsedConfirmation(
    val rawInput: String,
    val type: String,
    val amount: Double,
    val currencyCode: String,
    val categoryName: String?,
    val personName: String?,
    val loanDirection: String = LoanDirection.GIVEN,
    val displayText: String
)
