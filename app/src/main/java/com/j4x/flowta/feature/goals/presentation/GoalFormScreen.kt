package com.j4x.flowta.feature.goals.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.j4x.flowta.core.presentation.LocalCurrencyCode
import com.j4x.flowta.core.presentation.components.AmountInput
import com.j4x.flowta.core.presentation.format.parseAmount
import com.j4x.flowta.core.presentation.navigation.Screen
import com.j4x.flowta.feature.debts.presentation.DebtDatePickerDialog
import com.j4x.flowta.feature.debts.presentation.PickerField
import com.j4x.flowta.feature.debts.presentation.formatDate
import com.j4x.flowta.feature.debts.presentation.postMessageToPrevious
import com.j4x.flowta.feature.debts.presentation.rememberMoney
import java.time.LocalDate
import java.time.ZoneId

/** New goal, or edit when the route carries a goalId. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalFormScreen(navController: NavController, viewModel: GoalFormViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val code = LocalCurrencyCode.current
    val money = rememberMoney()
    val zone = remember { ZoneId.systemDefault() }
    var showDeadlinePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is GoalFormEffect.Saved -> {
                    if (state.isEditing) {
                        navController.postMessageToPrevious("Meta actualizada")
                        navController.popBackStack()
                    } else {
                        // Replace the form with the new goal's detail.
                        navController.navigate(Screen.GoalDetail().createRoute(effect.goalId)) {
                            popUpTo(Screen.NewGoal.route) { inclusive = true }
                        }
                    }
                }
                is GoalFormEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "Editar meta" else "Nueva meta", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = { viewModel.onIntent(GoalFormIntent.Save) },
                enabled = state.canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .heightIn(min = 52.dp)
            ) {
                Text(if (state.isEditing) "Guardar cambios" else "Crear meta", style = MaterialTheme.typography.titleSmall)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = state.name,
                        onValueChange = { viewModel.onIntent(GoalFormIntent.NameChanged(it)) },
                        label = { Text("Nombre de la meta") },
                        placeholder = { Text("Ej.: Viaje a Cartagena") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AmountInput(
                        value = state.amountText,
                        onValueChange = { viewModel.onIntent(GoalFormIntent.AmountChanged(it, parseAmount(it, code))) },
                        label = "¿Cuánto quieres ahorrar?",
                        textStyle = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PickerField(
                        label = "Fecha límite (opcional)",
                        value = state.deadlineMillis?.let { formatDate(it, zone) } ?: "",
                        placeholder = "Sin fecha límite",
                        onClick = { showDeadlinePicker = true },
                        trailing = {
                            if (state.deadlineMillis != null) {
                                TextButton(onClick = { viewModel.onIntent(GoalFormIntent.DeadlineChanged(null)) }) {
                                    Text("Quitar")
                                }
                            } else {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            }
                        }
                    )
                }
            }

            state.suggestion(LocalDate.now(zone), zone)?.let { suggestion ->
                Surface(shape = RoundedCornerShape(12.dp), color = goalColors.soft) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.Schedule, null, tint = goalColors.text, modifier = Modifier.size(20.dp))
                        Text(
                            formHint(suggestion, money),
                            style = MaterialTheme.typography.bodyMedium,
                            color = goalColors.text
                        )
                    }
                }
            }
        }
    }

    if (showDeadlinePicker) {
        DebtDatePickerDialog(
            initialLocalMillis = state.deadlineMillis,
            minLocalMillis = System.currentTimeMillis(),
            onPick = { viewModel.onIntent(GoalFormIntent.DeadlineChanged(it)); showDeadlinePicker = false },
            onDismiss = { showDeadlinePicker = false }
        )
    }
}
