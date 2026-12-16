package com.j4x.flowta.feature.lock

import com.j4x.flowta.feature.lock.AppLockViewModel.Companion.RELOCK_AFTER_MILLIS
import com.j4x.flowta.feature.settings.domain.model.UserPreferences
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppLockViewModelTest {

    private val preferences = MutableSharedFlow<UserPreferences>(replay = 1)
    private val settings = mockk<SettingsRepository>()

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        every { settings.getPreferences() } returns preferences
        coEvery { settings.setAppLockEnabled(any()) } answers { store(firstArg()) }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun store(enabled: Boolean) = check(preferences.tryEmit(UserPreferences(appLockEnabled = enabled)))

    private fun viewModel(enabled: Boolean) = AppLockViewModel(settings).also { store(enabled) }

    @Test
    fun nothingIsShown_untilThePreferenceIsRead() {
        assertEquals(AppLockState.Loading, AppLockViewModel(settings).state.value)
    }

    @Test
    fun opening_locksOnlyWhenEnabled() {
        assertEquals(AppLockState.Locked, viewModel(enabled = true).state.value)
        assertEquals(AppLockState.Unlocked, viewModel(enabled = false).state.value)
    }

    @Test
    fun comingBack_locksAgainFromOneMinuteOn() {
        val vm = viewModel(enabled = true)
        vm.onAuthenticated()

        vm.onBackground(1_000)
        vm.onForeground(1_000 + RELOCK_AFTER_MILLIS - 1)
        assertEquals(AppLockState.Unlocked, vm.state.value)

        vm.onBackground(100_000)
        vm.onForeground(100_000 + RELOCK_AFTER_MILLIS)
        assertEquals(AppLockState.Locked, vm.state.value)
    }

    @Test
    fun comingBack_neverLocksWhenDisabled() {
        val vm = viewModel(enabled = false)
        vm.onBackground(0)
        vm.onForeground(RELOCK_AFTER_MILLIS * 10)
        assertEquals(AppLockState.Unlocked, vm.state.value)
    }

    @Test
    fun comingBackWhileLocked_staysLocked() {
        val vm = viewModel(enabled = true)
        vm.onBackground(0)
        vm.onForeground(1)
        assertEquals(AppLockState.Locked, vm.state.value)
    }

    @Test
    fun enablingIt_takesEffectOnTheNextReturn_notImmediately() {
        val vm = viewModel(enabled = false)
        store(true)
        assertEquals(AppLockState.Unlocked, vm.state.value)

        vm.onBackground(0)
        vm.onForeground(RELOCK_AFTER_MILLIS)
        assertEquals(AppLockState.Locked, vm.state.value)
    }

    @Test
    fun aPhoneWithoutCredentials_turnsTheLockOff_insteadOfTrappingTheUser() {
        val vm = viewModel(enabled = true)
        vm.onDeviceNotSecure()
        assertEquals(AppLockState.Unlocked, vm.state.value)
    }
}
