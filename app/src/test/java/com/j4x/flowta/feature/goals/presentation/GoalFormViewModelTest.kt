package com.j4x.flowta.feature.goals.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.MonthlySuggestion
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalFormViewModelTest {

    private val repository = mockk<GoalRepository>()
    private val zone = ZoneId.of("America/Bogota")

    private fun millis(date: LocalDate) = date.atStartOfDay(zone).toInstant().toEpochMilli()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun newForm() = GoalFormViewModel(SavedStateHandle(), repository)
    private fun editForm() = GoalFormViewModel(SavedStateHandle(mapOf("goalId" to "g")), repository)

    private fun fill(vm: GoalFormViewModel, deadline: Long? = null) {
        vm.onIntent(GoalFormIntent.NameChanged("Viaje"))
        vm.onIntent(GoalFormIntent.AmountChanged("1500000", 1_500_000.0))
        if (deadline != null) vm.onIntent(GoalFormIntent.DeadlineChanged(deadline))
    }

    @Test
    fun startsEmptyAndCannotSave() {
        val state = newForm().state.value

        assertFalse(state.isEditing)
        assertFalse(state.canSave)
    }

    @Test
    fun needsANameAndAPositiveAmount() {
        val vm = newForm()
        vm.onIntent(GoalFormIntent.NameChanged("Viaje"))
        assertFalse(vm.state.value.canSave)

        vm.onIntent(GoalFormIntent.AmountChanged("0", 0.0))
        assertFalse(vm.state.value.canSave)

        vm.onIntent(GoalFormIntent.AmountChanged("1.2.3", null))
        assertFalse(vm.state.value.canSave)

        vm.onIntent(GoalFormIntent.AmountChanged("1500000", 1_500_000.0))
        assertTrue(vm.state.value.canSave)

        vm.onIntent(GoalFormIntent.NameChanged("   "))
        assertFalse(vm.state.value.canSave)
    }

    @Test
    fun hintAppearsOnlyWithADeadline() {
        val vm = newForm()
        fill(vm)
        assertNull(vm.state.value.suggestion(LocalDate.of(2026, 11, 30), zone))

        vm.onIntent(GoalFormIntent.DeadlineChanged(millis(LocalDate.of(2027, 6, 30))))
        assertEquals(
            MonthlySuggestion(7, 1_500_000.0 / 7),
            vm.state.value.suggestion(LocalDate.of(2026, 11, 30), zone)
        )

        vm.onIntent(GoalFormIntent.DeadlineChanged(null))
        assertNull(vm.state.value.suggestion(LocalDate.of(2026, 11, 30), zone))
    }

    @Test
    fun saveCreatesTheGoalAndEmitsItsId() = runTest {
        val deadline = millis(LocalDate.of(2027, 6, 30))
        coEvery { repository.add("Viaje", 1_500_000.0, deadline) } returns Result.success("new-id")
        val vm = newForm()
        fill(vm, deadline)

        vm.effects.test {
            vm.onIntent(GoalFormIntent.Save)
            assertEquals(GoalFormEffect.Saved("new-id"), awaitItem())
        }
        coVerify(exactly = 1) { repository.add("Viaje", 1_500_000.0, deadline) }
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun saveTrimsTheName() = runTest {
        coEvery { repository.add("Viaje", 100.0, null) } returns Result.success("x")
        val vm = newForm()
        vm.onIntent(GoalFormIntent.NameChanged("  Viaje "))
        vm.onIntent(GoalFormIntent.AmountChanged("100", 100.0))

        vm.effects.test {
            vm.onIntent(GoalFormIntent.Save)
            awaitItem()
        }
        coVerify { repository.add("Viaje", 100.0, null) }
    }

    @Test
    fun saveDoesNothingWhileInvalid() = runTest {
        val vm = newForm()
        vm.onIntent(GoalFormIntent.NameChanged("Viaje"))

        vm.onIntent(GoalFormIntent.Save)

        coVerify(exactly = 0) { repository.add(any(), any(), any()) }
    }

    @Test
    fun failureShowsTheRepositoryMessage() = runTest {
        coEvery { repository.add(any(), any(), any()) } returns Result.failure(IllegalArgumentException("Ponle un nombre a la meta"))
        val vm = newForm()
        fill(vm)

        vm.effects.test {
            vm.onIntent(GoalFormIntent.Save)
            assertEquals(GoalFormEffect.ShowError("Ponle un nombre a la meta"), awaitItem())
        }
        assertFalse(vm.state.value.isSaving)
    }

    @Test
    fun failureWithoutMessageFallsBackToAGenericOne() = runTest {
        coEvery { repository.add(any(), any(), any()) } returns Result.failure(RuntimeException())
        val vm = newForm()
        fill(vm)

        vm.effects.test {
            vm.onIntent(GoalFormIntent.Save)
            assertEquals(GoalFormEffect.ShowError("No se pudo guardar la meta"), awaitItem())
        }
    }

    @Test
    fun editPrefillsTheFormFromTheGoal() = runTest {
        val deadline = millis(LocalDate.of(2027, 6, 30))
        every { repository.getById("g") } returns flowOf(Goal("g", "Viaje", 1_500_000.0, 600_000.0, deadline, 1))

        val state = editForm().state.value

        assertTrue(state.isEditing)
        assertFalse(state.isLoading)
        assertEquals("Viaje", state.name)
        assertEquals("1500000", state.amountText)
        assertEquals(1_500_000.0, state.amount!!, 0.0)
        assertEquals(deadline, state.deadlineMillis)
        assertTrue(state.canSave)
    }

    @Test
    fun editHintOnlyCountsWhatIsStillMissing() = runTest {
        val deadline = millis(LocalDate.of(2027, 6, 30))
        every { repository.getById("g") } returns flowOf(Goal("g", "Viaje", 1_500_000.0, 600_000.0, deadline, 1))

        val s = editForm().state.value.suggestion(LocalDate.of(2026, 11, 30), zone)

        assertEquals(MonthlySuggestion(7, 900_000.0 / 7), s)
    }

    @Test
    fun editSavesThroughUpdateAndKeepsTheId() = runTest {
        every { repository.getById("g") } returns flowOf(Goal("g", "Viaje", 1_500_000.0, 600_000.0, null, 1))
        coEvery { repository.update("g", "Viaje 2", 1_500_000.0, null) } returns Result.success(Unit)
        val vm = editForm()
        vm.onIntent(GoalFormIntent.NameChanged("Viaje 2"))

        vm.effects.test {
            vm.onIntent(GoalFormIntent.Save)
            assertEquals(GoalFormEffect.Saved("g"), awaitItem())
        }
        coVerify(exactly = 0) { repository.add(any(), any(), any()) }
    }

    @Test
    fun editOfAMissingGoalStopsLoadingEmpty() = runTest {
        every { repository.getById("g") } returns flowOf(null)

        val state = editForm().state.value

        assertFalse(state.isLoading)
        assertFalse(state.canSave)
    }
}
