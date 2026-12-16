package com.j4x.flowta.feature.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.core.domain.work.WorkCanceller
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.backup.data.BackupRepositoryImpl
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupSummary
import com.j4x.flowta.feature.backup.domain.RestoreBackupUseCase
import com.j4x.flowta.feature.debts.data.repository.DebtRepositoryImpl
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.settings.data.repository.AppDataRepositoryImpl
import com.j4x.flowta.feature.settings.domain.model.AppTheme
import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class BackupRestoreTest {

    private lateinit var driver: JdbcSqliteDriver
    private lateinit var db: FlowTaDatabase
    private val settings = mockk<SettingsRepository>(relaxed = true)
    private val work = mockk<WorkCanceller>(relaxed = true)
    private val reminders = mockk<DebtReminderScheduler>(relaxed = true)

    @Before
    fun setUp() {
        driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { FlowTaDatabase.Schema.create(it) }
        db = FlowTaDatabase(driver)
        every { settings.getPreferences() } returns
            flowOf(UserPreferences(AppTheme.DARK, "USD", "es", includeGoalsInCapital = false))
        db.transactionTypeQueries.insert("inc", "Ventas \"ñ\" 🎉", "INCOME", 1)
        db.transactionTypeQueries.insert("exp", "Comida", "EXPENSE", 2)
        db.accountQueries.insert("a", "Efectivo", "CASH", 100.1, null, null, 1)
        db.accountQueries.insert("b", "Ahorros", "SAVINGS", 12345678901.25, 500.0, "monthly", 2)
        db.transactionQueries.insert("t1", 10.0, "EXPENSE", "exp", null, "a", "línea\nnueva", 1_765_000_000_123)
        db.transactionQueries.insertExternal("t2", 0.1, "inc", "a", null, 4, "com.micuadre.app", "ride-1")
        db.internalTransferQueries.insert("x1", "a", "b", null, 5.0, null, 5)
        db.goalQueries.insert("g1", "Viaje", 1000.0, 200.0, "SAVINGS", "MONTHLY", 99, 6)
        db.goalContributionQueries.insert("k1", "g1", "a", -200.0, null, 7)
        db.debtQueries.insert("d1", "Carro", "Banco", 100.0, 70.0, null, "MONTHLY", 31, null, 540, null, 8)
        db.debtPaymentQueries.insert("dp1", "d1", "a", "t1", 30.0, null, 9)
        db.integrationLinkQueries.upsert("com.micuadre.app", "inc", "a", "b", 10)
    }

    @After
    fun tearDown() = driver.close()

    private fun appData() = AppDataRepositoryImpl(
        db.accountQueries, db.transactionQueries, db.internalTransferQueries, db.transactionTypeQueries,
        db.goalQueries, db.goalContributionQueries, db.integrationLinkQueries, db.debtQueries, db.debtPaymentQueries
    )

    private fun repository() =
        BackupRepositoryImpl(db, appData(), settings, Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC))

    private fun restore() = RestoreBackupUseCase(
        repository(), settings, work,
        DebtRepositoryImpl(
            db.debtQueries, db.debtPaymentQueries, db.accountQueries, db.transactionQueries, db.transactionTypeQueries
        ),
        reminders
    )

    /** Every row of every table, read straight from the schema so a new table cannot be forgotten. */
    private fun dump(): Map<String, List<String>> {
        fun rows(sql: String, columns: Int) = driver.executeQuery(null, sql, { cursor ->
            val rows = mutableListOf<String>()
            while (cursor.next().value) rows += (0 until columns).joinToString("|") { cursor.getString(it).toString() }
            app.cash.sqldelight.db.QueryResult.Value(rows.toList())
        }, 0).value
        return rows("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name", 1).associateWith { table ->
            val columns = rows("SELECT COUNT(*) FROM pragma_table_info('$table')", 1).single().toInt()
            rows("SELECT * FROM $table ORDER BY 1", columns)
        }
    }

    private suspend fun errorOf(bytes: ByteArray, password: String? = null) =
        repository().open(bytes, password).exceptionOrNull()

    @Test
    fun restoring_bringsBackEveryRowOfEveryTable() = runTest {
        val before = dump()
        assertTrue("the fixture must fill every table: $before", before.values.all { it.isNotEmpty() })
        val file = repository().export(null).getOrThrow()

        appData().wipeAll().getOrThrow()
        db.accountQueries.insert("other", "Otra", "BANK", 1.0, null, null, 1)
        restore()(repository().open(file, null).getOrThrow()).getOrThrow()

        assertEquals(before, dump())
    }

    @Test
    fun opening_describesTheBackup_withoutTouchingCurrentData() = runTest {
        val file = repository().export(null).getOrThrow()
        appData().wipeAll().getOrThrow()
        val before = dump()

        val opened = repository().open(file, null).getOrThrow()

        assertEquals(
            BackupSummary(createdAt = NOW, accounts = 2, transactions = 2, transfers = 1, goals = 1, debts = 1),
            opened.summary
        )
        assertEquals(before, dump())
    }

    @Test
    fun aPassword_hidesTheContent_andIsNeededToOpenIt() = runTest {
        val before = dump()
        val file = repository().export("clave ñ").getOrThrow()

        assertFalse(String(file).contains("Efectivo"))
        assertTrue(errorOf(file) is BackupError.PasswordRequired)
        assertTrue(errorOf(file, "otra") is BackupError.WrongPassword)

        val opened = repository().open(file, "clave ñ").getOrThrow()
        appData().wipeAll().getOrThrow()
        restore()(opened).getOrThrow()
        assertEquals(before, dump())
    }

    @Test
    fun theSamePassword_neverProducesTheSameFileTwice() = runTest {
        val first = JSONObject(String(repository().export("x").getOrThrow())).getJSONObject("encrypted")
        val second = JSONObject(String(repository().export("x").getOrThrow())).getJSONObject("encrypted")

        for (field in listOf("salt", "iv", "data")) assertFalse(first.getString(field) == second.getString(field))
    }

    @Test
    fun unusableFiles_areRejected() = runTest {
        val file = String(repository().export(null).getOrThrow())
        fun edited(edit: JSONObject.() -> Unit) = JSONObject(file).apply(edit).toString().toByteArray()
        fun JSONObject.tables() = getJSONObject("content").getJSONObject("tables")

        val invalid = mapOf(
            "empty" to ByteArray(0),
            "binary" to ByteArray(64) { (it * 7).toByte() },
            "truncated" to file.dropLast(40).toByteArray(),
            "other json" to """{"hello":1}""".toByteArray(),
            "missing table" to edited { tables().remove("debt") },
            "missing column" to edited { tables().getJSONArray("account").getJSONObject(0).remove("name") },
            "unknown account type" to edited { tables().getJSONArray("account").getJSONObject(0).put("type", "X") },
            "unknown category" to edited {
                tables().getJSONArray("transaction_type").getJSONObject(0).put("category", "X")
            },
            "unknown theme" to edited { getJSONObject("content").getJSONObject("preferences").put("theme", "X") },
            "bad encryption" to edited {
                put("encrypted", JSONObject().put("iterations", 1).put("salt", "??").put("iv", "").put("data", ""))
            }
        )

        for ((name, bytes) in invalid) {
            assertTrue("$name: ${errorOf(bytes)}", errorOf(bytes) is BackupError.InvalidFile)
        }
        assertTrue(errorOf(edited { put("version", 2) }) is BackupError.NewerVersion)
    }

    @Test
    fun aFailedRestore_leavesCurrentDataPreferencesAndRemindersAlone() = runTest {
        val json = JSONObject(String(repository().export(null).getOrThrow()))
        val transactions = json.getJSONObject("content").getJSONObject("tables").getJSONArray("user_transaction")
        transactions.put(transactions.getJSONObject(0)) // duplicated id: the insert fails halfway
        val opened = repository().open(json.toString().toByteArray(), null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        val before = dump()

        assertTrue(restore()(opened).isFailure)

        assertEquals(before, dump())
        coVerify(exactly = 0) { settings.setTheme(any()); work.cancelAll(); reminders.schedule(any()) }
    }

    @Test
    fun restoring_appliesPreferences_andReplacesReminders() = runTest {
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()

        restore()(opened).getOrThrow()

        coVerify {
            settings.setTheme("DARK")
            settings.setCurrency("USD")
            settings.setLanguage("es")
            settings.setIncludeGoalsInCapital(false)
        }
        coVerifyOrder {
            work.cancelAll()
            reminders.schedule(match { it.id == "d1" })
        }
    }

    @Test
    fun restoring_stillSucceeds_whenPreferencesCannotBeSaved() = runTest {
        coEvery { settings.setTheme(any()) } throws IllegalStateException("disk")
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()

        assertTrue(restore()(opened).isSuccess)

        coVerify { reminders.schedule(match { it.id == "d1" }) }
    }

    private companion object {
        const val NOW = 1_766_000_000_000
    }
}
