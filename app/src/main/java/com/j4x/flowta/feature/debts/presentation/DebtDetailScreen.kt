package com.j4x.flowta.feature.debts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.key
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.j4x.flowta.core.presentation.theme.Indigo500
import com.j4x.flowta.core.presentation.theme.flowColors
import com.j4x.flowta.feature.debts.domain.model.Debt
import com.j4x.flowta.feature.debts.domain.model.DebtPayment
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDetailScreen(navController: NavController, viewModel: DebtDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val money = rememberMoney()
    val zone = remember { ZoneId.systemDefault() }
    val requestNotifications = rememberNotificationPermissionRequest()

    var showPayment by remember { mutableStateOf(false) }
    var showReminder by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }

    // Leave exactly once: the detail flow may report the debt gone before the Deleted effect arrives.
    var left by remember { mutableStateOf(false) }
    fun leave(deleted: Boolean) {
        if (left) return
        left = true
        if (deleted) navController.postMessageToPrevious("Deuda eliminada")
        navController.popBackStack()
    }

    // The debt vanished: deleted here, or elsewhere / stale notification (nothing left to show).
    LaunchedEffect(state.isLoading, state.detail) {
        if (!state.isLoading && state.detail == null) leave(deleted = state.isDeleting)
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            submitting = false
            when (effect) {
                DebtDetailEffect.PaymentRegistered -> {
                    showPayment = false
                    snackbarHostState.showSnackbar("Abono registrado")
                }
                is DebtDetailEffect.PaymentFailed ->
                    snackbarHostState.showSnackbar(paymentErrorMessage(effect.error, money))
                DebtDetailEffect.Deleted -> leave(deleted = true)
                is DebtDetailEffect.ReminderSaved -> {
                    showReminder = false
                    snackbarHostState.showSnackbar(
                        if (effect.remindersBlocked) NOTIFICATIONS_BLOCKED_MESSAGE else "Recordatorio actualizado"
                    )
                }
                is DebtDetailEffect.ShowMessage -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val detail = state.detail
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(detail?.debt?.name ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(detail?.debt?.creditor ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Eliminar", color = flowColors.expenseText) },
                                onClick = { menuOpen = false; showDelete = true }
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (detail != null) {
                Box(modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    if (detail.debt.isPaidOff) {
                        Surface(shape = RoundedCornerShape(50), color = flowColors.incomeText.copy(alpha = 0.14f), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.heightIn(min = 52.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Check, null, tint = flowColors.incomeText)
                                Text("  Saldada", color = flowColors.incomeText, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Button(
                            onClick = { showPayment = true },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                        ) {
                            Icon(Icons.Default.Add, null)
                            Text("  Abonar", style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (detail == null) return@Scaffold
        val debt = detail.debt
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { DetailHero(debt, money) }
            item { DetailRows(debt, zone, onReminderClick = { if (!debt.isPaidOff) showReminder = true }) }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text("Abonos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                when (detail.payments.size) {
                                    0 -> "sin abonos"
                                    1 -> "1 abono"
                                    else -> "${detail.payments.size} abonos"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (detail.payments.isEmpty()) {
                            Text(
                                "Todavía no has abonado a esta deuda.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        detail.payments.forEach { payment ->
                            key(payment.id) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                PaymentRow(payment, money, zone)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPayment && detail != null) {
        DebtPaymentSheet(
            detail = detail,
            accounts = state.accounts,
            submitting = submitting,
            onDismiss = { showPayment = false },
            onConfirm = { accountId, amount, note ->
                submitting = true
                viewModel.onIntent(DebtDetailIntent.AddPayment(accountId, amount, note))
            }
        )
    }

    if (showReminder && detail != null) {
        DebtReminderSheet(
            current = detail.debt.reminder,
            submitting = submitting,
            onDismiss = { showReminder = false },
            onSave = { reminder ->
                submitting = true
                if (reminder == null) {
                    viewModel.onIntent(DebtDetailIntent.UpdateReminder(null, notificationsBlocked = false))
                } else {
                    requestNotifications { granted ->
                        viewModel.onIntent(DebtDetailIntent.UpdateReminder(reminder, notificationsBlocked = !granted))
                    }
                }
            }
        )
    }

    if (showDelete && detail != null) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Eliminar deuda") },
            text = {
                Text("Se eliminará \"${detail.debt.name}\" con sus abonos. Los gastos ya registrados en tus cuentas se mantienen.")
            },
            confirmButton = {
                TextButton(onClick = { showDelete = false; viewModel.onIntent(DebtDetailIntent.Delete) }) {
                    Text("Eliminar", color = flowColors.expenseText)
                }
            },
            dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun DetailHero(debt: Debt, money: (Double) -> String) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Saldo pendiente", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    money(debt.balance),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (debt.isPaidOff) flowColors.incomeText else flowColors.expenseText
                )
                Text(
                    buildAnnotatedString {
                        append("Pagado ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = flowColors.incomeText)) { append(money(debt.paidAmount)) }
                        append(" de ${money(debt.totalAmount)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            ProgressRing(debt.progress, percentPaid(debt.paidAmount, debt.totalAmount))
        }
    }
}

@Composable
private fun DetailRows(debt: Debt, zone: ZoneId, onReminderClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            debt.deadline?.let { deadline ->
                DetailRow(
                    icon = Icons.Default.CalendarMonth,
                    label = "Fecha límite",
                    value = deadlineDetailLabel(deadline, LocalDate.now(zone), zone, debt.isPaidOff),
                    onClick = null
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            }
            DetailRow(
                icon = Icons.Default.Notifications,
                label = "Recordatorio",
                value = reminderDetailLabel(debt.reminder, zone, debt.isPaidOff),
                onClick = if (debt.isPaidOff) null else onReminderClick
            )
        }
    }
}

@Composable
private fun DetailRow(icon: ImageVector, label: String, value: String, onClick: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        if (onClick != null) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PaymentRow(payment: DebtPayment, money: (Double) -> String, zone: ZoneId) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(CircleShape).background(flowColors.incomeText.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, null, tint = flowColors.incomeText, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(formatDayDate(payment.createdAt, zone), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                "desde ${payment.fromAccountName}" + (payment.note?.let { " · $it" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("-${money(payment.amount)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = flowColors.incomeText)
    }
}
