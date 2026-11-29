package com.j4x.flowta.feature.debts.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DebtTest {

    private fun debt(total: Double, balance: Double, paidOffAt: Long? = null) = Debt(
        id = "d", name = "Loan", creditor = "Bank", totalAmount = total, balance = balance,
        deadline = null, reminder = null, paidOffAt = paidOffAt, createdAt = 1
    )

    @Test
    fun paidAmountAndProgress_followTheBalance() {
        val d = debt(total = 200.0, balance = 150.0)
        assertEquals(50.0, d.paidAmount, 0.0)
        assertEquals(0.25f, d.progress, 0.0001f)
        assertFalse(d.isPaidOff)
    }

    @Test
    fun isPaidOff_followsPaidOffAtOnly() {
        assertTrue(debt(100.0, 0.0, paidOffAt = 5).isPaidOff)
        assertFalse(debt(100.0, 0.0).isPaidOff)
        assertFalse(debt(100.0, 40.0).isPaidOff)
        assertEquals(1f, debt(100.0, 0.0).progress, 0f)
    }

    @Test
    fun progress_isZeroForNonPositiveTotal_andNeverOutsideZeroOne() {
        assertEquals(0f, debt(0.0, 0.0).progress, 0f)
        assertEquals(0f, debt(100.0, 150.0).progress, 0f)
    }
}
