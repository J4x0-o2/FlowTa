package com.j4x.flowta

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.j4x.flowta.feature.settings.domain.repository.SettingsRepository
import com.j4x.flowta.feature.types.domain.usecase.SeedDefaultTypesUseCase
import com.j4x.flowta.util.resetSettings
import com.j4x.flowta.util.seed
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import javax.inject.Inject

@HiltAndroidTest
class CreateAccountAndExpenseTest {

    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var seedTypes: SeedDefaultTypesUseCase
    @Inject lateinit var settings: SettingsRepository

    @Before
    fun setUp() {
        hilt.inject()
        runBlocking {
            settings.resetSettings()
            seedTypes.seed()
        }
    }

    @Test
    fun createAccount_thenRegisterExpense_showsInFeedAndUpdatesBalance() {
        // Empty database: empty feed, zero balance.
        compose.onNodeWithText("Registrá tu primera transacción").assertExists()
        compose.onNodeWithText("Balance: \$0").assertExists()

        // Profile > Mis Cuentas > + Nueva
        compose.onNodeWithContentDescription("Perfil").performClick()
        // "Mis Cuentas" is the first section of the profile, so its "+ Nueva" is the first match.
        compose.onAllNodesWithText("+ Nueva").onFirst().performClick()
        compose.onNodeWithText("Mi cuenta").performTextInput("Efectivo test")
        // First empty AmountInput is the initial balance (the savings-only goal field comes after it).
        compose.onAllNodesWithText("0").onFirst().performTextInput("100000")
        compose.onNodeWithText("Crear Cuenta").performClick()
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Efectivo test").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithContentDescription("Atrás").performClick()

        // Home: register an expense through the bottom bar.
        compose.onNodeWithText("Registrar transacción...").performClick()
        compose.onNodeWithText("Gasto").performClick()
        compose.onNodeWithText("0").performTextInput("30000")
        compose.onNodeWithText("Seleccionar categoría").performClick()
        compose.onNodeWithText("Alimentación").performClick()
        compose.onNodeWithText("Seleccionar cuenta").performClick()
        compose.onNodeWithText("Efectivo test").performClick()
        compose.onNodeWithText("Registrar").performClick()

        // Feed shows the expense; balance = 100,000 - 30,000.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("30,000", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("-\$30,000", substring = true).assertExists()
        compose.onNodeWithText("Balance: \$70,000").assertExists()
    }
}
