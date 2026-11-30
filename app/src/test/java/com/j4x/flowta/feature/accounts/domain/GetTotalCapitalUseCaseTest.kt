package com.j4x.flowta.feature.accounts.domain

import app.cash.turbine.test
import com.j4x.flowta.feature.accounts.domain.repository.AccountRepository
import com.j4x.flowta.feature.accounts.domain.usecase.GetTotalCapitalUseCase
import com.j4x.flowta.feature.goals.domain.repository.GoalRepository
import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetTotalCapitalUseCaseTest {

    private val accounts = mockk<AccountRepository>()
    private val goals = mockk<GoalRepository>()
    private val settings = mockk<SettingsRepository>()

    private fun useCase(include: Boolean): GetTotalCapitalUseCase {
        every { accounts.getTotalBalance() } returns flowOf(2_455_000.0)
        every { goals.getTotalSaved() } returns flowOf(800_000.0)
        every { settings.getPreferences() } returns flowOf(UserPreferences(includeGoalsInCapital = include))
        return GetTotalCapitalUseCase(accounts, goals, settings)
    }

    @Test
    fun includesGoalsByDefault() {
        assertEquals(true, UserPreferences().includeGoalsInCapital)
    }

    @Test
    fun switchOn_addsWhatGoalsHold() = runTest {
        assertEquals(3_255_000.0, useCase(include = true)().first(), 0.0)
    }

    @Test
    fun switchOff_showsAccountsOnly() = runTest {
        assertEquals(2_455_000.0, useCase(include = false)().first(), 0.0)
    }

    @Test
    fun reactsWhenTheSwitchChanges() = runTest {
        val prefs = MutableStateFlow(UserPreferences(includeGoalsInCapital = true))
        every { accounts.getTotalBalance() } returns flowOf(100.0)
        every { goals.getTotalSaved() } returns flowOf(50.0)
        every { settings.getPreferences() } returns prefs

        GetTotalCapitalUseCase(accounts, goals, settings)().test {
            assertEquals(150.0, awaitItem(), 0.0)
            prefs.value = UserPreferences(includeGoalsInCapital = false)
            assertEquals(100.0, awaitItem(), 0.0)
        }
    }
}
