package com.j4x.flowta.feature.debts.presentation

import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.core.presentation.format.parseAmount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtPaymentLogicTest {

    private val debt = Debt("d", "Moto", "Banco", 4000.0, 2800.0, null, null, null, 1)

    private fun payment(id: String, amount: Double, at: Long) = DebtPayment(id, amount, null, null, at, "Cash")

    @Test
    fun preview_showsRemainingAndPercentAfterThePayment() {
        val p = paymentPreview(debt, 300.0)
        assertEquals(2500.0, p.remaining, 0.0)
        assertEquals(37, p.percentPaid)
    }

    @Test
    fun preview_clampsAtZeroAndCompletes() {
        val p = paymentPreview(debt, 5000.0)
        assertEquals(0.0, p.remaining, 0.0)
        assertEquals(100, p.percentPaid)
    }

    @Test
    fun preview_ignoresNegativeAmounts() {
        val p = paymentPreview(debt, -10.0)
        assertEquals(2800.0, p.remaining, 0.0)
        assertEquals(30, p.percentPaid)
    }

    @Test
    fun canRegister_needsPositiveAmountWithinBalanceAndAnAccount() {
        assertTrue(canRegisterPayment(debt, 300.0, "acc"))
        assertTrue(canRegisterPayment(debt, 2800.0, "acc"))
        assertFalse(canRegisterPayment(debt, 2800.01, "acc"))
        assertFalse(canRegisterPayment(debt, 0.0, "acc"))
        assertFalse(canRegisterPayment(debt, null, "acc"))
        assertFalse(canRegisterPayment(debt, 300.0, null))
    }

    @Test
    fun lastPaymentChip_isTheMostRecentPaymentCappedByTheBalance() {
        val payments = listOf(payment("a", 100.0, 5), payment("b", 300.0, 9), payment("c", 200.0, 7))
        assertEquals(300.0, lastPaymentChip(payments, debt)!!, 0.0)
        assertEquals(2800.0, lastPaymentChip(listOf(payment("a", 9000.0, 1)), debt)!!, 0.0)
        assertNull(lastPaymentChip(emptyList(), debt))
    }

    @Test
    fun amountInputText_isParseableByTheAmountInput() {
        assertEquals("2800000", amountInputText(2800000.0, CurrencyCode.COP))
        assertEquals("12.50", amountInputText(12.5, CurrencyCode.USD))
        assertEquals(12.5, parseAmount(amountInputText(12.5, CurrencyCode.EUR), CurrencyCode.EUR)!!, 0.0)
        assertEquals(2800000.0, parseAmount(amountInputText(2800000.0, CurrencyCode.COP), CurrencyCode.COP)!!, 0.0)
    }
}
