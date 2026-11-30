package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.goals.domain.model.Goal

/** Totals over every goal; [remaining] ignores goals that are already reached. */
data class GoalsSummary(val saved: Double, val target: Double, val remaining: Double, val count: Int) {
    val progress: Float get() = if (target > 0) (saved / target).toFloat().coerceIn(0f, 1f) else 0f
}

fun summarizeGoals(goals: List<Goal>) = GoalsSummary(
    saved = goals.sumOf { it.currentAmount },
    target = goals.sumOf { it.targetAmount },
    remaining = goals.sumOf { it.remaining },
    count = goals.size
)

fun goalsCount(n: Int): String = if (n == 1) "1 meta" else "$n metas"
