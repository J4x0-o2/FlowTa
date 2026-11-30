package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.debts.presentation.deadlineDetailLabel
import com.j4x.flowta.feature.debts.presentation.formatDate
import com.j4x.flowta.feature.debts.presentation.percentPaid
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import com.j4x.flowta.feature.goals.domain.model.monthlySuggestion
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.ceil

/** Monthly amount as shown to the user: rounded up to the hundred (to the unit below 1,000). */
fun suggestedAmount(s: MonthlySuggestion): Double =
    if (s.perMonth >= 1000.0) ceil(s.perMonth / 100.0) * 100.0 else ceil(s.perMonth)

fun goalPercent(goal: Goal): Int = percentPaid(goal.currentAmount, goal.targetAmount)

/** Right-hand text of a goal card: "jun 2027 · $150,000/mes", "Sin fecha límite" or "¡Meta lograda!". */
fun goalWhenLabel(goal: Goal, today: LocalDate, zone: ZoneId, money: (Double) -> String): String {
    if (goal.isReached) return "¡Meta lograda!"
    val deadline = goal.deadline ?: return "Sin fecha límite"
    val monthYear = formatDate(deadline, zone).substringAfter(' ')
    val suggestion = goal.monthlySuggestion(today, zone) ?: return monthYear
    return "$monthYear · ${money(suggestedAmount(suggestion))}/mes"
}

/** Detail row value, e.g. "30 jun 2027 · faltan 7 meses"; the countdown goes away once reached. */
fun goalDeadlineLabel(goal: Goal, today: LocalDate, zone: ZoneId): String =
    deadlineDetailLabel(checkNotNull(goal.deadline), today, zone, isPaidOff = goal.isReached)

fun formHint(s: MonthlySuggestion, money: (Double) -> String): String =
    "Para llegar a tiempo, guarda unos ${money(suggestedAmount(s))} al mes durante " +
        (if (s.months == 1) "1 mes" else "${s.months} meses") + "."

fun movementDetail(m: GoalMovement): String {
    val where = if (m.isWithdrawal) "a ${m.accountName}" else "desde ${m.accountName}"
    val note = m.note?.trim().orEmpty()
    return if (note.isEmpty()) where else "$where · $note"
}

fun movementAmount(m: GoalMovement, money: (Double) -> String): String =
    (if (m.isWithdrawal) "-" else "+") + money(kotlin.math.abs(m.amount))

fun movementsCount(n: Int): String = when (n) {
    0 -> "sin movimientos"
    1 -> "1 movimiento"
    else -> "$n movimientos"
}
