package com.j4x.flowta.feature.backup

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.j4x.flowta.core.domain.work.WorkCanceller
import com.j4x.flowta.database.FlowTaDatabase
import com.j4x.flowta.feature.backup.data.BackupRepositoryImpl
import com.j4x.flowta.feature.backup.data.FileRestoreJournal
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupSummary
import com.j4x.flowta.feature.backup.domain.RestoreBackupUseCase
import com.j4x.flowta.feature.backup.domain.RestoreJournal
import com.j4x.flowta.feature.debts.data.repository.DebtRepositoryImpl
import com.j4x.flowta.feature.debts.domain.reminder.DebtReminderScheduler
import com.j4x.flowta.feature.settings.data.repository.AppDataRepositoryImpl
import com.j4x.flowta.feature.settings.domain.model.AppTheme
import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import com.j4x.flowta.feature.settings.domain.usecase.ResetAllDataUseCase
import com.j4x.flowta.feature.types.data.repository.TransactionTypeRepositoryImpl
import com.j4x.flowta.feature.types.domain.usecase.SeedDefaultTypesUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class BackupRestoreTest {

    @get:Rule val folder = TemporaryFolder()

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

    /** A new instance each time, like a new process reading the same folder. */
    private fun journal() = FileRestoreJournal(File(folder.root, "restore"))

    private fun restore(journal: RestoreJournal = journal()) = RestoreBackupUseCase(
        repository(), journal, settings, work,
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
        assertNull(journal().pendingTarget())
        assertNull(journal().previous())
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

    @Test
    fun rowsThatAreNotStoredAsInTheBackup_rollTheRestoreBack() = runTest {
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        // Inserts succeed but store something else: only comparing the result can notice it.
        driver.execute(
            null,
            "CREATE TRIGGER corrupt AFTER INSERT ON account BEGIN UPDATE account SET balance = 0 WHERE id = NEW.id; END",
            0
        )
        val before = dump()

        assertTrue(restore()(opened).isFailure)

        assertEquals(before, dump())
    }

    @Test
    fun nothingIsReplaced_whenTheCurrentDataCannotBeCopiedFirst() = runTest {
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        val before = dump()
        File(folder.root, "restore").writeText("a file where the folder should be")

        assertTrue(restore()(opened).isFailure)

        assertEquals(before, dump())
    }

    @Test
    fun theReplacedData_canBeBroughtBack_andSoCanTheRestoredOne() = runTest {
        val restored = dump()
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        val replaced = dump()
        restore()(opened).getOrThrow()
        assertEquals(restored, dump())
        assertTrue(journal().hasPrevious.value)

        suspend fun undo() =
            restore()(repository().open(journal().previous()!!, null).getOrThrow()).getOrThrow()

        undo()
        assertEquals(replaced, dump())
        undo()
        assertEquals(restored, dump())
    }

    @Test
    fun aRestoreInterruptedAfterReplacingTheData_isFinishedOnTheNextLaunch() = runTest {
        val file = repository().export(null).getOrThrow()
        val opened = repository().open(file, null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        val previous = repository().export(null).getOrThrow()
        journal().begin(target = file, previous = previous)
        repository().replaceData(opened, repository().open(previous, null).getOrThrow()).getOrThrow() // and the process dies here

        restore().resumeInterrupted()

        coVerify { settings.setTheme("DARK"); reminders.schedule(match { it.id == "d1" }) }
        assertNull(journal().pendingTarget())
        assertTrue(previous.contentEquals(journal().previous()))
    }

    @Test
    fun aRestoreInterruptedBeforeReplacingTheData_isForgotten_andKeepsTheEarlierUndoCopy() = runTest {
        val file = repository().export(null).getOrThrow()
        restore()(repository().open(file, null).getOrThrow()).getOrThrow()
        val undoCopy = journal().previous()
        io.mockk.clearMocks(settings, reminders, answers = false)
        db.accountQueries.updateBalance(7.0, "a")
        val before = dump()
        journal().begin(target = file, previous = repository().export(null).getOrThrow()) // dies here

        restore().resumeInterrupted()

        assertEquals(before, dump())
        assertNull(journal().pendingTarget())
        assertTrue(undoCopy.contentEquals(journal().previous()))
        coVerify(exactly = 0) { settings.setTheme(any()); reminders.schedule(any()) }
    }

    private fun recordIncome(id: String) =
        db.transactionQueries.insertExternal(id, 9.0, "inc", "a", null, 20, "com.micuadre.app", id)

    /** MiCuadre records incomes from its own process, at any moment. */
    private fun journalThatRecordsAnIncomeWhileCopying(times: Int) = object : RestoreJournal by journal() {
        private val real = journal()
        private var count = 0
        override suspend fun begin(target: ByteArray, previous: ByteArray) {
            real.begin(target, previous)
            if (count < times) recordIncome("late-${count++}")
        }
    }

    @Test
    fun anIncomeRecordedWhileTheDataIsBeingCopied_isInTheUndoCopy() = runTest {
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()

        restore(journalThatRecordsAnIncomeWhileCopying(times = 1))(opened).getOrThrow()

        restore()(repository().open(journal().previous()!!, null).getOrThrow()).getOrThrow()
        assertTrue(dump().getValue("user_transaction").any { it.startsWith("late-0|") })
    }

    @Test
    fun dataThatNeverStopsChanging_isNotReplaced() = runTest {
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()

        assertTrue(restore(journalThatRecordsAnIncomeWhileCopying(times = Int.MAX_VALUE))(opened).isFailure)

        assertTrue(dump().getValue("user_transaction").any { it.startsWith("late-0|") })
    }

    @Test
    fun anIncomeRecordedBeforeAnInterruptedRestoreIsSettled_doesNotLoseTheReplacedData() = runTest {
        val file = repository().export(null).getOrThrow()
        val opened = repository().open(file, null).getOrThrow()
        db.accountQueries.updateBalance(7.0, "a")
        val previous = repository().export(null).getOrThrow()
        journal().begin(target = file, previous = previous)
        repository().replaceData(opened, repository().open(previous, null).getOrThrow()).getOrThrow()
        recordIncome("early")
        val before = dump()

        restore().resumeInterrupted()

        assertEquals(before, dump())
        assertNull(journal().pendingTarget())
        assertTrue(previous.contentEquals(journal().previous()))
        coVerify { reminders.schedule(match { it.id == "d1" }) }
    }

    @Test
    fun aRestoreInterruptedWhileForgettingItsTarget_keepsTheUndoCopy() = runTest {
        val file = repository().export(null).getOrThrow()
        val previous = file.copyOf()
        journal().begin(target = file, previous = previous)
        val folder = File(folder.root, "restore")
        File(folder, "pending-previous.json").renameTo(File(folder, "previous.json")) // first half of complete()
        recordIncome("early")

        restore().resumeInterrupted()

        assertNull(journal().pendingTarget())
        assertTrue(previous.contentEquals(journal().previous()))
    }

    @Test
    fun launchingWithoutAnInterruptedRestore_changesNothing() = runTest {
        val before = dump()
        restore().resumeInterrupted()
        assertEquals(before, dump())
        coVerify(exactly = 0) { settings.setTheme(any()); work.cancelAll() }
    }

    /** The app keeps a single journal while it runs, so the option must change on that same instance. */
    @Test
    fun theUndoOption_appearsAfterARestore_andDisappearsAfterErasingAllData_withoutRestartingTheApp() = runTest {
        val journal = journal()
        val undoOffered = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { journal.hasPrevious.toList(undoOffered) }
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()
        assertEquals(listOf(false), undoOffered)

        restore(journal)(opened).getOrThrow()
        assertEquals(listOf(false, true), undoOffered)

        ResetAllDataUseCase(
            appData(), settings, work,
            SeedDefaultTypesUseCase(TransactionTypeRepositoryImpl(db.transactionTypeQueries)), journal
        )().getOrThrow()
        assertEquals(listOf(false, true, false), undoOffered)
    }

    @Test
    fun aCopyThatCannotBeDeleted_isReported_andStaysOffered() = runTest {
        val journal = journal()
        val opened = repository().open(repository().export(null).getOrThrow(), null).getOrThrow()
        restore(journal)(opened).getOrThrow()
        val folder = File(folder.root, "restore")
        assumeTrue(folder.setWritable(false) && !File(folder, "probe").runCatching { createNewFile() }.getOrDefault(false))

        try {
            assertTrue(runCatching { journal.clear() }.exceptionOrNull() is IOException)
            assertTrue(journal.hasPrevious.value)
        } finally {
            folder.setWritable(true)
        }
    }

    @Test
    fun clearingTheJournal_leavesNoCopyBehind() = runTest {
        restore()(repository().open(repository().export(null).getOrThrow(), null).getOrThrow()).getOrThrow()
        journal().clear()
        assertNull(journal().previous())
        assertFalse(journal().hasPrevious.value)
    }

    private companion object {
        const val NOW = 1_766_000_000_000
    }
}
