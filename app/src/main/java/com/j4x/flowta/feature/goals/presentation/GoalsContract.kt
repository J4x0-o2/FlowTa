package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import com.j4x.flowta.feature.goals.domain.model.monthlySuggestion
import java.time.LocalDate
import java.time.ZoneId

/** Feeds both the Profile summary card and the goals list. */
data class GoalsState(
    val isLoading: Boolean = true,
    val goals: List<Goal> = emptyList(),
    val summary: GoalsSummary = GoalsSummary(0.0, 0.0, 0.0, 0)
)

data class GoalFormState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val name: String = "",
    val amountText: String = "",
    /** Parsed [amountText]; null when it is not a valid amount. */
    val amount: Double? = null,
    /** Local-midnight millis of the optional deadline. */
    val deadlineMillis: Long? = null,
    /** What an edited goal already holds; it does not need to be saved again. */
    val savedAmount: Double = 0.0,
    val isSaving: Boolean = false
) {
    val canSave: Boolean get() = !isSaving && !isLoading && name.isNotBlank() && (amount ?: 0.0) > 0.0

    fun suggestion(today: LocalDate, zone: ZoneId): MonthlySuggestion? =
        monthlySuggestion(((amount ?: 0.0) - savedAmount).coerceAtLeast(0.0), deadlineMillis, today, zone)
}

sealed interface GoalFormIntent {
    data class NameChanged(val value: String) : GoalFormIntent

    /** [value] is [text] parsed with the active currency, null when invalid. */
    data class AmountChanged(val text: String, val value: Double?) : GoalFormIntent
    data class DeadlineChanged(val millis: Long?) : GoalFormIntent
    data object Save : GoalFormIntent
}

sealed interface GoalFormEffect {
    data class Saved(val goalId: String) : GoalFormEffect
    data class ShowError(val message: String) : GoalFormEffect
}

data class GoalDetailState(
    val isLoading: Boolean = true,
    /** Null once loaded means the goal does not exist (e.g. deleted). */
    val goal: Goal? = null,
    val movements: List<GoalMovement> = emptyList(),
    val accounts: List<Account> = emptyList(),
    /** True from the delete request on, so a vanished goal reads as "deleted here". */
    val isDeleting: Boolean = false
)

sealed interface GoalDetailIntent {
    data class Contribute(val accountId: String, val amount: Double, val note: String?) : GoalDetailIntent
    data class Withdraw(val accountId: String, val amount: Double, val note: String?) : GoalDetailIntent

    /** [refundAccountId] receives what the goal holds; required when it holds money. */
    data class Delete(val refundAccountId: String?) : GoalDetailIntent
}

sealed interface GoalDetailEffect {
    data class MoveSaved(val withdrawal: Boolean) : GoalDetailEffect
    data object Deleted : GoalDetailEffect
    data class ShowError(val message: String) : GoalDetailEffect
}
