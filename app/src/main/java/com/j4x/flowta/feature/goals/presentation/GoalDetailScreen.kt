package com.j4x.flowta.feature.goals.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.j4x.flowta.core.presentation.navigation.Screen
import com.j4x.flowta.core.presentation.theme.flowColors
import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.debts.presentation.formatDayDate
import com.j4x.flowta.feature.debts.presentation.postMessageToPrevious
import com.j4x.flowta.feature.debts.presentation.rememberMoney
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.GoalMovement
import com.j4x.flowta.feature.goals.domain.model.monthlySuggestion
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(navController: NavController, viewModel: GoalDetailViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val money = rememberMoney()
    val zone = remember { ZoneId.systemDefault() }

    var moveKind by remember { mutableStateOf<GoalMoveKind?>(null) }
    var showDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }

    // Leave exactly once: the detail flow may report the goal gone before the Deleted effect arrives.
    var left by remember { mutableStateOf(false) }
    fun leave(deleted: Boolean) {
        if (left) return
        left = true
        if (deleted) navController.postMessageToPrevious("Meta eliminada")
        navController.popBackStack()
    }

    LaunchedEffect(state.isLoading, state.goal) {
        if (!state.isLoading && state.goal == null) leave(deleted = state.isDeleting)
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            submitting = false
            when (effect) {
                is GoalDetailEffect.MoveSaved -> {
                    moveKind = null
                    snackbarHostState.showSnackbar(if (effect.withdrawal) "Retiro registrado" else "Aporte registrado")
                }
                GoalDetailEffect.Deleted -> leave(deleted = true)
                is GoalDetailEffect.ShowError -> snackbarHostState.showSnackbar(effect.message)
            }
        }
    }

    val goal = state.goal
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(goal?.name ?: "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    if (goal != null) {
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Editar") },
                                    onClick = { menuOpen = false; navController.navigate(Screen.EditGoal().createRoute(goal.id)) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Eliminar", color = flowColors.expenseText) },
                                    onClick = { menuOpen = false; showDelete = true }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (goal != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { moveKind = GoalMoveKind.WITHDRAW },
                        enabled = goal.currentAmount > 0.0,
                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                    ) { Text("Retirar", style = MaterialTheme.typography.titleSmall) }
                    Button(
                        onClick = { moveKind = GoalMoveKind.CONTRIBUTE },
                        modifier = Modifier.weight(2f).heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Text("  Aportar", style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    ) { padding ->
        if (goal == null) return@Scaffold
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { GoalHero(goal, money) }
            item { GoalInfoRows(goal, zone, money) }
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text("Movimientos", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                movementsCount(state.movements.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (state.movements.isEmpty()) {
                            Text(
                                "Todavía no has movido dinero en esta meta.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        state.movements.forEach { movement ->
                            key(movement.id) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                MovementRow(movement, money, zone)
                            }
                        }
                    }
                }
            }
        }
    }

    val kind = moveKind
    if (kind != null && goal != null) {
        GoalMoveSheet(
            goal = goal,
            accounts = state.accounts,
            initialKind = kind,
            submitting = submitting,
            onDismiss = { moveKind = null },
            onConfirm = { selected, accountId, amount, note ->
                submitting = true
                viewModel.onIntent(
                    if (selected == GoalMoveKind.CONTRIBUTE) GoalDetailIntent.Contribute(accountId, amount, note)
                    else GoalDetailIntent.Withdraw(accountId, amount, note)
                )
            }
        )
    }

    if (showDelete && goal != null) {
        DeleteGoalDialog(
            goal = goal,
            accounts = state.accounts,
            money = money,
            onDismiss = { showDelete = false },
            onConfirm = { refundAccountId ->
                showDelete = false
                viewModel.onIntent(GoalDetailIntent.Delete(refundAccountId))
            }
        )
    }
}

@Composable
private fun DeleteGoalDialog(
    goal: Goal,
    accounts: List<Account>,
    money: (Double) -> String,
    onDismiss: () -> Unit,
    onConfirm: (refundAccountId: String?) -> Unit
) {
    val holdsMoney = goal.currentAmount > 0.0
    var refundId by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eliminar meta") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Se eliminará \"${goal.name}\" con sus movimientos.")
                if (holdsMoney) {
                    Text("La meta tiene ${money(goal.currentAmount)} guardados. ¿A qué cuenta vuelve el dinero?")
                    accounts.forEach { account ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .heightIn(min = 48.dp)
                                .clickable { refundId = account.id },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = refundId == account.id, onClick = { refundId = account.id })
                            Text(account.name, modifier = Modifier.weight(1f))
                            Text(money(account.balance), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(refundId) }, enabled = !holdsMoney || refundId != null) {
                Text("Eliminar", color = if (!holdsMoney || refundId != null) flowColors.expenseText else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun GoalHero(goal: Goal, money: (Double) -> String) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Ahorrado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    money(goal.currentAmount),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = goalColors.text
                )
                Text(
                    buildAnnotatedString {
                        if (goal.isReached) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = flowColors.incomeText)) { append("¡Meta lograda!") }
                        } else {
                            append("Te faltan ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)) {
                                append(money(goal.remaining))
                            }
                        }
                        append(" de ${money(goal.targetAmount)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            GoalRing(goal.progress, goalPercent(goal), goal.isReached)
        }
    }
}

@Composable
private fun GoalInfoRows(goal: Goal, zone: ZoneId, money: (Double) -> String) {
    val today = LocalDate.now(zone)
    val suggestion = goal.monthlySuggestion(today, zone)
    if (goal.deadline == null) return
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
            InfoRow(Icons.Default.CalendarMonth, "Fecha límite", goalDeadlineLabel(goal, today, zone), null)
            if (suggestion != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                InfoRow(Icons.Default.Schedule, "Para llegar a tiempo", "${money(suggestedAmount(suggestion))} / mes", goalColors.text)
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, valueColor: androidx.compose.ui.graphics.Color?) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = valueColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun MovementRow(movement: GoalMovement, money: (Double) -> String, zone: ZoneId) {
    val color = if (movement.isWithdrawal) MaterialTheme.colorScheme.onSurfaceVariant else goalColors.text
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (movement.isWithdrawal) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f) else goalColors.soft),
            contentAlignment = Alignment.Center
        ) {
            Text(if (movement.isWithdrawal) "−" else "+", color = color, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(formatDayDate(movement.createdAt, zone), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(movementDetail(movement), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(movementAmount(movement, money), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}
