package com.j4x.flowta.feature.goals.presentation

import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsViewModelTest {

    private val repository = mockk<GoalRepository>()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun staysLoadingUntilGoalsArrive() = runTest {
        every { repository.getAll() } returns MutableSharedFlow()

        assertTrue(GoalsViewModel(repository).state.value.isLoading)
    }

    @Test
    fun exposesGoalsAndTheirSummary() = runTest {
        val a = Goal("a", "Viaje", 1_500_000.0, 600_000.0, null, 1)
        val b = Goal("b", "Portátil", 4_000_000.0, 200_000.0, null, 2)
        every { repository.getAll() } returns flowOf(listOf(a, b))

        val state = GoalsViewModel(repository).state.value

        assertFalse(state.isLoading)
        assertEquals(listOf(a, b), state.goals)
        assertEquals(GoalsSummary(800_000.0, 5_500_000.0, 4_700_000.0, 2), state.summary)
    }

    @Test
    fun noGoalsLoadsEmpty() = runTest {
        every { repository.getAll() } returns flowOf(emptyList())

        val state = GoalsViewModel(repository).state.value

        assertFalse(state.isLoading)
        assertEquals(emptyList<Goal>(), state.goals)
        assertEquals(0, state.summary.count)
    }
}
