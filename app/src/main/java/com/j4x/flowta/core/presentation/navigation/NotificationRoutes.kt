package com.j4x.flowta.core.presentation.navigation

/**
 * Screens to stack above the start destination when a debt reminder is tapped: the debts list,
 * then the debt's detail, so going back (or deleting the debt) lands on the list.
 */
fun debtReminderRoutes(debtId: String): List<String> =
    listOf(Screen.Debts.route, Screen.DebtDetail().createRoute(debtId))
