package com.j4x.flowta.feature.debts.domain.model

/** Domain failures of registering a debt payment; carried inside `Result.failure`. */
sealed class DebtPaymentError(message: String) : Exception(message) {
    /** Amount is not a positive, finite number. */
    object InvalidAmount : DebtPaymentError("Amount must be greater than zero")

    object DebtNotFound : DebtPaymentError("Debt not found")

    object DebtAlreadyPaidOff : DebtPaymentError("Debt is already paid off")

    object AccountNotFound : DebtPaymentError("Account not found")

    /** Amount is above what is still owed; [remaining] is the current debt balance. */
    class ExceedsBalance(val remaining: Double) : DebtPaymentError("Amount exceeds the remaining balance")
}
