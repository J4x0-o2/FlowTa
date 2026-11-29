package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtListItem
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DebtsSummaryTest {

    private val zone = ZoneId.of("America/Bogota")
    private val now = Instant.parse("2026-11-28T15:00:00Z") // sat 28 nov 10:00 local

    private fun millis(y: Int, m: Int, d: Int) = LocalDate.of(y, m, d).atStartOfDay(zone).toInstant().toEpochMilli()

    private fun debt(
        id: String,
        total: Double,
        balance: Double,
        deadline: Long? = null,
        reminder: DebtReminder? = null,
        paidOffAt: Long? = null
    ) = Debt(id, "Debt $id", "c", total, balance, deadline, reminder, paidOffAt, 1)

    @Test
    fun summarize_sumsOnlyPendingDebts() {
        val items = listOf(
            DebtListItem(debt("a", 4000.0, 2800.0), 4),
            DebtListItem(debt("b", 1500.0, 1200.0), 1),
            DebtListItem(debt("c", 500.0, 350.0), 2),
            DebtListItem(debt("d", 999.0, 0.0, paidOffAt = 5), 3)
        )

        val s = summarize(items)

        assertEquals(4350.0, s.owed, 0.0)
        assertEquals(1650.0, s.paid, 0.0)
        assertEquals(6000.0, s.total, 0.0)
        assertEquals(3, s.pendingCount)
        assertEquals(27, s.percentPaid)
        assertEquals(0.275f, s.progress, 0.0001f)
    }

    @Test
    fun summarize_emptyIsZero() {
        val s = summarize(emptyList())
        assertEquals(0.0, s.owed, 0.0)
        assertEquals(0, s.pendingCount)
        assertEquals(0, s.percentPaid)
        assertEquals(0f, s.progress, 0f)
    }

    @Test
    fun nextPayment_picksTheNearestReminderOrDeadlineAmongPendingDebts() {
        val monthly = debt("m", 100.0, 100.0, reminder = DebtReminder.Monthly(10, 540)) // 10 dec
        val deadlineSooner = debt("d", 100.0, 100.0, deadline = millis(2026, 12, 5)) // 5 dec
        val paidOff = debt("p", 100.0, 0.0, reminder = DebtReminder.Weekly(7, 540), paidOffAt = 1)

        val next = nextPayment(listOf(monthly, deadlineSooner, paidOff), zone, now)

        assertEquals("Debt d", next?.debtName)
        assertEquals(millis(2026, 12, 5), next?.atMillis)
    }

    @Test
    fun nextPayment_reminderBeatsALaterDeadline() {
        val weekly = debt("w", 100.0, 100.0, deadline = millis(2027, 1, 1), reminder = DebtReminder.Weekly(1, 540))

        val next = nextPayment(listOf(weekly), zone, now)

        assertEquals("Debt w", next?.debtName)
        // next Monday 30 nov 9:00 local
        assertEquals(LocalDate.of(2026, 11, 30).atTime(9, 0).atZone(zone).toInstant().toEpochMilli(), next?.atMillis)
    }

    @Test
    fun nextPayment_deadlineTodayCountsButPastDeadlinesDoNot() {
        val today = debt("t", 100.0, 100.0, deadline = millis(2026, 11, 28))
        val past = debt("p", 100.0, 100.0, deadline = millis(2026, 11, 20))

        assertEquals("Debt t", nextPayment(listOf(past, today), zone, now)?.debtName)
        assertNull(nextPayment(listOf(past), zone, now))
    }

    @Test
    fun nextPayment_noneWhenNothingScheduled() {
        assertNull(nextPayment(listOf(debt("a", 10.0, 10.0)), zone, now))
        assertNull(nextPayment(emptyList(), zone, now))
    }
}
