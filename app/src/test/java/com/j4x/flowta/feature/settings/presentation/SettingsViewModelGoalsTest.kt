package com.j4x.flowta.feature.settings.presentation

import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import com.j4x.flowta.feature.settings.domain.usecase.ResetAllDataUseCase
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelGoalsTest {

    private val repository = mockk<SettingsRepository>(relaxed = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.getPreferences() } returns flowOf(UserPreferences(includeGoalsInCapital = false))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun toggling_persistsTheChoice() {
        val vm = SettingsViewModel(repository, mockk<ResetAllDataUseCase>())

        vm.onIntent(SettingsIntent.SetIncludeGoalsInCapital(false))

        coVerify { repository.setIncludeGoalsInCapital(false) }
    }

    @Test
    fun state_exposesStoredChoice() {
        val vm = SettingsViewModel(repository, mockk<ResetAllDataUseCase>())
        assertFalse(vm.state.value.preferences.includeGoalsInCapital)
    }
}
