package com.j4x.flowta.feature.backup

import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupFiles
import com.j4x.flowta.feature.backup.domain.BackupRepository
import com.j4x.flowta.feature.backup.domain.BackupSummary
import com.j4x.flowta.feature.backup.domain.OpenedBackup
import com.j4x.flowta.feature.backup.domain.RestoreBackupUseCase
import com.j4x.flowta.feature.backup.presentation.BackupEffect
import com.j4x.flowta.feature.backup.presentation.BackupIntent
import com.j4x.flowta.feature.backup.presentation.BackupStep
import com.j4x.flowta.feature.backup.presentation.BackupViewModel
import com.j4x.flowta.feature.backup.domain.RestoreJournal
import com.j4x.flowta.feature.backup.domain.WriteResult
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class BackupViewModelTest {

    private val backups = mockk<BackupRepository>()
    private val files = mockk<BackupFiles>(relaxed = true)
    private val restore = mockk<RestoreBackupUseCase>()
    private val hasPrevious = MutableStateFlow(false)
    private val journal = mockk<RestoreJournal> { every { hasPrevious } returns this@BackupViewModelTest.hasPrevious }
    private val bytes = byteArrayOf(1, 2, 3)
    private val summary = BackupSummary(1, 2, 3, 4, 5, 6)
    private val backup = mockk<OpenedBackup> { every { summary } returns this@BackupViewModelTest.summary }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        coEvery { backups.export(any()) } returns Result.success(bytes)
        coEvery { files.write(any(), any()) } returns WriteResult.Saved
        coEvery { files.read(URI) } returns Result.success(bytes)
        coEvery { restore(backup) } returns Result.success(Unit)
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = BackupViewModel(
        backups, files, restore, journal, Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC)
    )

    private val BackupViewModel.step get() = state.value.step
    private val BackupViewModel.finishedTitle get() = (step as BackupStep.Finished).title

    @Test
    fun export_asksForAPassword_thenForThePlace_thenWrites() = runTest {
        val vm = viewModel()
        vm.onIntent(BackupIntent.StartExport)
        assertEquals(BackupStep.ChoosePassword, vm.step)

        vm.onIntent(BackupIntent.PasswordChosen("clave"))
        assertNull(vm.step)
        assertEquals(BackupEffect.PickExportTarget("FlowTa-copia-2026-12-16.json"), vm.effects.first())

        vm.onIntent(BackupIntent.ExportTargetPicked(URI))
        coVerify { backups.export("clave"); files.write(URI, bytes) }
        assertEquals("Copia guardada", vm.finishedTitle)
    }

    @Test
    fun export_withAnEmptyPassword_isNotEncrypted() {
        val vm = viewModel()
        vm.onIntent(BackupIntent.PasswordChosen(""))
        vm.onIntent(BackupIntent.ExportTargetPicked(URI))
        coVerify { backups.export(null) }
    }

    @Test
    fun closingThePickers_writesAndReadsNothing() {
        val vm = viewModel()
        vm.onIntent(BackupIntent.PasswordChosen("clave"))
        vm.onIntent(BackupIntent.ExportTargetPicked(null))
        vm.onIntent(BackupIntent.RestoreSourcePicked(null))

        assertNull(vm.step)
        coVerify(exactly = 0) { files.write(any(), any()); files.read(any()) }
    }

    @Test
    fun export_whoseProcessDiedBehindThePicker_neverWritesAnUnprotectedCopy() {
        val recreated = viewModel()
        recreated.onIntent(BackupIntent.ExportTargetPicked(URI))

        coVerify(exactly = 0) { files.write(any(), any()) }
        coVerify { files.discardIfEmpty(URI) }
        assertEquals("No se pudo guardar la copia", recreated.finishedTitle)
    }

    @Test
    fun export_tellsApartVerifiedUnverifiedExistingAndFailedCopies() {
        val titles = mapOf(
            WriteResult.Saved to "Copia guardada",
            WriteResult.SavedUnverified to "Copia guardada sin comprobar",
            WriteResult.TargetNotEmpty to "Ese archivo ya existe",
            WriteResult.Failed to "No se pudo guardar la copia"
        )
        for ((result, title) in titles) {
            coEvery { files.write(any(), any()) } returns result
            val vm = viewModel()
            vm.onIntent(BackupIntent.PasswordChosen(""))
            vm.onIntent(BackupIntent.ExportTargetPicked(URI))
            assertEquals(title, vm.finishedTitle)
        }
    }

    @Test
    fun export_thatCannotBeCreated_leavesNoEmptyFile() {
        coEvery { backups.export(any()) } returns Result.failure(IllegalStateException("boom"))
        val vm = viewModel()
        vm.onIntent(BackupIntent.PasswordChosen(""))
        vm.onIntent(BackupIntent.ExportTargetPicked(URI))

        coVerify { files.discardIfEmpty(URI) }
        assertEquals("No se pudo guardar la copia", vm.finishedTitle)
    }

    @Test
    fun undo_isOfferedOnlyWhenThereIsAPreviousCopy_andAlsoAsksForConfirmation() {
        coEvery { journal.previous() } returns bytes
        coEvery { backups.open(bytes, null) } returns Result.success(backup)
        val vm = viewModel()
        assertEquals(false, vm.state.value.canUndoRestore)
        hasPrevious.value = true
        assertEquals(true, vm.state.value.canUndoRestore)

        vm.onIntent(BackupIntent.StartUndoRestore)
        assertEquals(BackupStep.ConfirmRestore(summary), vm.step)
        vm.onIntent(BackupIntent.ConfirmRestore)
        coVerify(exactly = 1) { restore(backup) }
    }

    @Test
    fun restore_asksForThePasswordUntilItIsRight_andForConfirmationBeforeReplacing() {
        coEvery { backups.open(bytes, null) } returns Result.failure(BackupError.PasswordRequired())
        coEvery { backups.open(bytes, "mala") } returns Result.failure(BackupError.WrongPassword())
        coEvery { backups.open(bytes, "buena") } returns Result.success(backup)
        val vm = viewModel()

        vm.onIntent(BackupIntent.RestoreSourcePicked(URI))
        assertEquals(BackupStep.EnterPassword(wasWrong = false), vm.step)
        vm.onIntent(BackupIntent.PasswordEntered("mala"))
        assertEquals(BackupStep.EnterPassword(wasWrong = true), vm.step)
        vm.onIntent(BackupIntent.PasswordEntered("buena"))
        assertEquals(BackupStep.ConfirmRestore(summary), vm.step)
        coVerify(exactly = 0) { restore(any()) }

        vm.onIntent(BackupIntent.ConfirmRestore)
        coVerify(exactly = 1) { restore(backup) }
        assertEquals("Copia restaurada", vm.finishedTitle)
    }

    @Test
    fun cancellingTheConfirmation_forgetsTheBackup() {
        coEvery { backups.open(bytes, null) } returns Result.success(backup)
        val vm = viewModel()
        vm.onIntent(BackupIntent.RestoreSourcePicked(URI))
        vm.onIntent(BackupIntent.Dismiss)
        vm.onIntent(BackupIntent.ConfirmRestore)

        assertNull(vm.step)
        coVerify(exactly = 0) { restore(any()) }
    }

    @Test
    fun unusableFiles_explainWhy() {
        val messages = mapOf(
            BackupError.InvalidFile() to "El archivo no es una copia de FlowTa o está dañado.",
            BackupError.NewerVersion() to
                "La copia se hizo con una versión más nueva de FlowTa. Actualiza la app e inténtalo de nuevo."
        )
        for ((error, message) in messages) {
            coEvery { backups.open(bytes, null) } returns Result.failure(error)
            val vm = viewModel()
            vm.onIntent(BackupIntent.RestoreSourcePicked(URI))
            assertEquals(BackupStep.Finished("No se pudo abrir la copia", message), vm.step)
        }
    }

    @Test
    fun aFailedRestore_saysTheDataDidNotChange() {
        coEvery { backups.open(bytes, null) } returns Result.success(backup)
        coEvery { restore(backup) } returns Result.failure(IllegalStateException("boom"))
        val vm = viewModel()
        vm.onIntent(BackupIntent.RestoreSourcePicked(URI))
        vm.onIntent(BackupIntent.ConfirmRestore)

        assertEquals(BackupStep.Finished("No se pudo restaurar la copia", "Tus datos actuales no cambiaron."), vm.step)
    }

    private companion object {
        const val URI = "content://backup"
    }
}
