package com.j4x.flowta.core.presentation.navigation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.j4x.flowta.feature.accounts.presentation.AccountDetailScreen
import com.j4x.flowta.feature.debts.presentation.DebtDetailScreen
import com.j4x.flowta.feature.debts.presentation.DebtsScreen
import com.j4x.flowta.feature.debts.presentation.NewDebtScreen
import com.j4x.flowta.feature.goals.presentation.GoalDetailScreen
import com.j4x.flowta.feature.goals.presentation.GoalFormScreen
import com.j4x.flowta.feature.goals.presentation.GoalsScreen
import com.j4x.flowta.feature.history.presentation.HistoryMonthScreen
import com.j4x.flowta.feature.history.presentation.HistoryScreen
import com.j4x.flowta.feature.metrics.presentation.MetricsScreen
import com.j4x.flowta.feature.profile.presentation.ProfileScreen
import com.j4x.flowta.feature.transactions.presentation.TransactionScreen

@Composable
fun NavGraph(pendingDebtId: String? = null, onPendingDebtHandled: () -> Unit = {}) {
    val navController = rememberNavController()

    // Duración común corta + easing de desaceleración: transiciones ágiles y consistentes.
    val durationMs = 200
    val easing     = FastOutSlowInEasing

    NavHost(
        navController  = navController,
        startDestination = Screen.Transactions.route,
        // Entrada al navegar hacia adelante: la pantalla nueva entra deslizando desde la derecha.
        enterTransition = {
            slideInHorizontally(animationSpec = tween(durationMs, easing = easing)) { fullWidth -> fullWidth / 4 } +
                fadeIn(animationSpec = tween(durationMs, easing = easing))
        },
        // La pantalla anterior se va deslizando un poco hacia la izquierda y se desvanece.
        exitTransition = {
            slideOutHorizontally(animationSpec = tween(durationMs, easing = easing)) { fullWidth -> -fullWidth / 4 } +
                fadeOut(animationSpec = tween(durationMs, easing = easing))
        },
        // Al volver (back): la pantalla anterior reaparece desde la izquierda.
        popEnterTransition = {
            slideInHorizontally(animationSpec = tween(durationMs, easing = easing)) { fullWidth -> -fullWidth / 4 } +
                fadeIn(animationSpec = tween(durationMs, easing = easing))
        },
        // La pantalla actual sale deslizando hacia la derecha al hacer back.
        popExitTransition = {
            slideOutHorizontally(animationSpec = tween(durationMs, easing = easing)) { fullWidth -> fullWidth / 4 } +
                fadeOut(animationSpec = tween(durationMs, easing = easing))
        }
    ) {
        composable(Screen.Transactions.route) {
            TransactionScreen(navController = navController)
        }
        composable(Screen.Profile.route) {
            ProfileScreen(navController = navController)
        }
        composable(Screen.Goals.route) {
            GoalsScreen(navController = navController)
        }
        composable(Screen.NewGoal.route) {
            GoalFormScreen(navController = navController)
        }
        composable(
            route = Screen.EditGoal().route,
            arguments = listOf(navArgument("goalId") { type = NavType.StringType })
        ) {
            GoalFormScreen(navController = navController)
        }
        composable(Screen.Debts.route) {
            DebtsScreen(navController = navController)
        }
        composable(Screen.NewDebt.route) {
            NewDebtScreen(navController = navController)
        }
        composable(
            route = Screen.DebtDetail().route,
            arguments = listOf(navArgument("debtId") { type = NavType.StringType })
        ) {
            DebtDetailScreen(navController = navController)
        }
        composable(Screen.Metrics.route) {
            MetricsScreen(navController = navController)
        }
        composable(Screen.History.route) {
            HistoryScreen(navController = navController)
        }
        composable(
            route = Screen.HistoryMonth().route,
            arguments = listOf(
                navArgument("year") { type = NavType.IntType },
                navArgument("month") { type = NavType.IntType }
            )
        ) {
            HistoryMonthScreen(navController = navController)
        }
        composable(
            route = Screen.AccountDetail().route,
            arguments = listOf(navArgument("accountId") { type = NavType.StringType })
        ) {
            AccountDetailScreen(navController = navController)
        }
        composable(
            route = Screen.GoalDetail().route,
            arguments = listOf(navArgument("goalId") { type = NavType.StringType })
        ) {
            GoalDetailScreen(navController = navController)
        }
    }

    // Notification tap: open the debt detail once the graph is attached.
    LaunchedEffect(pendingDebtId) {
        pendingDebtId?.let { id ->
            val (list, detail) = debtReminderRoutes(id)
            navController.navigate(list) {
                popUpTo(navController.graph.startDestinationId)
                launchSingleTop = true
            }
            navController.navigate(detail) { launchSingleTop = true }
            onPendingDebtHandled()
        }
    }
}
