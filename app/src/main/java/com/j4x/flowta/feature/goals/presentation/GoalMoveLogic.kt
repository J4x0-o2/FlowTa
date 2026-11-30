package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.debts.presentation.percentPaid
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion

enum class GoalMoveKind { CONTRIBUTE, WITHDRAW }

/** Same rules the repository enforces, so the sheet's button is disabled instead of failing. */
fun canMove(kind: GoalMoveKind, goal: Goal, account: Account?, amount: Double?): Boolean {
    if (amount == null || amount <= 0.0 || account == null) return false
    return when (kind) {
        GoalMoveKind.CONTRIBUTE -> amount <= account.balance + 1e-9
        GoalMoveKind.WITHDRAW -> amount <= goal.currentAmount + 1e-9
    }
}

data class MovePreview(val saved: Double, val percent: Int)

/** What the goal holds after the move; negative amounts count as zero. */
fun movePreview(kind: GoalMoveKind, goal: Goal, amount: Double): MovePreview {
    val delta = amount.coerceAtLeast(0.0)
    val saved = when (kind) {
        GoalMoveKind.CONTRIBUTE -> goal.currentAmount + delta
        GoalMoveKind.WITHDRAW -> (goal.currentAmount - delta).coerceAtLeast(0.0)
    }
    return MovePreview(saved, percentPaid(saved, goal.targetAmount))
}

/** Quick amount button: "[label] · $[amount]". */
data class MoveChip(val label: String, val amount: Double)

fun moveChips(kind: GoalMoveKind, goal: Goal, suggestion: MonthlySuggestion?): List<MoveChip> = when (kind) {
    GoalMoveKind.CONTRIBUTE -> listOfNotNull(
        suggestion?.let { MoveChip("Sugerido", suggestedAmount(it)) },
        if (goal.remaining > 0.0) MoveChip("Completar", goal.remaining) else null
    )
    GoalMoveKind.WITHDRAW -> if (goal.currentAmount > 0.0) listOf(MoveChip("Todo", goal.currentAmount)) else emptyList()
}
