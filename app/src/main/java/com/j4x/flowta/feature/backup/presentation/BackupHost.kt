package com.j4x.flowta.feature.backup.presentation

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.j4x.flowta.feature.backup.domain.BackupSummary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Registers the system file pickers. Must stay composed while the app is locked: otherwise a lock
 * that happens behind an open picker would lose the document the user chooses.
 */
@Composable
fun BackupPickers(viewModel: BackupViewModel) {
    val context = LocalContext.current
    val createDocument = rememberLauncherForActivityResult(CreateDocument("application/json")) {
        viewModel.onIntent(BackupIntent.ExportTargetPicked(it?.toString()))
    }
    val openDocument = rememberLauncherForActivityResult(OpenDocument()) {
        viewModel.onIntent(BackupIntent.RestoreSourcePicked(it?.toString()))
    }
    LaunchedEffect(viewModel) {
        viewModel.effects.collect { effect ->
            try {
                when (effect) {
                    is BackupEffect.PickExportTarget -> createDocument.launch(effect.fileName)
                    // Any type: cloud providers do not always report JSON files as such.
                    BackupEffect.PickRestoreSource -> openDocument.launch(arrayOf("*/*"))
                }
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Este teléfono no tiene un selector de archivos", Toast.LENGTH_LONG).show()
            }
        }
    }
}

@Composable
fun BackupDialogs(viewModel: BackupViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dismiss = { viewModel.onIntent(BackupIntent.Dismiss) }
    when (val step = state.step) {
        null -> Unit
        BackupStep.ChoosePassword -> ChoosePasswordDialog(
            onContinue = { viewModel.onIntent(BackupIntent.PasswordChosen(it)) },
            onDismiss  = dismiss
        )
        is BackupStep.Working -> WorkingDialog(step.message)
        is BackupStep.EnterPassword -> EnterPasswordDialog(
            wasWrong   = step.wasWrong,
            onContinue = { viewModel.onIntent(BackupIntent.PasswordEntered(it)) },
            onDismiss  = dismiss
        )
        is BackupStep.ConfirmRestore -> ConfirmRestoreDialog(
            summary   = step.summary,
            onConfirm = { viewModel.onIntent(BackupIntent.ConfirmRestore) },
            onDismiss = dismiss
        )
        is BackupStep.Finished -> AlertDialog(
            onDismissRequest = dismiss,
            title = { Text(step.title) },
            text = { Text(step.message) },
            confirmButton = { TextButton(onClick = dismiss) { Text("Aceptar") } }
        )
    }
}

@Composable
private fun ChoosePasswordDialog(onContinue: (String) -> Unit, onDismiss: () -> Unit) {
    // Not saveable on purpose: saved state is written to disk.
    var password by remember { mutableStateOf("") }
    var repeated by remember { mutableStateOf("") }
    val mismatch = repeated.isNotEmpty() && repeated != password
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exportar copia de seguridad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Puedes proteger la copia con una contraseña. Si la dejas vacía, cualquiera que tenga el archivo podrá leer tus datos.")
                PasswordField(password, { password = it }, "Contraseña (opcional)")
                if (password.isNotEmpty()) {
                    PasswordField(
                        repeated, { repeated = it }, "Repite la contraseña",
                        error = if (mismatch) "Las contraseñas no coinciden" else null
                    )
                    Text(
                        "Si olvidas la contraseña, no habrá forma de recuperar esta copia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onContinue(password) },
                enabled = password.isEmpty() || password == repeated
            ) { Text("Elegir dónde guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun EnterPasswordDialog(wasWrong: Boolean, onContinue: (String) -> Unit, onDismiss: () -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Copia protegida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escribe la contraseña con la que guardaste esta copia.")
                PasswordField(
                    password, { password = it }, "Contraseña",
                    error = if (wasWrong) "Contraseña incorrecta o archivo dañado" else null
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onContinue(password) }, enabled = password.isNotEmpty()) { Text("Abrir") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun PasswordField(value: String, onChange: (String) -> Unit, label: String, error: String? = null) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ConfirmRestoreDialog(summary: BackupSummary, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Restaurar esta copia?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Copia del ${formatDate(summary.createdAt)}:")
                Text(
                    "• Cuentas: ${summary.accounts}\n• Movimientos: ${summary.transactions}\n" +
                        "• Transferencias: ${summary.transfers}\n• Metas: ${summary.goals}\n• Deudas: ${summary.debts}"
                )
                Text(
                    "Reemplazará todos los datos que tienes ahora en FlowTa. Antes guardaremos una copia de ellos en este " +
                        "teléfono, por si quieres volver atrás.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Reemplazar mis datos", color = MaterialTheme.colorScheme.error) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun WorkingDialog(message: String) {
    AlertDialog(
        onDismissRequest = {},
        text = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
                Text(message)
            }
        },
        confirmButton = {}
    )
}

private fun formatDate(millis: Long): String =
    DateTimeFormatter.ofPattern("d 'de' MMMM 'de' yyyy, h:mm a", Locale("es", "CO"))
        .format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()))
