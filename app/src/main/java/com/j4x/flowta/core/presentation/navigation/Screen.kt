package com.j4x.flowta.core.presentation.navigation

sealed class Screen(val route: String) {
    data object Transactions : Screen("transactions")
    data object Profile      : Screen("profile")
    data object Goals        : Screen("goals")
    data object NewGoal      : Screen("goals/new")
    data object Metrics      : Screen("metrics")
    data object History      : Screen("history")
    data object Debts        : Screen("debts")
    data object NewDebt      : Screen("debts/new")

    data class HistoryMonth(val year: String = "{year}", val month: String = "{month}") :
        Screen("history_month/{year}/{month}") {
        fun createRoute(year: Int, month: Int) = "history_month/$year/$month"
    }

    data class AccountDetail(val accountId: String = "{accountId}") :
        Screen("account_detail/{accountId}") {
        fun createRoute(id: String) = "account_detail/$id"
    }

    data class EditGoal(val goalId: String = "{goalId}") :
        Screen("goals/edit/{goalId}") {
        fun createRoute(id: String) = "goals/edit/$id"
    }

    data class GoalDetail(val goalId: String = "{goalId}") :
        Screen("goal_detail/{goalId}") {
        fun createRoute(id: String) = "goal_detail/$id"
    }

    data class DebtDetail(val debtId: String = "{debtId}") :
        Screen("debt_detail/{debtId}") {
        fun createRoute(id: String) = "debt_detail/$id"
    }
}
