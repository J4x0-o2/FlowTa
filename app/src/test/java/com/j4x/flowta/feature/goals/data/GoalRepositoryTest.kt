package com.j4x.flowta.feature.goals.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.goals.data.repository.GoalRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class GoalRepositoryTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: FlowTaDatabase
    private lateinit var repo: GoalRepositoryImpl

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { FlowTaDatabase.Schema.create(it) }
        db = FlowTaDatabase(driver)
        db.accountQueries.insert("nequi", "Nequi", "DIGITAL_WALLET", 500.0, null, null, 1)
        db.accountQueries.insert("cash", "Efectivo", "CASH", 100.0, null, null, 2)
        repo = GoalRepositoryImpl(db.goalQueries, db.goalContributionQueries, db.accountQueries)
    }

    @After
    fun tearDown() = driver.close()

    private fun balance(id: String) = db.accountQueries.selectById(id).executeAsOne().balance
    private fun saved(id: String) = db.goalQueries.selectById(id).executeAsOne().current_amount

    private suspend fun newGoal(target: Double = 1000.0, deadline: Long? = null): String =
        repo.add("Viaje", target, deadline).getOrThrow()

    @Test
    fun add_storesGoalWithZeroSavedAndLegacyDefaults() = runTest {
        val id = newGoal(deadline = 99L)

        val row = db.goalQueries.selectById(id).executeAsOne()
        assertEquals("Viaje", row.name)
        assertEquals(1000.0, row.target_amount, 0.0)
        assertEquals(0.0, row.current_amount, 0.0)
        assertEquals(99L, row.deadline)
        assertEquals("SAVINGS", row.mode)
        assertEquals("MONTHLY", row.periodicity)
    }

    @Test
    fun add_rejectsBlankNameAndNonPositiveTarget() = runTest {
        assertTrue(repo.add(" ", 10.0, null).isFailure)
        assertTrue(repo.add("Viaje", 0.0, null).isFailure)
        assertTrue(db.goalQueries.selectAll().executeAsList().isEmpty())
    }

    @Test
    fun contribute_movesMoneyFromAccountToGoal() = runTest {
        val id = newGoal()

        repo.contribute(id, "nequi", 300.0, "primer aporte").getOrThrow()

        assertEquals(200.0, balance("nequi"), 0.0)
        assertEquals(300.0, saved(id), 0.0)
        val move = repo.getMovements(id).first().single()
        assertEquals(300.0, move.amount, 0.0)
        assertEquals("Nequi", move.accountName)
        assertEquals("primer aporte", move.note)
    }

    @Test
    fun contribute_aboveAccountBalance_failsAndChangesNothing() = runTest {
        val id = newGoal()

        val result = repo.contribute(id, "cash", 150.0, null)

        assertTrue(result.isFailure)
        assertEquals("Saldo insuficiente en Efectivo", result.exceptionOrNull()?.message)
        assertEquals(100.0, balance("cash"), 0.0)
        assertEquals(0.0, saved(id), 0.0)
        assertTrue(repo.getMovements(id).first().isEmpty())
    }

    @Test
    fun contribute_nonPositiveAmount_fails() = runTest {
        val id = newGoal()
        assertTrue(repo.contribute(id, "nequi", 0.0, null).isFailure)
        assertEquals(500.0, balance("nequi"), 0.0)
    }

    @Test
    fun withdraw_returnsMoneyToChosenAccount_asNegativeMovement() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 300.0, null).getOrThrow()

        repo.withdraw(id, "cash", 120.0, null).getOrThrow()

        assertEquals(180.0, saved(id), 0.0)
        assertEquals(220.0, balance("cash"), 0.0)
        assertEquals(200.0, balance("nequi"), 0.0)
        val amounts = repo.getMovements(id).first().map { it.amount }.sorted()
        assertEquals(listOf(-120.0, 300.0), amounts)
    }

    @Test
    fun withdraw_aboveSaved_failsAndChangesNothing() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 50.0, null).getOrThrow()

        val result = repo.withdraw(id, "cash", 80.0, null)

        assertTrue(result.isFailure)
        assertEquals("La meta no tiene ese monto guardado", result.exceptionOrNull()?.message)
        assertEquals(50.0, saved(id), 0.0)
        assertEquals(100.0, balance("cash"), 0.0)
    }

    @Test
    fun update_changesNameTargetAndDeadline_keepsSaved() = runTest {
        val id = newGoal(deadline = 5L)
        repo.contribute(id, "nequi", 100.0, null).getOrThrow()

        repo.update(id, "Viaje a Cartagena", 2000.0, null).getOrThrow()

        val goal = repo.getById(id).first()!!
        assertEquals("Viaje a Cartagena", goal.name)
        assertEquals(2000.0, goal.targetAmount, 0.0)
        assertNull(goal.deadline)
        assertEquals(100.0, goal.currentAmount, 0.0)
    }

    @Test
    fun delete_withMoney_refundsToAccountAndRemovesGoalAndMovements() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 300.0, null).getOrThrow()

        repo.delete(id, refundAccountId = "cash").getOrThrow()

        assertNull(repo.getById(id).first())
        assertEquals(400.0, balance("cash"), 0.0)
        assertTrue(repo.getAllMovements().first().isEmpty())
    }

    @Test
    fun delete_withMoneyButNoRefundAccount_fails() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 300.0, null).getOrThrow()

        assertTrue(repo.delete(id, refundAccountId = null).isFailure)
        assertEquals(300.0, saved(id), 0.0)
    }

    @Test
    fun delete_emptyGoal_needsNoAccount() = runTest {
        val id = newGoal()
        repo.delete(id, refundAccountId = null).getOrThrow()
        assertNull(repo.getById(id).first())
    }

    @Test
    fun totalSaved_sumsAllGoals() = runTest {
        val a = newGoal()
        val b = newGoal()
        repo.contribute(a, "nequi", 200.0, null).getOrThrow()
        repo.contribute(b, "cash", 50.0, null).getOrThrow()

        assertEquals(250.0, repo.getTotalSaved().first(), 0.0)
    }

    @Test
    fun getAllMovements_carriesGoalAndAccountNames_newestFirst() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 200.0, null).getOrThrow()
        Thread.sleep(2)
        repo.withdraw(id, "cash", 50.0, null).getOrThrow()

        val all = repo.getAllMovements().first()
        assertEquals(listOf(-50.0, 200.0), all.map { it.amount })
        assertEquals(listOf("Efectivo", "Nequi"), all.map { it.accountName })
        assertTrue(all.all { it.goalName == "Viaje" && it.goalId == id })
    }

    @Test
    fun accountReset_undoesThatAccountsMovementsOnGoal() = runTest {
        val id = newGoal()
        repo.contribute(id, "nequi", 200.0, null).getOrThrow()
        repo.withdraw(id, "cash", 50.0, null).getOrThrow()

        // Existing reset path: subtract the account's signed movements (floor 0), then delete them.
        db.goalQueries.subtractAccountContributions("cash")
        db.goalContributionQueries.deleteByAccount("cash")

        assertEquals(200.0, saved(id), 0.0)
    }
}
