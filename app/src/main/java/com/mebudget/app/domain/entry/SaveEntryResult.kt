package com.mebudget.app.domain.entry

import com.mebudget.app.data.local.LoanEntity
import com.mebudget.app.data.local.TransactionEntity

/**
 * Outcome returned by [SaveEntryUseCase.execute] for both the main app and widget receiver.
 */
sealed interface SaveEntryResult {
    sealed interface Saved : SaveEntryResult {
        data class Transaction(val entity: TransactionEntity) : Saved
        data class Loan(val entity: LoanEntity) : Saved
    }

    data object NoAmount : SaveEntryResult
    data class Failed(val cause: Throwable) : SaveEntryResult
}
