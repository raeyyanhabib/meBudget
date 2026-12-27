package com.mebudget.app.domain.cycle

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingCycleHelperTest {

    @Test
    fun recentCycles_defaultFirstOfMonthReturnsThreeDescendingCycles() {
        val now = LocalDate.of(2026, 12, 27)
        val cycles = BillingCycleHelper.recentCycles(resetDay = 1, count = 3, now = now, zoneId = ZoneOffset.UTC)

        assertEquals(listOf("2026-12", "2026-11", "2026-10"), cycles.map { it.cycleKey })
        assertTrue(cycles[0].startMillis < cycles[0].endMillis)
        assertEquals(cycles[1].endMillis, cycles[0].startMillis)
        assertEquals(cycles[2].endMillis, cycles[1].startMillis)
    }

    @Test
    fun recentCycles_customResetDayHandlesBeforeAndAfterBoundary() {
        val beforeReset = BillingCycleHelper.recentCycles(
            resetDay = 15,
            count = 2,
            now = LocalDate.of(2026, 12, 10),
            zoneId = ZoneOffset.UTC
        )
        assertEquals(listOf("2026-11", "2026-10"), beforeReset.map { it.cycleKey })

        val onReset = BillingCycleHelper.recentCycles(
            resetDay = 15,
            count = 2,
            now = LocalDate.of(2026, 12, 15),
            zoneId = ZoneOffset.UTC
        )
        assertEquals(listOf("2026-12", "2026-11"), onReset.map { it.cycleKey })
    }

    @Test
    fun recentCycles_clampsOutOfRangeResetDays() {
        val high = BillingCycleHelper.recentCycles(
            resetDay = 31,
            count = 1,
            now = LocalDate.of(2026, 2, 28),
            zoneId = ZoneOffset.UTC
        )
        assertEquals("2026-02", high.first().cycleKey)

        val low = BillingCycleHelper.recentCycles(
            resetDay = 0,
            count = 1,
            now = LocalDate.of(2026, 2, 1),
            zoneId = ZoneOffset.UTC
        )
        assertEquals("2026-02", low.first().cycleKey)
    }

    @Test
    fun shouldPromptMidMonthCycle_onlyOnFirstWhenStartedMidMonth() {
        assertTrue(BillingCycleHelper.shouldPromptMidMonthCycle(firstLaunchDay = 15, now = LocalDate.of(2027, 1, 1)))
        assertFalse(BillingCycleHelper.shouldPromptMidMonthCycle(firstLaunchDay = 15, now = LocalDate.of(2027, 1, 2)))
        assertFalse(BillingCycleHelper.shouldPromptMidMonthCycle(firstLaunchDay = 1, now = LocalDate.of(2027, 1, 1)))
    }
}
