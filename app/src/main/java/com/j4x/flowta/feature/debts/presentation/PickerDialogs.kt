package com.j4x.flowta.feature.debts.presentation

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.time.ZoneId

/**
 * Date picker returning LOCAL-midnight millis (see [pickerMillisToLocalMillis]).
 * [minLocalMillis] disables earlier days when set.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtDatePickerDialog(
    initialLocalMillis: Long?,
    minLocalMillis: Long?,
    onPick: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val minPicker = remember(minLocalMillis) { minLocalMillis?.let { localMillisToPickerMillis(it, zone) } }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initialLocalMillis?.let { localMillisToPickerMillis(it, zone) },
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = minPicker == null || utcTimeMillis >= minPicker
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                enabled = state.selectedDateMillis != null,
                onClick = { state.selectedDateMillis?.let { onPick(pickerMillisToLocalMillis(it, zone)) } }
            ) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    ) {
        DatePicker(state = state)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtTimePickerDialog(initialMinuteOfDay: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    val state = rememberTimePickerState(
        initialHour = initialMinuteOfDay / 60,
        initialMinute = initialMinuteOfDay % 60,
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hora del aviso") },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onPick(state.hour * 60 + state.minute) }) { Text("Aceptar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
