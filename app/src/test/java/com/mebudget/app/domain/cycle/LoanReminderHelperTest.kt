package com.mebudget.app.domain.cycle

import com.mebudget.app.data.local.LoanDirection
import com.mebudget.app.data.local.LoanEntity
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LoanReminderHelperTest {

    private fun loan(timestamp: Long, direction: String = LoanDirection.GIVEN) = LoanEntity(
        id = 1,
        personName = "Ali",
        amount = 1000.0,
        currencyCode = "PKR",
        note = "test",
        timestamp = timestamp,
        isReturned = false,
        returnedAt = null,
        direction = direction
    )

    @Test
    fun hidesWhenNoPendingLoans() {
        assertFalse(
            LoanReminderHelper.shouldShowResetDayReminder(
                today = LocalDate.of(2026, 12, 1),
                cycleResetDay = 1,
                currentCycleKey = "2026-12",
                currentCycleStartMillis = 1_000L,
                dismissedCycleKey = null,
                pendingLoans = emptyList()
            )
        )
    }

    @Test
    fun hidesWhenDismissedForCurrentCycle() {
        assertFalse(
            LoanReminderHelper.shouldShowResetDayReminder(
                today = LocalDate.of(2026, 12, 1),
                cycleResetDay = 1,
                currentCycleKey = "2026-12",
                currentCycleStartMillis = 1_000L,
                dismissedCycleKey = "2026-12",
                pendingLoans = listOf(loan(timestamp = 500L))
            )
        )
    }

    @Test
    fun showsOnResetDayEvenForCurrentCycleLoan() {
        assertTrue(
            LoanReminderHelper.shouldShowResetDayReminder(
                today = LocalDate.of(2026, 12, 5),
                cycleResetDay = 5,
                currentCycleKey = "2026-12",
                currentCycleStartMillis = 1_000L,
                dismissedCycleKey = "2026-11",
                pendingLoans = listOf(loan(timestamp = 2_000L))
            )
        )
    }

    @Test
    fun showsAfterResetDayIfLoanCarriedOverFromPreviousCycle() {
        assertTrue(
            LoanReminderHelper.shouldShowResetDayReminder(
                today = LocalDate.of(2026, 12, 12),
                cycleResetDay = 1,
                currentCycleKey = "2026-12",
                currentCycleStartMillis = 1_000L,
                dismissedCycleKey = null,
                pendingLoans = listOf(loan(timestamp = 500L, direction = LoanDirection.TAKEN))
            )
        )
    }

    @Test
    fun hidesMidCycleWhenOnlyFreshLoansExist() {
        assertFalse(
            LoanReminderHelper.shouldShowResetDayReminder(
                today = LocalDate.of(2026, 12, 12),
                cycleResetDay = 1,
                currentCycleKey = "2026-12",
                currentCycleStartMillis = 1_000L,
                dismissedCycleKey = null,
                pendingLoans = listOf(loan(timestamp = 2_000L))
            )
        )
    }
}
