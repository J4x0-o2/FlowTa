package com.j4x.flowta.feature.debts.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavController

private const val MESSAGE_KEY = "debts_message"

/** Leaves a one-shot message for the screen we are about to pop back to. */
fun NavController.postMessageToPrevious(message: String) {
    previousBackStackEntry?.savedStateHandle?.set(MESSAGE_KEY, message)
}

/** Shows (once) any message left by [postMessageToPrevious] for this screen. */
@Composable
fun ConsumeNavMessage(navController: NavController, snackbarHostState: SnackbarHostState) {
    val handle = navController.currentBackStackEntry?.savedStateHandle ?: return
    val message by handle.getStateFlow<String?>(MESSAGE_KEY, null).collectAsState()
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        handle[MESSAGE_KEY] = null
        snackbarHostState.showSnackbar(text)
    }
}
