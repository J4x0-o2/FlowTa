package com.j4x.flowta.feature.debts.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId

private enum class ReminderDialog { DATE, TIME }

/** Read-only field that opens a picker when tapped. */
@Composable
fun PickerField(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            enabled = false,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            trailingIcon = trailing,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
        Box(modifier = Modifier.matchParentSize().clickable(onClick = onClick))
    }
}

/** Frequency pills, day / date input, time and the "Te aviso ..." confirmation line. */
@Composable
fun ReminderEditor(form: ReminderForm, onChange: (ReminderForm) -> Unit, modifier: Modifier = Modifier) {
    val zone = remember { ZoneId.systemDefault() }
    val now = remember(form) { Instant.now() }
    var dialog by remember { mutableStateOf<ReminderDialog?>(null) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                ReminderKind.ONCE to "Una vez",
                ReminderKind.WEEKLY to "Semanal",
                ReminderKind.MONTHLY to "Mensual"
            ).forEach { (kind, label) ->
                val selected = form.kind == kind
                Surface(
                    onClick = { onChange(form.copy(kind = kind)) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (form.kind) {
            ReminderKind.WEEKLY -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..7).forEach { day ->
                    val selected = form.dayOfWeek == day
                    Surface(
                        onClick = { onChange(form.copy(dayOfWeek = day)) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        modifier = Modifier.weight(1f).height(40.dp)
                    ) {
                        Box(contentAlignment = androidx.compose.ui.Alignment.Center) {
                            Text(
                                shortDayName(day).replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            ReminderKind.MONTHLY -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = form.dayOfMonthText,
                    onValueChange = { onChange(form.withDayOfMonthText(it)) },
                    label = { Text("Día del mes") },
                    placeholder = { Text("1 - 31") },
                    singleLine = true,
                    isError = form.dayOfMonthText.isNotEmpty() && form.toReminder() == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                TimeField(form, { dialog = ReminderDialog.TIME }, Modifier.weight(1f))
            }

            ReminderKind.ONCE -> PickerField(
                label = "Fecha del aviso",
                value = form.onceDateMillis?.let { formatDate(it, zone) } ?: "",
                placeholder = "Elegir fecha",
                onClick = { dialog = ReminderDialog.DATE },
                trailing = { Icon(Icons.Default.CalendarMonth, contentDescription = null) }
            )
        }

        if (form.kind != ReminderKind.MONTHLY) TimeField(form, { dialog = ReminderDialog.TIME }, Modifier.fillMaxWidth())

        form.summary(zone, now)?.let { summary ->
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)) {
                Text(
                    reminderConfirmation(summary),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        } ?: if (form.kind == ReminderKind.ONCE && form.onceDateMillis != null) {
            Text(
                "Esa fecha y hora ya pasaron",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Start
            )
        } else Unit
    }

    when (dialog) {
        ReminderDialog.DATE -> DebtDatePickerDialog(
            initialLocalMillis = form.onceDateMillis,
            minLocalMillis = System.currentTimeMillis(),
            onPick = { onChange(form.copy(onceDateMillis = it)); dialog = null },
            onDismiss = { dialog = null }
        )
        ReminderDialog.TIME -> DebtTimePickerDialog(
            initialMinuteOfDay = form.minuteOfDay,
            onPick = { onChange(form.copy(minuteOfDay = it)); dialog = null },
            onDismiss = { dialog = null }
        )
        null -> Unit
    }
}

@Composable
private fun TimeField(form: ReminderForm, onClick: () -> Unit, modifier: Modifier) {
    PickerField(
        label = "Hora",
        value = formatMinute(form.minuteOfDay),
        placeholder = "",
        onClick = onClick,
        modifier = modifier,
        trailing = { Icon(Icons.Default.Schedule, contentDescription = null) }
    )
}

private fun reminderConfirmation(summary: ReminderSummary): AnnotatedString = buildAnnotatedString {
    append("Te aviso ")
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(summary.schedule) }
    append(confirmationTail(summary))
}
