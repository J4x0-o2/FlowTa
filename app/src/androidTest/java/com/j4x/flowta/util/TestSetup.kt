package com.j4x.flowta.util

import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import com.j4x.flowta.feature.types.domain.usecase.SeedDefaultTypesUseCase

/** Seeds the default transaction types (HiltTestApplication skips FlowTaApp's startup seeding). */
suspend fun SeedDefaultTypesUseCase.seed() {
    invoke().getOrThrow()
}

/** Clears persisted settings (theme/currency/language) so each test starts with defaults (COP, es). */
suspend fun SettingsRepository.resetSettings() = clear()
