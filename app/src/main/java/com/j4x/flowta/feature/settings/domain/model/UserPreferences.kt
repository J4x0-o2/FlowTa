package com.j4x.flowta.feature.settings.domain.model

data class UserPreferences(
    val theme: AppTheme = AppTheme.SYSTEM,
    val currencyCode: String = "COP",
    val language: String = "es",
    /** When true, Capital Total and the home balance add what goals hold. */
    val includeGoalsInCapital: Boolean = true,
    /** When true, the app asks for the phone's biometrics or credential. Never part of a backup. */
    val appLockEnabled: Boolean = false
)

enum class AppTheme { LIGHT, DARK, SYSTEM }
