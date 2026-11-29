package com.j4x.flowta.feature.debts.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.debts.data.repository.DebtRepositoryImpl
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DebtRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: FlowTaDatabase
    private lateinit var repository: DebtRepositoryImpl

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { FlowTaDatabase.Schema.create(it) }
        db = FlowTaDatabase(driver)
        repository = DebtRepositoryImpl(db.debtQueries, db.debtPaymentQueries)
        db.accountQueries.insert("a", "Cash", "CASH", 100.0, null, null, 1)
    }

    @After
    fun tearDown() = driver.close()

    @Test
    fun create_startsWithBalanceEqualToTotal_andIsObservable() = runTest {
        repository.create("Car", "Bank", 500.0, 99L, null).getOrThrow()

        val debt = repository.observeAll().first().single()
        assertEquals("Car", debt.name)
        assertEquals(500.0, debt.balance, 0.0)
        assertEquals(500.0, debt.totalAmount, 0.0)
        assertEquals(99L, debt.deadline)
        assertNull(debt.reminder)
        assertNull(debt.paidOffAt)
    }

    @Test
    fun create_roundTripsEveryReminderKind() = runTest {
        repository.create("o", "x", 1.0, null, DebtReminder.Once(1_000L, 480)).getOrThrow()
        repository.create("w", "x", 1.0, null, DebtReminder.Weekly(3, 540)).getOrThrow()
        repository.create("m", "x", 1.0, null, DebtReminder.Monthly(31, 600)).getOrThrow()

        val byName = repository.observeAll().first().associateBy { it.name }
        assertEquals(DebtReminder.Once(1_000L, 480), byName.getValue("o").reminder)
        assertEquals(DebtReminder.Weekly(3, 540), byName.getValue("w").reminder)
        assertEquals(DebtReminder.Monthly(31, 600), byName.getValue("m").reminder)
    }

    @Test
    fun observeById_emitsNullForUnknownDebt() = runTest {
        assertNull(repository.observeById("missing").first())
    }

    @Test
    fun observePayments_mapsRowsWithAccountName() = runTest {
        repository.create("Car", "Bank", 500.0, null, null).getOrThrow()
        val id = repository.observeAll().first().single().id
        db.debtPaymentQueries.insert("p", id, "a", "tx", 50.0, "first", 10)

        val payment = repository.observePayments(id).first().single()
        assertEquals("Cash", payment.fromAccountName)
        assertEquals(50.0, payment.amount, 0.0)
        assertEquals("tx", payment.transactionId)
        assertEquals("first", payment.note)
    }

    @Test
    fun delete_removesDebtAndItsPayments() = runTest {
        repository.create("Car", "Bank", 500.0, null, null).getOrThrow()
        val id = repository.observeAll().first().single().id
        db.debtPaymentQueries.insert("p", id, "a", null, 50.0, null, 10)

        repository.delete(id).getOrThrow()

        assertTrue(repository.observeAll().first().isEmpty())
        assertTrue(repository.observePayments(id).first().isEmpty())
    }
}
