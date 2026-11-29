package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.debts.domain.model.DebtDetail
import com.j4x.flowta.feature.debts.domain.model.DebtReminder

data class DebtDetailState(
    val isLoading: Boolean = true,
    /** Null once loaded means the debt does not exist (e.g. deleted). */
    val detail: DebtDetail? = null,
    val accounts: List<Account> = emptyList(),
    /** True from the delete request on, so a vanished debt reads as "deleted here", not "gone elsewhere". */
    val isDeleting: Boolean = false
)

sealed interface DebtDetailIntent {
    data class AddPayment(val accountId: String, val amount: Double, val note: String?) : DebtDetailIntent
    data object Delete : DebtDetailIntent

    /** [reminder] null turns it off; [notificationsBlocked] is the POST_NOTIFICATIONS result. */
    data class UpdateReminder(val reminder: DebtReminder?, val notificationsBlocked: Boolean) : DebtDetailIntent
}

sealed interface DebtDetailEffect {
    data object PaymentRegistered : DebtDetailEffect
    data class PaymentFailed(val error: Throwable) : DebtDetailEffect
    data object Deleted : DebtDetailEffect
    data class ReminderSaved(val remindersBlocked: Boolean) : DebtDetailEffect
    data class ShowMessage(val message: String) : DebtDetailEffect
}
