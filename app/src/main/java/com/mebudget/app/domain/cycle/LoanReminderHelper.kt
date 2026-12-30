package com.mebudget.app.domain.cycle

import com.mebudget.app.data.local.LoanEntity
import java.time.LocalDate

object LoanReminderHelper {
    fun shouldShowResetDayReminder(
        today: LocalDate,
        cycleResetDay: Int,
        currentCycleKey: String,
        currentCycleStartMillis: Long,
        dismissedCycleKey: String?,
        pendingLoans: List<LoanEntity>
    ): Boolean {
        if (pendingLoans.isEmpty()) return false
        if (dismissedCycleKey == currentCycleKey) return false
        return today.dayOfMonth == cycleResetDay ||
            pendingLoans.any { it.timestamp < currentCycleStartMillis }
    }
}
