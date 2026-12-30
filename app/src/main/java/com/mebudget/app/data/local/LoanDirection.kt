package com.mebudget.app.data.local

/**
 * Allowed direction values stored in `loans.direction` (Room v4).
 * GIVEN = money you lent (to receive back). TAKEN = money you borrowed (to give back).
 */
object LoanDirection {
    const val GIVEN = "GIVEN"
    const val TAKEN = "TAKEN"
}
