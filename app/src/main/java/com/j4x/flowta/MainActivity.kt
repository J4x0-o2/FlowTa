package com.j4x.flowta

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import com.j4x.flowta.core.domain.model.CurrencyCode
import com.j4x.flowta.core.presentation.LocalCurrencyCode
import com.j4x.flowta.core.presentation.LocalCurrencySymbol
import com.j4x.flowta.core.presentation.navigation.NavGraph
import com.j4x.flowta.core.presentation.theme.FlowTaTheme
import com.j4x.flowta.feature.settings.domain.model.AppTheme
import com.j4x.flowta.feature.settings.presentation.SettingsViewModel
import com.j4x.flowta.feature.debts.data.work.AndroidDebtReminderNotifier
import dagger.hilt.android.AndroidEntryPoint
import java.time.Duration
import java.time.Instant

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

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
            val currencyCode   = CurrencyCode.entries
                .find { it.displayCode == state.preferences.currencyCode } ?: CurrencyCode.USD
            val currencySymbol = currencyCode.symbol
            FlowTaTheme(darkTheme = isDark) {
                CompositionLocalProvider(
                    LocalCurrencySymbol provides currencySymbol,
                    LocalCurrencyCode   provides currencyCode
                ) {
                    NavGraph(pendingDebtId = pendingDebtId, onPendingDebtHandled = { pendingDebtId = null })
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        debtIdFrom(intent)?.let { pendingDebtId = it }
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
