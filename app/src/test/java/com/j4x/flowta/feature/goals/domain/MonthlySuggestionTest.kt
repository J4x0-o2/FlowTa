package com.j4x.flowta.feature.goals.domain

import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import com.j4x.flowta.feature.goals.domain.model.monthlySuggestion
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MonthlySuggestionTest {

    private val zone = ZoneId.of("America/Bogota")
    private val today = LocalDate.of(2026, 11, 30)

    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun spreadsWhatIsLeftOverTheWholeMonthsUntilTheDeadline() {
        val s = monthlySuggestion(900_000.0, millis(LocalDate.of(2027, 6, 30)), today, zone)

        assertEquals(MonthlySuggestion(months = 7, perMonth = 900_000.0 / 7), s)
    }

    @Test
    fun noDeadlineMeansNoSuggestion() {
        assertNull(monthlySuggestion(900_000.0, null, today, zone))
    }

    @Test
    fun nothingLeftMeansNoSuggestion() {
        assertNull(monthlySuggestion(0.0, millis(LocalDate.of(2027, 6, 30)), today, zone))
    }

    @Test
    fun aDeadlineInThePastCountsAsOneMonth() {
        val s = monthlySuggestion(500_000.0, millis(LocalDate.of(2026, 10, 1)), today, zone)

        assertEquals(MonthlySuggestion(1, 500_000.0), s)
    }

    @Test
    fun lessThanAMonthAwayCountsAsOneMonth() {
        val s = monthlySuggestion(500_000.0, millis(LocalDate.of(2026, 12, 15)), today, zone)

        assertEquals(MonthlySuggestion(1, 500_000.0), s)
    }

    @Test
    fun onlyWholeCalendarMonthsAreCounted() {
        // 2026-11-30 -> 2027-01-29 is one whole month and some days.
        val s = monthlySuggestion(300_000.0, millis(LocalDate.of(2027, 1, 29)), today, zone)

        assertEquals(MonthlySuggestion(1, 300_000.0), s)
    }

    @Test
    fun aGoalSuggestsWhatItStillLacks() {
        val goal = Goal("g", "Viaje", 1_500_000.0, 600_000.0, millis(LocalDate.of(2027, 6, 30)), 1)

        assertEquals(MonthlySuggestion(7, 900_000.0 / 7), goal.monthlySuggestion(today, zone))
    }

    @Test
    fun aReachedGoalHasNoSuggestion() {
        val goal = Goal("g", "Viaje", 1_000_000.0, 1_000_000.0, millis(LocalDate.of(2027, 6, 30)), 1)

        assertNull(goal.monthlySuggestion(today, zone))
    }
}
