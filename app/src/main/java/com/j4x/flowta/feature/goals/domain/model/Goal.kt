package com.j4x.flowta.feature.goals.domain.model

data class Goal(
    val id: String,
    val name: String,
    val targetAmount: Double,
    val currentAmount: Double,
    val deadline: Long?,
    val createdAt: Long
) {
    val progress: Float get() = if (targetAmount > 0) (currentAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val remaining: Double get() = (targetAmount - currentAmount).coerceAtLeast(0.0)
    val isReached: Boolean get() = targetAmount > 0 && currentAmount >= targetAmount
}

/**
 * Money moved between an account and a goal. [amount] is signed: positive when it was saved into the goal
 * from [accountName], negative when it was withdrawn from the goal back to [accountName].
 */
data class GoalMovement(
    val id: String,
    val goalId: String,
    val goalName: String,
    val accountId: String,
    val accountName: String,
    val amount: Double,
    val note: String?,
    val createdAt: Long
) {
    val isWithdrawal: Boolean get() = amount < 0
}
