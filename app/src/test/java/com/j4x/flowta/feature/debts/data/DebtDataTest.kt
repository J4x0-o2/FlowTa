package com.j4x.flowta.feature.debts.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.database.FlowTaDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DebtDataTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: FlowTaDatabase

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { FlowTaDatabase.Schema.create(it) }
        db = FlowTaDatabase(driver)
        db.accountQueries.insert("a", "Cash", "CASH", 100.0, null, null, 1)
        db.accountQueries.insert("b", "Bank", "BANK", 200.0, null, null, 2)
    }

    @After
    fun tearDown() = driver.close()

    private fun debt(id: String, total: Double, balance: Double, createdAt: Long, paidOffAt: Long? = null) =
        db.debtQueries.insert(id, "Loan $id", "Bank", total, balance, null, null, null, null, null, paidOffAt, createdAt)

    @Test
    fun selectAll_listsPendingFirstNewestFirst_thenPaidOff() {
        debt("old", 100.0, 100.0, 1)
        debt("paid", 100.0, 0.0, 2, paidOffAt = 9)
        debt("new", 100.0, 40.0, 3)

        assertEquals(listOf("new", "old", "paid"), db.debtQueries.selectAll().executeAsList().map { it.id })
    }

    @Test
    fun insert_roundTripsReminderColumns() {
        db.debtQueries.insert("d", "Car", "Bank", 500.0, 500.0, 123L, "MONTHLY", 15L, null, 540L, null, 1)

        val row = db.debtQueries.selectById("d").executeAsOne()
        assertEquals("MONTHLY", row.reminder_frequency)
        assertEquals(15L, row.reminder_day)
        assertNull(row.reminder_date)
        assertEquals(540L, row.reminder_minute_of_day)
        assertEquals(123L, row.deadline)
    }

    @Test
    fun updateBalance_setsBalanceAndPaidOffAt() {
        debt("d", 100.0, 100.0, 1)

        db.debtQueries.updateBalance(0.0, 50L, "d")

        val row = db.debtQueries.selectById("d").executeAsOne()
        assertEquals(0.0, row.balance, 0.0)
        assertEquals(50L, row.paid_off_at)
    }

    @Test
    fun updateReminder_replacesAndClearsReminder() {
        debt("d", 100.0, 100.0, 1)

        db.debtQueries.updateReminder("WEEKLY", 3L, null, 600L, "d")
        assertEquals("WEEKLY", db.debtQueries.selectById("d").executeAsOne().reminder_frequency)

        db.debtQueries.updateReminder(null, null, null, null, "d")
        val row = db.debtQueries.selectById("d").executeAsOne()
        assertNull(row.reminder_frequency)
        assertNull(row.reminder_minute_of_day)
    }

    @Test
    fun selectByDebt_joinsAccountNameNewestFirst() {
        debt("d", 100.0, 40.0, 1)
        db.debtPaymentQueries.insert("p1", "d", "a", "tx1", 20.0, null, 10)
        db.debtPaymentQueries.insert("p2", "d", "b", null, 40.0, "second", 20)

        val rows = db.debtPaymentQueries.selectByDebt("d").executeAsList()

        assertEquals(listOf("p2", "p1"), rows.map { it.id })
        assertEquals(listOf("Bank", "Cash"), rows.map { it.from_account_name })
        assertEquals("tx1", rows[1].transaction_id)
        assertNull(rows[0].transaction_id)
    }

    @Test
    fun deleteByDebt_removesOnlyThatDebtPayments_andDeleteRemovesDebt() {
        debt("d1", 100.0, 80.0, 1)
        debt("d2", 100.0, 80.0, 2)
        db.debtPaymentQueries.insert("p1", "d1", "a", null, 20.0, null, 10)
        db.debtPaymentQueries.insert("p2", "d2", "a", null, 20.0, null, 10)

        db.debtPaymentQueries.deleteByDebt("d1")
        db.debtQueries.delete("d1")

        assertTrue(db.debtPaymentQueries.selectByDebt("d1").executeAsList().isEmpty())
        assertEquals(1, db.debtPaymentQueries.selectByDebt("d2").executeAsList().size)
        assertNull(db.debtQueries.selectById("d1").executeAsOneOrNull())
        assertNotNull(db.debtQueries.selectById("d2").executeAsOneOrNull())
    }

    @Test
    fun restoreAccountPayments_addsAmountsBack_capsAtTotal_andClearsPaidOff() {
        debt("d1", 100.0, 50.0, 1)                       // 50 owed after a 30 (a) + 20 (b) payment
        debt("d2", 100.0, 0.0, 2, paidOffAt = 9)         // fully paid from a
        debt("d3", 100.0, 90.0, 3)                       // untouched by a
        db.debtPaymentQueries.insert("p1", "d1", "a", null, 30.0, null, 1)
        db.debtPaymentQueries.insert("p2", "d1", "b", null, 20.0, null, 1)
        db.debtPaymentQueries.insert("p3", "d2", "a", null, 100.0, null, 1)

        db.debtQueries.restoreAccountPayments("a")

        val rows = db.debtQueries.selectAll().executeAsList().associateBy { it.id }
        assertEquals(80.0, rows.getValue("d1").balance, 0.0)
        assertEquals(100.0, rows.getValue("d2").balance, 0.0)
        assertNull(rows.getValue("d2").paid_off_at)
        assertEquals(90.0, rows.getValue("d3").balance, 0.0)
    }

    @Test
    fun deleteAll_clearsBothTables() {
        debt("d", 100.0, 80.0, 1)
        db.debtPaymentQueries.insert("p", "d", "a", null, 20.0, null, 1)

        db.debtPaymentQueries.deleteAll()
        db.debtQueries.deleteAll()

        assertTrue(db.debtQueries.selectAll().executeAsList().isEmpty())
        assertTrue(db.debtPaymentQueries.selectByDebt("d").executeAsList().isEmpty())
    }
}
