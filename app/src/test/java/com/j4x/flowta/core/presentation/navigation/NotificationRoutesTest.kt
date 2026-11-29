package com.j4x.flowta.core.presentation.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationRoutesTest {

    @Test
    fun debtReminder_opensTheDetailOnTopOfTheDebtsList() {
        assertEquals(
            listOf(Screen.Debts.route, Screen.DebtDetail().createRoute("d-1")),
            debtReminderRoutes("d-1")
        )
    }
}
