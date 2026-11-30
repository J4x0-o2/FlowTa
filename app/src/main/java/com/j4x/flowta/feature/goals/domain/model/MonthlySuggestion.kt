package com.j4x.flowta.feature.goals.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** What to save every month to reach a goal on time: [perMonth] over [months] whole calendar months. */
data class MonthlySuggestion(val months: Int, val perMonth: Double)

/**
 * Months = whole calendar months from [today] to the deadline, at least 1 (a deadline in the past counts as 1).
 * Null when there is no deadline or nothing is left to save.
 */
fun monthlySuggestion(remaining: Double, deadlineMillis: Long?, today: LocalDate, zone: ZoneId): MonthlySuggestion? {
    if (deadlineMillis == null || remaining <= 0.0) return null
    val deadline = Instant.ofEpochMilli(deadlineMillis).atZone(zone).toLocalDate()
    val months = ChronoUnit.MONTHS.between(today, deadline).toInt().coerceAtLeast(1)
    return MonthlySuggestion(months, remaining / months)
}

fun Goal.monthlySuggestion(today: LocalDate, zone: ZoneId): MonthlySuggestion? =
    monthlySuggestion(remaining, deadline, today, zone)
