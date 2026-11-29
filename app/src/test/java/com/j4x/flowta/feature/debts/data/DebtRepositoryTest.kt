package com.j4x.flowta.feature.debts.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.debts.data.repository.DebtRepositoryImpl
import com.j4x.flowta.feature.debts.domain.model.DebtReminder
import com.j4x.flowta.database.AccountQueries
import com.j4x.flowta.database.DebtPaymentQueries
import com.j4x.flowta.feature.debts.domain.model.DebtPaymentError
import io.mockk.every
import io.mockk.spyk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
        repository = newRepository()
        db.accountQueries.insert("a", "Cash", "CASH", 100.0, null, null, 1)
    }

    private fun newRepository(
        payments: DebtPaymentQueries = db.debtPaymentQueries,
        accounts: AccountQueries = db.accountQueries
    ) = DebtRepositoryImpl(db.debtQueries, payments, accounts, db.transactionQueries, db.transactionTypeQueries)

    private fun newDebt(total: Double = 500.0): String = runBlocking {
        repository.create("Car", "Bank", total, null, null).getOrThrow()
        db.debtQueries.selectAll().executeAsList().first().id
    }

    private fun debtRow(id: String) = db.debtQueries.selectById(id).executeAsOne()
    private fun accountBalance() = db.accountQueries.selectById("a").executeAsOne().balance
    private fun deudasTypes() =
        db.transactionTypeQueries.selectByCategory("EXPENSE").executeAsList().filter { it.name == "Deudas" }

    private fun assertNothingWritten(debtId: String, expectedDebtBalance: Double = 500.0) {
        assertEquals(expectedDebtBalance, debtRow(debtId).balance, 0.0)
        assertEquals(100.0, accountBalance(), 0.0)
        assertTrue(db.transactionQueries.selectByAccount("a").executeAsList().isEmpty())
        assertTrue(db.debtPaymentQueries.selectByDebt(debtId).executeAsList().isEmpty())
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

    @Test
    fun addPayment_registersExpenseMovement_lowersBothBalances_andLinksThePayment() = runTest {
        val id = newDebt(500.0)

        repository.addPayment(id, "a", 40.0, "first").getOrThrow()

        assertEquals(460.0, debtRow(id).balance, 0.0)
        assertNull(debtRow(id).paid_off_at)
        assertEquals(60.0, accountBalance(), 0.0)
        val type = deudasTypes().single()
        val tx = db.transactionQueries.selectByAccount("a").executeAsList().single()
        assertEquals("EXPENSE", tx.flow_type)
        assertEquals(40.0, tx.amount, 0.0)
        assertEquals(type.id, tx.transaction_type_id)
        assertEquals("first", tx.note)
        val payment = db.debtPaymentQueries.selectByDebt(id).executeAsList().single()
        assertEquals(tx.id, payment.transaction_id)
        assertEquals(40.0, payment.amount, 0.0)
        assertEquals("first", payment.note)
        assertEquals("Cash", payment.from_account_name)
    }

    @Test
    fun addPayment_withoutNote_usesDefaultMovementNoteButKeepsPaymentNoteNull() = runTest {
        val id = newDebt()

        repository.addPayment(id, "a", 10.0, null).getOrThrow()

        assertEquals("Abono a Car", db.transactionQueries.selectByAccount("a").executeAsList().single().note)
        assertNull(db.debtPaymentQueries.selectByDebt(id).executeAsList().single().note)
    }

    @Test
    fun addPayment_toZero_setsPaidOffAt() = runTest {
        val id = newDebt(50.0)
        repository.addPayment(id, "a", 20.0, null).getOrThrow()
        assertNull(debtRow(id).paid_off_at)

        repository.addPayment(id, "a", 30.0, null).getOrThrow()

        assertEquals(0.0, debtRow(id).balance, 0.0)
        assertNotNull(debtRow(id).paid_off_at)
    }

    @Test
    fun addPayment_withDoubleNoiseOnTheLastCent_stillPaysOff() = runTest {
        val id = newDebt(0.3)
        repository.addPayment(id, "a", 0.1, null).getOrThrow()
        repository.addPayment(id, "a", 0.2, null).getOrThrow()

        assertEquals(0.0, debtRow(id).balance, 0.0)
        assertNotNull(debtRow(id).paid_off_at)
    }

    @Test
    fun addPayment_reusesTheDeudasType_insteadOfDuplicatingIt() = runTest {
        val id = newDebt()
        db.transactionTypeQueries.insert("existing", "Deudas", "EXPENSE", 1)

        repository.addPayment(id, "a", 10.0, null).getOrThrow()
        repository.addPayment(id, "a", 10.0, null).getOrThrow()

        assertEquals(listOf("existing"), deudasTypes().map { it.id })
        val txs = db.transactionQueries.selectByAccount("a").executeAsList()
        assertEquals(2, txs.count { it.transaction_type_id == "existing" })
    }

    @Test
    fun addPayment_ignoresADeudasTypeOfAnotherCategory() = runTest {
        val id = newDebt()
        db.transactionTypeQueries.insert("income-deudas", "Deudas", "INCOME", 1)

        repository.addPayment(id, "a", 10.0, null).getOrThrow()

        val tx = db.transactionQueries.selectByAccount("a").executeAsList().single()
        assertEquals(deudasTypes().single().id, tx.transaction_type_id)
        assertFalse(tx.transaction_type_id == "income-deudas")
    }

    @Test
    fun addPayment_rejectsNonPositiveOrNonFiniteAmounts_withoutWritingAnything() = runTest {
        val id = newDebt()
        listOf(0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY).forEach { amount ->
            val error = repository.addPayment(id, "a", amount, null).exceptionOrNull()
            assertTrue("amount $amount", error is DebtPaymentError.InvalidAmount)
        }
        assertNothingWritten(id)
    }

    @Test
    fun addPayment_rejectsOverpayment_reportingTheRemainingBalance() = runTest {
        val id = newDebt(100.0)

        val error = repository.addPayment(id, "a", 100.01, null).exceptionOrNull()

        assertTrue(error is DebtPaymentError.ExceedsBalance)
        assertEquals(100.0, (error as DebtPaymentError.ExceedsBalance).remaining, 0.0)
        assertNothingWritten(id, 100.0)
    }

    @Test
    fun addPayment_rejectsPaidOffDebt() = runTest {
        val id = newDebt(10.0)
        repository.addPayment(id, "a", 10.0, null).getOrThrow()

        val error = repository.addPayment(id, "a", 1.0, null).exceptionOrNull()

        assertTrue(error is DebtPaymentError.DebtAlreadyPaidOff)
        assertEquals(1, db.debtPaymentQueries.selectByDebt(id).executeAsList().size)
    }

    @Test
    fun addPayment_rejectsUnknownDebtAndUnknownAccount() = runTest {
        val id = newDebt()

        assertTrue(repository.addPayment("missing", "a", 1.0, null).exceptionOrNull() is DebtPaymentError.DebtNotFound)
        assertTrue(repository.addPayment(id, "missing", 1.0, null).exceptionOrNull() is DebtPaymentError.AccountNotFound)
        assertNothingWritten(id)
    }

    @Test
    fun addPayment_allowsAmountAboveAccountBalance_likeAnyOtherExpense() = runTest {
        val id = newDebt(500.0)

        repository.addPayment(id, "a", 150.0, null).getOrThrow()

        assertEquals(-50.0, accountBalance(), 0.0)
    }

    @Test
    fun addPayment_rollsBackEverything_whenThePaymentInsertFails() = runTest {
        val id = newDebt(500.0)
        val failingPayments = spyk(db.debtPaymentQueries)
        every { failingPayments.insert(any(), any(), any(), any(), any(), any(), any()) } throws IllegalStateException("boom")

        val result = newRepository(payments = failingPayments).addPayment(id, "a", 40.0, null)

        assertTrue(result.isFailure)
        assertNothingWritten(id)
        assertTrue(deudasTypes().isEmpty())
    }

    @Test
    fun addPayment_rollsBackEverything_whenTheAccountUpdateFails() = runTest {
        val id = newDebt(500.0)
        val failingAccounts = spyk(db.accountQueries)
        every { failingAccounts.updateBalance(any(), any()) } throws IllegalStateException("boom")

        val result = newRepository(accounts = failingAccounts).addPayment(id, "a", 40.0, null)

        assertTrue(result.isFailure)
        assertNothingWritten(id)
        assertTrue(deudasTypes().isEmpty())
    }

    @Test
    fun delete_keepsTheExpenseMovementsTheirPaymentsCreated() = runTest {
        val id = newDebt(500.0)
        repository.addPayment(id, "a", 40.0, null).getOrThrow()

        repository.delete(id).getOrThrow()

        assertTrue(repository.observeAll().first().isEmpty())
        assertEquals(1, db.transactionQueries.selectByAccount("a").executeAsList().size)
        assertEquals(60.0, accountBalance(), 0.0)
    }

    @Test
    fun create_returnsTheCreatedDebt_andFindByIdReadsIt() = runTest {
        val reminder = DebtReminder.Weekly(3, 540)
        val created = repository.create("Car", "Bank", 500.0, null, reminder).getOrThrow()

        assertEquals(reminder, created.reminder)
        assertEquals(500.0, created.balance, 0.0)
        assertEquals(created.id, repository.findById(created.id)?.id)
        assertEquals(null, repository.findById("missing"))
    }

    @Test
    fun updateReminder_setsChangesAndClearsTheReminder() = runTest {
        val id = newDebt()

        val set = repository.updateReminder(id, DebtReminder.Monthly(31, 600)).getOrThrow()
        assertEquals(DebtReminder.Monthly(31, 600), set.reminder)
        assertEquals(DebtReminder.Monthly(31, 600), repository.findById(id)?.reminder)

        val once = repository.updateReminder(id, DebtReminder.Once(9_000L, 60)).getOrThrow()
        assertEquals(DebtReminder.Once(9_000L, 60), once.reminder)

        val cleared = repository.updateReminder(id, null).getOrThrow()
        assertEquals(null, cleared.reminder)
        assertEquals(null, repository.findById(id)?.reminder)
        assertEquals(null, debtRow(id).reminder_frequency)
    }

    @Test
    fun updateReminder_missingDebt_failsWithDebtNotFound() = runTest {
        val error = repository.updateReminder("missing", null).exceptionOrNull()

        assertTrue(error is DebtPaymentError.DebtNotFound)
    }

    @Test
    fun updateReminder_paidOffDebt_failsAndKeepsTheRow() = runTest {
        val id = newDebt(total = 100.0)
        repository.addPayment(id, "a", 100.0, null).getOrThrow()

        val error = repository.updateReminder(id, DebtReminder.Weekly(1, 60)).exceptionOrNull()

        assertTrue(error is DebtPaymentError.DebtAlreadyPaidOff)
        assertEquals(null, debtRow(id).reminder_frequency)
    }
}
