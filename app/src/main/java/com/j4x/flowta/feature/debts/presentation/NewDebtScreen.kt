package com.j4x.flowta.feature.debts.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewDebtScreen(navController: NavController, viewModel: NewDebtViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val code = LocalCurrencyCode.current
    val zone = remember { ZoneId.systemDefault() }
    val requestNotifications = rememberNotificationPermissionRequest()
    var showDeadlinePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is NewDebtEffect.Saved -> {
                    navController.postMessageToPrevious(
                        if (effect.remindersBlocked) NOTIFICATIONS_BLOCKED_MESSAGE else "Deuda creada"
                    )
                    navController.popBackStack()
                }
                is NewDebtEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Nueva deuda", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    if (state.reminderEnabled) {
                        requestNotifications { granted -> viewModel.onIntent(NewDebtIntent.Save(notificationsBlocked = !granted)) }
                    } else {
                        viewModel.onIntent(NewDebtIntent.Save(notificationsBlocked = false))
                    }
                },
                enabled = state.canSave(zone, Instant.now()),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).heightIn(min = 52.dp)
            ) {
                Text("Guardar deuda", style = MaterialTheme.typography.titleSmall)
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
                        onValueChange = { viewModel.onIntent(NewDebtIntent.NameChanged(it)) },
                        label = { Text("Nombre") },
                        placeholder = { Text("Ej.: Préstamo moto") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = state.creditor,
                        onValueChange = { viewModel.onIntent(NewDebtIntent.CreditorChanged(it)) },
                        label = { Text("¿A quién le debo?") },
                        placeholder = { Text("Ej.: Banco de Bogotá") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    AmountInput(
                        value = state.amountText,
                        onValueChange = { viewModel.onIntent(NewDebtIntent.AmountChanged(it, parseAmount(it, code))) },
                        label = "Monto total",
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
                                IconButton(onClick = { viewModel.onIntent(NewDebtIntent.DeadlineChanged(null)) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Quitar fecha límite")
                                }
                            } else {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                            }
                        }
                    )
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Default.Notifications, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Recordarme el pago", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Opcional · se apaga solo al saldarla",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.reminderEnabled,
                            onCheckedChange = { viewModel.onIntent(NewDebtIntent.ReminderToggled(it)) }
                        )
                    }
                    if (state.reminderEnabled) {
                        ReminderEditor(
                            form = state.reminder,
                            onChange = { viewModel.onIntent(NewDebtIntent.ReminderChanged(it)) }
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
            onPick = { viewModel.onIntent(NewDebtIntent.DeadlineChanged(it)); showDeadlinePicker = false },
            onDismiss = { showDeadlinePicker = false }
        )
    }
}
