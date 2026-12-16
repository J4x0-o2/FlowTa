package com.j4x.flowta.feature.settings.presentation

import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Savings
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.j4x.flowta.R
import com.j4x.flowta.feature.backup.presentation.BackupIntent
import com.j4x.flowta.feature.backup.presentation.BackupViewModel
import com.j4x.flowta.feature.lock.authenticate
import com.j4x.flowta.feature.lock.findActivity
import com.j4x.flowta.feature.lock.isDeviceSecure
import com.j4x.flowta.feature.settings.domain.model.AppTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    onDismiss: () -> Unit,
    onDataReset: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    // The activity's instance: MainActivity hosts its pickers and dialogs.
    backupViewModel: BackupViewModel = hiltViewModel(LocalContext.current.findActivity() as ComponentActivity)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backupState by backupViewModel.state.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is SettingsEffect.DataReset -> {
                    if (effect.undoCopyLeft) {
                        Toast.makeText(
                            context,
                            "Se borraron tus datos, pero no la copia de la última restauración. Vuelve a intentarlo.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    onDataReset()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Configuración", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "APARIENCIA",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.DarkMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Tema oscuro",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = prefs.theme == AppTheme.DARK,
                        onCheckedChange = { isDark ->
                            viewModel.onIntent(
                                SettingsIntent.SetTheme(
                                    if (isDark) AppTheme.DARK.name else AppTheme.LIGHT.name
                                )
                            )
                        }
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Icon(
                    Icons.Default.AttachMoney,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    "MONEDA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }

            val currencies = listOf(
                "COP" to "COP — Peso colombiano",
                "USD" to "USD — Dólar estadounidense",
                "EUR" to "EUR — Euro"
            )

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    currencies.forEachIndexed { index, (code, label) ->
                        val isActive = prefs.currencyCode == code
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (isActive) Modifier.background(MaterialTheme.colorScheme.primary)
                                    else Modifier
                                )
                                .clickable { viewModel.onIntent(SettingsIntent.SetCurrency(code)) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (isActive) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurface
                            )
                            if (isActive) {
                                Text(
                                    "✓ Activa",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        if (index < currencies.size - 1) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            Text(
                "METAS",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = prefs.includeGoalsInCapital,
                            role = Role.Switch,
                            onValueChange = { viewModel.onIntent(SettingsIntent.SetIncludeGoalsInCapital(it)) }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Savings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Incluir metas en el Capital Total", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Si lo apagas, el Capital Total y el balance del inicio muestran solo lo de tus cuentas. " +
                                "Lo ahorrado en metas se sigue viendo en Mis Metas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    // The whole row toggles; the switch only mirrors the state.
                    Switch(checked = prefs.includeGoalsInCapital, onCheckedChange = null)
                }
            }

            Spacer(Modifier.height(20.dp))

            SectionTitle("SEGURIDAD")
            AppLockCard(
                enabled  = prefs.appLockEnabled,
                onChange = { viewModel.onIntent(SettingsIntent.SetAppLock(it)) }
            )

            Spacer(Modifier.height(20.dp))

            SectionTitle("DATOS")
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Column {
                    ActionRow(
                        icon        = Icons.Default.SaveAlt,
                        title       = "Exportar copia de seguridad",
                        description = "Guarda todos tus datos en un archivo, donde tú elijas.",
                        onClick     = { backupViewModel.onIntent(BackupIntent.StartExport) }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ActionRow(
                        icon        = Icons.Default.Restore,
                        title       = "Restaurar copia de seguridad",
                        description = "Reemplaza tus datos actuales por los de un archivo.",
                        onClick     = { backupViewModel.onIntent(BackupIntent.StartRestore) }
                    )
                    if (backupState.canUndoRestore) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        ActionRow(
                            icon        = Icons.AutoMirrored.Filled.Undo,
                            title       = "Deshacer la última restauración",
                            description = "Vuelve a los datos que tenías antes de restaurar.",
                            onClick     = { backupViewModel.onIntent(BackupIntent.StartUndoRestore) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            Surface(
                onClick = { viewModel.onIntent(SettingsIntent.OpenResetAll) },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.DeleteForever,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Borrar todos los datos",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            SectionTitle("ACERCA DE")
            AboutCard()
        }
    }

    if (state.showResetAll) {
        ResetAllDialog(
            confirmation = state.resetConfirmation,
            canConfirm   = state.canConfirmResetAll,
            isResetting  = state.isResetting,
            error        = state.resetError,
            onChange     = { viewModel.onIntent(SettingsIntent.ResetConfirmationChanged(it)) },
            onConfirm    = { viewModel.onIntent(SettingsIntent.ConfirmResetAll) },
            onDismiss    = { viewModel.onIntent(SettingsIntent.DismissResetAll) }
        )
    }
}

/** A tappable row of the Settings cards. */
@Composable
private fun ActionRow(icon: ImageVector, title: String, description: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
private fun AppLockCard(enabled: Boolean, onChange: (Boolean) -> Unit) {
    val activity = LocalContext.current.findActivity()
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(value = enabled, role = Role.Switch) { enable ->
                    if (activity.isDeviceSecure()) {
                        val title = if (enable) "Activar el bloqueo de FlowTa" else "Desactivar el bloqueo de FlowTa"
                        activity.authenticate(title) { if (it) onChange(enable) }
                    } else {
                        Toast.makeText(
                            activity,
                            "Primero configura un PIN, patrón o huella en los ajustes del teléfono",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Bloqueo de la app", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Pide tu huella o el PIN del teléfono al abrir FlowTa y al volver después de un minuto.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = null)
        }
    }
}

/** The version; tapping it reveals who made FlowTa and where its code lives. */
@Composable
private fun AboutCard() {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    var open by rememberSaveable { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { open = !open }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Versión", style = MaterialTheme.typography.bodyLarge)
                Text(
                    version,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
            AnimatedVisibility(visible = open) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.Black)) {
                        Icon(
                            painterResource(R.drawable.ic_launcher_foreground),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Column {
                        Text("Hecho por J4x", style = MaterialTheme.typography.titleSmall)
                        Text(
                            REPO_LABEL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { uriHandler.openUri(REPO_URL) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

private const val REPO_LABEL = "github.com/J4x0-o2/FlowTa"
private const val REPO_URL = "https://$REPO_LABEL"

@Composable
private fun ResetAllDialog(
    confirmation: String,
    canConfirm: Boolean,
    isResetting: Boolean,
    error: String?,
    onChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Borrar todos los datos?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Esta acción no se puede deshacer. Se borrará todo y la app quedará como recién instalada:")
                Text(
                    "• Cuentas\n• Movimientos y transferencias\n• Metas y aportes\n" +
                        "• Categorías personalizadas\n• Preferencias de tema, moneda y bloqueo",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value         = confirmation,
                    onValueChange = onChange,
                    label         = { Text("Escribe $RESET_CONFIRMATION_WORD para confirmar") },
                    singleLine    = true,
                    enabled       = !isResetting,
                    isError       = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier      = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = canConfirm) {
                Text("Borrar todo", color = MaterialTheme.colorScheme.error.copy(alpha = if (canConfirm) 1f else 0.4f))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isResetting) { Text("Cancelar") }
        }
    )
}
