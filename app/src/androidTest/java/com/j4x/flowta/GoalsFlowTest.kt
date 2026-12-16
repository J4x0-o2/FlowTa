package com.j4x.flowta

import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import com.j4x.flowta.feature.accounts.domain.repository.AccountRepository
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

/**
 * End to end through MainActivity: create a goal, save into it from one account, withdraw part of it to another
 * account, see both movements in the home feed, and switch goals out of the Capital Total in Settings.
 *
 * Accounts start at Nequi 500,000 + Efectivo 100,000. After saving 300,000 from Nequi and withdrawing 100,000 to
 * Efectivo: Nequi 200,000, Efectivo 200,000, goal 200,000 → balance 600,000 with goals, 400,000 without.
 */
@HiltAndroidTest
class GoalsFlowTest {

    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    @Inject lateinit var seedTypes: SeedDefaultTypesUseCase
    @Inject lateinit var settings: SettingsRepository
    @Inject lateinit var accounts: AccountRepository

    @Before
    fun setUp() {
        hilt.inject()
        runBlocking {
            settings.resetSettings()
            seedTypes.seed()
            accounts.add("Nequi meta", "DIGITAL_WALLET", 500_000.0, null, null).getOrThrow()
            accounts.add("Efectivo meta", "CASH", 100_000.0, null, null).getOrThrow()
        }
    }

    private fun waitForText(text: String, substring: Boolean = false) {
        try {
            compose.waitUntil(10_000) {
                compose.onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: ComposeTimeoutException) {
            throw AssertionError("\"$text\" never appeared. Screen:\n" + compose.onAllNodes(isRoot()).printToString(), e)
        }
    }

    @Test
    fun createContributeWithdraw_updatesGoalFeedAndCapitalToggle() {
        waitForText("Balance: \$600,000")

        // Profile › Mis Metas › + Nueva (Mis Cuentas' button comes first).
        compose.onNodeWithContentDescription("Perfil").performClick()
        waitForText("Mis Metas")
        compose.onAllNodesWithText("+ Nueva")[1].performClick()

        compose.onNodeWithText("Nombre de la meta").performTextInput("Viaje test")
        compose.onNodeWithText("¿Cuánto quieres ahorrar?").performTextInput("1000000")
        compose.onNodeWithText("Crear meta").performClick()

        // The form is replaced by the new goal's detail.
        waitForText("Todavía no has movido dinero en esta meta.")
        compose.onNodeWithText("Viaje test").assertExists()

        // Save 300,000 from Nequi.
        compose.onAllNodesWithText("Aportar", substring = true).onFirst().performClick()
        waitForText("Sale de la cuenta")
        compose.onNodeWithText("Monto").performTextInput("300000")
        compose.onNodeWithText("Nequi meta").performClick()
        compose.onNodeWithText("Guardar en la meta").performClick()
        waitForText("desde Nequi meta", substring = true)
        compose.onAllNodesWithText("\$300,000", substring = true).onFirst().assertExists()

        // Withdraw 100,000 to Efectivo.
        compose.onNodeWithText("Retirar").performClick()
        waitForText("Entra a la cuenta")
        compose.onNodeWithText("Monto").performTextInput("100000")
        compose.onNodeWithText("Efectivo meta").performClick()
        compose.onNodeWithText("Retirar a la cuenta").performClick()
        waitForText("a Efectivo meta", substring = true)
        compose.onAllNodesWithText("\$200,000", substring = true).onFirst().assertExists()

        // Home: both movements in the feed; balance counts the goal (setting on by default).
        // Top-bar arrows, not system back: a back press would first just close the keyboard.
        compose.onNodeWithContentDescription("Volver").performClick() // detail → profile
        waitForText("Mis Metas")
        compose.onNodeWithContentDescription("Atrás").performClick() // profile → home
        waitForText("Balance: \$600,000")
        compose.onNodeWithText("Nequi meta → Meta: Viaje test", substring = true).assertExists()
        compose.onNodeWithText("Meta: Viaje test → Efectivo meta", substring = true).assertExists()

        // Settings: leave goals out of the Capital Total.
        compose.onNodeWithContentDescription("Perfil").performClick()
        compose.onNodeWithContentDescription("Configuración").performClick()
        waitForText("Incluir metas en el Capital Total", substring = true)
        compose.onNodeWithText("Incluir metas en el Capital Total", substring = true)
            .assertIsOn()
            .performClick()
        // The switch mirrors DataStore, which writes off the main thread: wait for it to flip.
        compose.waitUntil(10_000) {
            runCatching {
                compose.onNodeWithText("Incluir metas en el Capital Total", substring = true).assertIsOff()
            }.isSuccess
        }
        Espresso.pressBack() // close the sheet
        waitForText("Mis Metas")
        compose.onNodeWithContentDescription("Atrás").performClick() // profile → home
        waitForText("Balance: \$400,000")
    }
}
