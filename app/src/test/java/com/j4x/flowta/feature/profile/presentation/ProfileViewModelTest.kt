package com.j4x.flowta.feature.profile.presentation

import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.accounts.domain.model.AccountType
import com.j4x.flowta.feature.accounts.domain.usecase.GetTotalCapitalUseCase
import com.j4x.flowta.feature.profile.domain.repository.ProfileRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val repository = mockk<ProfileRepository>()
    private val getTotalCapital = mockk<GetTotalCapitalUseCase>()

    private fun account(id: String, balance: Double) =
        Account(id, id, AccountType.CASH, balance, null, null, 1)

    private val accounts = listOf(account("a", 1000.0), account("b", 500.0))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { repository.getAccounts() } returns flowOf(accounts)
        every { repository.getTransfers() } returns flowOf(emptyList())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun capitalComesFromTheUseCaseAndShowsTheGoalsIncludedInIt() {
        every { getTotalCapital() } returns flowOf(1800.0)

        val state = ProfileViewModel(repository, getTotalCapital).state.value

        assertEquals(1800.0, state.totalCapital, 0.0)
        assertEquals(accounts, state.accounts)
        assertEquals(300.0, state.goalsInCapital, 0.001)
    }

    @Test
    fun withGoalsExcludedNothingExtraIsReported() {
        every { getTotalCapital() } returns flowOf(1500.0)

        val state = ProfileViewModel(repository, getTotalCapital).state.value

        assertEquals(1500.0, state.totalCapital, 0.0)
        assertEquals(0.0, state.goalsInCapital, 0.0)
    }

    @Test
    fun anEmptyGoalsTotalDoesNotFlickerFromRounding() {
        every { getTotalCapital() } returns flowOf(1500.004)

        assertEquals(0.0, ProfileViewModel(repository, getTotalCapital).state.value.goalsInCapital, 0.0)
    }
}
