package com.mebudget.app.domain.entry

import com.mebudget.app.data.local.LoanDirection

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
