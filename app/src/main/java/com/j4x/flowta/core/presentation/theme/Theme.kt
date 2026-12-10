package com.j4x.flowta.core.presentation.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/** Dark scheme shared with MiCuadre: green-tinted near-black surfaces, mint primary, gold tertiary. */
private val DarkColors = darkColorScheme(
    primary                 = Mint500,
    onPrimary               = OnMint,
    primaryContainer        = MintContainer,
    onPrimaryContainer      = OnMintContainer,
    inversePrimary          = Color(0xFF0A7A4D),
    secondary               = Color(0xFF8FB8A6),
    onSecondary             = Color(0xFF0B1411),
    secondaryContainer      = Color(0xFF1D2B26),
    onSecondaryContainer    = Color(0xFFC6E8D8),
    tertiary                = Gold200,
    onTertiary              = Color(0xFF2A1F00),
    tertiaryContainer       = GoldContainer,
    onTertiaryContainer     = OnGoldContainer,
    background              = DarkBackground,
    onBackground            = DarkOnSurface,
    surface                 = DarkSurface,
    onSurface               = DarkOnSurface,
    surfaceVariant          = DarkSurface2,
    onSurfaceVariant        = DarkOnSurfaceVariant,
    surfaceTint             = Mint500,
    inverseSurface          = DarkOnSurface,
    inverseOnSurface        = DarkBackground,
    error                   = Color(0xFFFF6B6B),
    onError                 = Color(0xFF2D0606),
    errorContainer          = Color(0xFF3A1414),
    onErrorContainer        = Color(0xFFFFB4B4),
    outline                 = DarkOutline,
    outlineVariant          = DarkOutlineVariant,
    scrim                   = Color(0xFF000000),
    surfaceBright           = Color(0xFF2B3531),
    surfaceDim              = DarkBackground,
    surfaceContainerLowest  = Color(0xFF080B0A),
    surfaceContainerLow     = Color(0xFF111716),
    surfaceContainer        = DarkSurface,
    surfaceContainerHigh    = DarkSurface2,
    surfaceContainerHighest = Color(0xFF242E2A),
)

private val LightColors = lightColorScheme(
    primary          = Indigo500,
    onPrimary        = LightBackground,
    primaryContainer = Indigo200,
    background       = LightBackground,
    surface          = LightSurface,
    surfaceVariant   = LightSurface2,
)

internal fun colorSchemeFor(darkTheme: Boolean): ColorScheme =
    if (darkTheme) DarkColors else LightColors

@Composable
fun FlowTaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> colorSchemeFor(darkTheme)
    }

    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography  = FlowTaTypography,
            content     = content
        )
    }
}
