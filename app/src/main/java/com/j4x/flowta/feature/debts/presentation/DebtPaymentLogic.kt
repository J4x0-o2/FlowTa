package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment

data class PaymentPreview(val remaining: Double, val percentPaid: Int)

/** What the debt looks like after paying [amount] (negative amounts count as zero). */
fun paymentPreview(debt: Debt, amount: Double): PaymentPreview {
    val remaining = (debt.balance - amount.coerceAtLeast(0.0)).coerceAtLeast(0.0)
    return PaymentPreview(remaining, percentPaid(debt.totalAmount - remaining, debt.totalAmount))
}

fun canRegisterPayment(debt: Debt, amount: Double?, accountId: String?): Boolean =
    amount != null && amount > 0.0 && amount <= debt.balance + 1e-9 && accountId != null

/** Amount of the latest payment, capped by what is still owed; null when there is none. */
fun lastPaymentChip(payments: List<DebtPayment>, debt: Debt): Double? =
    payments.maxByOrNull { it.createdAt }?.amount?.coerceAtMost(debt.balance)

/** Raw text to put in an `AmountInput` for [value] (no grouping, "." decimal mark). */
fun amountInputText(value: Double, code: CurrencyCode): String =
    if (code == CurrencyCode.COP) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)
