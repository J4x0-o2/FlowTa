package com.j4x.flowta

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.core.presentation.LocalCurrencyCode
import com.j4x.flowta.core.presentation.LocalCurrencySymbol
import com.j4x.flowta.core.presentation.navigation.NavGraph
import com.j4x.flowta.core.presentation.theme.FlowTaTheme
import com.j4x.flowta.feature.backup.presentation.BackupDialogs
import com.j4x.flowta.feature.backup.presentation.BackupPickers
import com.j4x.flowta.feature.backup.presentation.BackupViewModel
import com.j4x.flowta.feature.lock.AppLockState
import com.j4x.flowta.feature.lock.AppLockViewModel
import com.j4x.flowta.feature.lock.LockScreen
import com.j4x.flowta.feature.settings.domain.model.AppTheme
import com.j4x.flowta.feature.settings.presentation.SettingsViewModel
import com.j4x.flowta.feature.debts.data.work.AndroidDebtReminderNotifier
import dagger.hilt.android.AndroidEntryPoint
import java.time.Duration
import java.time.Instant

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()
    private val lockViewModel: AppLockViewModel by viewModels()
    private val backupViewModel: BackupViewModel by viewModels()

    /** Debt id from a tapped reminder notification, until the NavGraph has opened its detail. */
    private var pendingDebtId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A recreated activity (rotation) keeps its launch intent; only a fresh launch should navigate.
        if (savedInstanceState == null) pendingDebtId = debtIdFrom(intent)
        keepSplashUntilAnimationEnds()
        enableEdgeToEdge()
        setContent {
            val state by settingsViewModel.state.collectAsStateWithLifecycle()
            val isDark = when (state.preferences.theme) {
                AppTheme.DARK   -> true
                AppTheme.LIGHT  -> false
                AppTheme.SYSTEM -> isSystemInDarkTheme()
            }
            // System bar icons follow the app theme (Settings), not the device's dark mode.
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(LightNavScrim, DarkNavScrim) { isDark }
                )
                onDispose {}
            }
            val lock by lockViewModel.state.collectAsStateWithLifecycle()
            // With the lock on, the recent apps screen must not show the balance either.
            LaunchedEffect(state.preferences.appLockEnabled) {
                hideFromRecents(state.preferences.appLockEnabled)
            }
            val currencyCode   = CurrencyCode.entries
                .find { it.displayCode == state.preferences.currencyCode } ?: CurrencyCode.USD
            val currencySymbol = currencyCode.symbol
            FlowTaTheme(darkTheme = isDark) {
                CompositionLocalProvider(
                    LocalCurrencySymbol provides currencySymbol,
                    LocalCurrencyCode   provides currencyCode
                ) {
                    BackupPickers(backupViewModel)
                    // The content leaves the composition while locked, instead of being covered:
                    // sheets and dialogs live in their own windows, above any cover. The holder
                    // keeps its navigation state meanwhile.
                    val content = rememberSaveableStateHolder()
                    when (lock) {
                        AppLockState.Loading ->
                            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
                        AppLockState.Locked -> LockScreen(lockViewModel)
                        AppLockState.Unlocked -> {
                            content.SaveableStateProvider("app") {
                                NavGraph(pendingDebtId = pendingDebtId, onPendingDebtHandled = { pendingDebtId = null })
                            }
                            BackupDialogs(backupViewModel)
                        }
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lockViewModel.onForeground(SystemClock.elapsedRealtime())
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) lockViewModel.onBackground(SystemClock.elapsedRealtime())
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        debtIdFrom(intent)?.let { pendingDebtId = it }
    }

    /** Before Android 13 the only way also blocks the user's own screenshots. */
    private fun hideFromRecents(hide: Boolean) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> setRecentsScreenshotEnabled(!hide)
            hide -> window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            else -> window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    private fun debtIdFrom(intent: Intent?): String? =
        intent?.getStringExtra(AndroidDebtReminderNotifier.EXTRA_DEBT_ID)?.takeIf { it.isNotBlank() }

    /**
     * Android 12+ removes the splash as soon as the first frame is drawn, which can cut the
     * coin-into-wallet animation before the flap closes. Hold the splash only for what is left of
     * the icon animation, then remove it; a slow start that already outlasted it exits at once.
     */
    private fun keepSplashUntilAnimationEnds() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        splashScreen.setOnExitAnimationListener { view ->
            val start = view.iconAnimationStart
            val duration = view.iconAnimationDuration
            val remainingMs = if (start != null && duration != null) {
                Duration.between(Instant.now(), start.plus(duration)).toMillis().coerceAtLeast(0)
            } else 0L
            // Taking over the exit drops the system fade, so fade out here instead of cutting. The
            // animated icon is drawn in its own surface (iconView), which the container's alpha
            // does not reach: fade it too, or the wallet stays opaque over the app until remove().
            view.iconView?.animate()
                ?.alpha(0f)
                ?.setStartDelay(remainingMs)
                ?.setDuration(SPLASH_FADE_MS)
                ?.start()
            view.animate()
                .alpha(0f)
                .setStartDelay(remainingMs)
                .setDuration(SPLASH_FADE_MS)
                .withEndAction { view.remove() }
                .start()
        }
    }
}

private const val SPLASH_FADE_MS = 200L

// Same scrims androidx.activity uses by default for three-button navigation.
private val LightNavScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkNavScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
