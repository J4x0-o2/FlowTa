package com.j4x.flowta.feature.debts.presentation

import java.time.Instant
import java.time.ZoneId

data class NewDebtState(
    val name: String = "",
    val creditor: String = "",
    val amountText: String = "",
    /** Parsed [amountText]; null when it is not a valid amount. */
    val amount: Double? = null,
    /** Local-midnight millis of the optional deadline. */
    val deadlineMillis: Long? = null,
    val reminderEnabled: Boolean = false,
    val reminder: ReminderForm = ReminderForm(),
    val isSaving: Boolean = false
) {
    fun canSave(zone: ZoneId, now: Instant): Boolean =
        !isSaving &&
            name.isNotBlank() &&
            creditor.isNotBlank() &&
            (amount ?: 0.0) > 0.0 &&
            (!reminderEnabled || reminder.isValid(zone, now))
}

sealed interface NewDebtIntent {
    data class NameChanged(val value: String) : NewDebtIntent
    data class CreditorChanged(val value: String) : NewDebtIntent

    /** [value] is [text] parsed with the active currency, null when invalid. */
    data class AmountChanged(val text: String, val value: Double?) : NewDebtIntent
    data class DeadlineChanged(val millis: Long?) : NewDebtIntent
    data class ReminderToggled(val enabled: Boolean) : NewDebtIntent
    data class ReminderChanged(val form: ReminderForm) : NewDebtIntent

    /** [notificationsBlocked]: POST_NOTIFICATIONS was denied when a reminder is being saved. */
    data class Save(val notificationsBlocked: Boolean) : NewDebtIntent
}

sealed interface NewDebtEffect {
    data class Saved(val remindersBlocked: Boolean) : NewDebtEffect
    data class ShowError(val message: String) : NewDebtEffect
}
