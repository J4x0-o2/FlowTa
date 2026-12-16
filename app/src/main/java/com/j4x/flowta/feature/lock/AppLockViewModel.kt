package com.j4x.flowta.feature.lock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

/** [Loading] until the preference is read, so a locked app never flashes its content. */
enum class AppLockState { Loading, Locked, Unlocked }

/** Scoped to the activity: survives rotation, and a new process starts locked again. */
@HiltViewModel
class AppLockViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {

    private val _state = MutableStateFlow(AppLockState.Loading)
    val state = _state.asStateFlow()

    private var enabled = false
    private var backgroundSince: Long? = null

    init {
        settings.getPreferences()
            .map { it.appLockEnabled }
            .distinctUntilChanged()
            .onEach { isEnabled ->
                enabled = isEnabled
                // Turning it on from Settings must not lock the user out of the screen they are on.
                _state.value = when {
                    !isEnabled -> AppLockState.Unlocked
                    _state.value == AppLockState.Loading -> AppLockState.Locked
                    else -> _state.value
                }
            }
            .launchIn(viewModelScope)
    }

    /** Times come from a monotonic clock, so changing the phone's time cannot skip the lock. */
    fun onBackground(nowMillis: Long) {
        backgroundSince = nowMillis
    }

    fun onForeground(nowMillis: Long) {
        val since = backgroundSince ?: return
        backgroundSince = null
        if (enabled && nowMillis - since >= RELOCK_AFTER_MILLIS) _state.value = AppLockState.Locked
    }

    fun onAuthenticated() {
        _state.value = AppLockState.Unlocked
    }

    /** The phone no longer has a PIN or biometrics: nothing could ever unlock the app, so turn the lock off. */
    fun onDeviceNotSecure() {
        viewModelScope.launch { settings.setAppLockEnabled(false) }
    }

    companion object {
        const val RELOCK_AFTER_MILLIS = 60_000L
    }
}
