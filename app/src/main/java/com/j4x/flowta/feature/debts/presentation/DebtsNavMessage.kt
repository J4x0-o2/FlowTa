package com.j4x.flowta.feature.debts.presentation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onEach

internal const val DEBTS_MESSAGE_KEY = "debts_message"

/** Leaves a one-shot message for the screen we are about to pop back to. */
fun NavController.postMessageToPrevious(message: String) {
    previousBackStackEntry?.savedStateHandle?.set(DEBTS_MESSAGE_KEY, message)
}

/** Each message left in this handle, emitted once and cleared as it is taken. */
internal fun SavedStateHandle.pendingMessages(): Flow<String> =
    getStateFlow<String?>(DEBTS_MESSAGE_KEY, null)
        .filterNotNull()
        .onEach { set(DEBTS_MESSAGE_KEY, null) }

/** Shows (once) any message left by [postMessageToPrevious] for this screen. */
@Composable
fun ConsumeNavMessage(navController: NavController, snackbarHostState: SnackbarHostState) {
    val handle = navController.currentBackStackEntry?.savedStateHandle ?: return
    // Keyed on the handle only: clearing the message must not cancel the snackbar being shown.
    LaunchedEffect(handle) {
        handle.pendingMessages().collect { snackbarHostState.showSnackbar(it) }
    }
}
