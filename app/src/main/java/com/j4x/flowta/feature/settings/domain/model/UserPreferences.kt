package com.j4x.flowta.feature.settings.domain.model

data class UserPreferences(
    val theme: AppTheme = AppTheme.SYSTEM,
    val currencyCode: String = "COP",
    val language: String = "es",
    /** When true, Capital Total and the home balance add what goals hold. */
    val includeGoalsInCapital: Boolean = true
)

enum class AppTheme { LIGHT, DARK, SYSTEM }
