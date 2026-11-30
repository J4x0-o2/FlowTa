package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalsTextTest {

    private val zone = ZoneId.of("America/Bogota")
    private val today = LocalDate.of(2026, 11, 30)
    private val money: (Double) -> String = { "$" + it.toLong() }

    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()
    private fun goal(saved: Double, target: Double = 1_500_000.0, deadline: Long? = null) =
        Goal("g", "Viaje", target, saved, deadline, 1)

    @Test
    fun suggestedAmountRoundsUpToTheHundred() {
        assertEquals(128_600.0, suggestedAmount(MonthlySuggestion(7, 900_000.0 / 7)), 0.0)
        assertEquals(214_300.0, suggestedAmount(MonthlySuggestion(7, 1_500_000.0 / 7)), 0.0)
        assertEquals(150_000.0, suggestedAmount(MonthlySuggestion(6, 150_000.0)), 0.0)
    }

    @Test
    fun suggestedAmountKeepsSmallValuesWhole() {
        assertEquals(215.0, suggestedAmount(MonthlySuggestion(7, 1500.0 / 7)), 0.0)
    }

    @Test
    fun whenLabelWithDeadlineShowsMonthYearAndMonthlyAmount() {
        val g = goal(600_000.0, deadline = millis(LocalDate.of(2027, 6, 30)))
        // remaining 900,000 over 7 months = 128,571 -> 128,600
        assertEquals("jun 2027 · $128600/mes", goalWhenLabel(g, today, zone, money))
    }

    @Test
    fun whenLabelWithoutDeadline() {
        assertEquals("Sin fecha límite", goalWhenLabel(goal(200_000.0), today, zone, money))
    }

    @Test
    fun whenLabelWhenReached() {
        val g = goal(1_500_000.0, deadline = millis(LocalDate.of(2027, 6, 30)))
        assertEquals("¡Meta lograda!", goalWhenLabel(g, today, zone, money))
    }

    @Test
    fun percentRoundsDownSoNearlyThereNeverReads100() {
        assertEquals(40, goalPercent(goal(600_000.0)))
        assertEquals(99, goalPercent(goal(1_499_999.0)))
        assertEquals(100, goalPercent(goal(1_500_000.0)))
    }

    @Test
    fun formHintNamesTheMonthlyAmountAndMonths() {
        assertEquals(
            "Para llegar a tiempo, guarda unos $214300 al mes durante 7 meses.",
            formHint(MonthlySuggestion(7, 1_500_000.0 / 7), money)
        )
        assertEquals(
            "Para llegar a tiempo, guarda unos $500000 al mes durante 1 mes.",
            formHint(MonthlySuggestion(1, 500_000.0), money)
        )
    }

    private fun move(amount: Double, account: String, note: String?) =
        GoalMovement("m", "g", "Viaje", "a", account, amount, note, 1)

    @Test
    fun movementDetailSaysWhereTheMoneyCameFromOrWent() {
        assertEquals("desde Nequi", movementDetail(move(300_000.0, "Nequi", null)))
        assertEquals("a Efectivo · cambio de planes", movementDetail(move(-100_000.0, "Efectivo", "cambio de planes")))
        assertEquals("desde Nequi", movementDetail(move(300_000.0, "Nequi", "  ")))
    }

    @Test
    fun movementAmountIsSigned() {
        assertEquals("+$300000", movementAmount(move(300_000.0, "Nequi", null), money))
        assertEquals("-$100000", movementAmount(move(-100_000.0, "Efectivo", null), money))
    }

    @Test
    fun movementsCountReadsInSpanish() {
        assertEquals("sin movimientos", movementsCount(0))
        assertEquals("1 movimiento", movementsCount(1))
        assertEquals("3 movimientos", movementsCount(3))
    }

    @Test
    fun deadlineRowCarriesTheCountdownUntilTheGoalIsReached() {
        val deadline = millis(LocalDate.of(2027, 6, 30))
        assertEquals("30 jun 2027 · faltan 7 meses", goalDeadlineLabel(goal(0.0, deadline = deadline), today, zone))
        assertEquals("30 jun 2027", goalDeadlineLabel(goal(1_500_000.0, deadline = deadline), today, zone))
    }
}
