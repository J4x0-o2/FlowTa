package com.j4x.flowta.feature.goals.presentation

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.j4x.flowta.core.presentation.LocalCurrencyCode
import com.j4x.flowta.core.presentation.components.AmountInput
import com.j4x.flowta.core.presentation.format.parseAmount
import com.j4x.flowta.feature.accounts.domain.model.Account
import com.j4x.flowta.feature.debts.presentation.amountInputText
import com.j4x.flowta.feature.debts.presentation.rememberMoney
import com.j4x.flowta.feature.goals.domain.model.Goal
import com.j4x.flowta.feature.goals.domain.model.monthlySuggestion
import java.time.LocalDate
import java.time.ZoneId

/** "Aportar / Retirar" sheet. Local to the goal detail screen (not a route). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalMoveSheet(
    goal: Goal,
    accounts: List<Account>,
    initialKind: GoalMoveKind,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (kind: GoalMoveKind, accountId: String, amount: Double, note: String?) -> Unit
) {
    val code = LocalCurrencyCode.current
    val money = rememberMoney()
    val zone = remember { ZoneId.systemDefault() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var kind by remember { mutableStateOf(initialKind) }
    var amountText by remember { mutableStateOf("") }
    var accountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
    var note by remember { mutableStateOf("") }

    val amount = parseAmount(amountText, code)
    val account = accounts.firstOrNull { it.id == accountId }
    val contributing = kind == GoalMoveKind.CONTRIBUTE
    val chips = moveChips(kind, goal, goal.monthlySuggestion(LocalDate.now(zone), zone))
    val preview = movePreview(kind, goal, amount ?: 0.0)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Only the content scrolls: the button stays reachable with the keyboard open or many accounts.
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MoveTabs(kind) { kind = it; amountText = "" }

                Column {
                    Text(
                        (if (contributing) "Aportar a " else "Retirar de ") + goal.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        buildAnnotatedString {
                            append("Ahorrado ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = goalColors.text)) { append(money(goal.currentAmount)) }
                            append(" de ${money(goal.targetAmount)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AmountInput(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = "Monto",
                    textStyle = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.fillMaxWidth()
                )

                if (chips.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        chips.forEach { chip ->
                            AmountChip("${chip.label} · ${money(chip.amount)}", amount == chip.amount) {
                                amountText = amountInputText(chip.amount, code)
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (contributing) "Sale de la cuenta" else "Entra a la cuenta", style = MaterialTheme.typography.labelLarge)
                    accounts.forEach { item ->
                        val selected = item.id == accountId
                        Surface(
                            onClick = { accountId = item.id },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selected, onClick = { accountId = item.id })
                                Text(item.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                                Text(money(item.balance), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Nota (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (contributing) "Después del aporte" else "Después del retiro", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = goalColors.text)) { append(money(preview.saved)) }
                                append(" · ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${preview.percent}% logrado") }
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirm(kind, accountId!!, amount!!, note.trim().ifEmpty { null }) },
                enabled = !submitting && canMove(kind, goal, account, amount),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
            ) {
                Text(if (contributing) "Guardar en la meta" else "Retirar a la cuenta")
            }
        }
    }
}

@Composable
private fun MoveTabs(kind: GoalMoveKind, onSelect: (GoalMoveKind) -> Unit) {
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
            listOf(GoalMoveKind.CONTRIBUTE to "Aportar", GoalMoveKind.WITHDRAW to "Retirar").forEach { (value, label) ->
                val selected = value == kind
                Surface(
                    onClick = { onSelect(value) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) goalColors.text else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AmountChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
    }
}
