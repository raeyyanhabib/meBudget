package com.mebudget.app.domain.cycle

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class BillingCycle(
    val cycleKey: String,   // e.g., "2026-12"
    val startMillis: Long,
    val endMillis: Long     // exclusive
)

/**
 * Computes monthly budget cycles for the default 1st-to-1st or any custom reset day (1..28).
 */
object BillingCycleHelper {
    private val keyFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

    fun currentCycle(
        resetDay: Int,
        now: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): BillingCycle {
        val safeDay = resetDay.coerceIn(1, 28)
        val startDate = if (now.dayOfMonth >= safeDay) {
            now.withDayOfMonth(safeDay)
        } else {
            now.minusMonths(1).withDayOfMonth(safeDay)
        }
        val endDate = startDate.plusMonths(1)
        return BillingCycle(
            cycleKey = startDate.format(keyFormatter),
            startMillis = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli(),
            endMillis = endDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        )
    }

    /** Returns the current cycle followed by previous cycles (most recent first). */
    fun recentCycles(
        resetDay: Int,
        count: Int = 3,
        now: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<BillingCycle> {
        val safeDay = resetDay.coerceIn(1, 28)
        val baseStart = if (now.dayOfMonth >= safeDay) {
            now.withDayOfMonth(safeDay)
        } else {
            now.minusMonths(1).withDayOfMonth(safeDay)
        }
        return (0 until count.coerceAtLeast(1)).map { offset ->
            val start = baseStart.minusMonths(offset.toLong())
            val end = start.plusMonths(1)
            BillingCycle(
                cycleKey = start.format(keyFormatter),
                startMillis = start.atStartOfDay(zoneId).toInstant().toEpochMilli(),
                endMillis = end.atStartOfDay(zoneId).toInstant().toEpochMilli()
            )
        }
    }

    /**
     * Triggers the mid-month onboarding question once the calendar rolls over to the 1st
     * if the user originally started mid-month.
     */
    fun shouldPromptMidMonthCycle(
        firstLaunchDay: Int,
        now: LocalDate = LocalDate.now()
    ): Boolean = firstLaunchDay != 1 && now.dayOfMonth == 1
}
