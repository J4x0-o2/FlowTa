package com.j4x.flowta.feature.backup.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupFiles
import com.j4x.flowta.feature.backup.domain.BackupRepository
import com.j4x.flowta.feature.backup.domain.OpenedBackup
import com.j4x.flowta.feature.backup.domain.RestoreBackupUseCase
import com.j4x.flowta.feature.backup.domain.RestoreJournal
import com.j4x.flowta.feature.backup.domain.WriteResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/** Scoped to the activity: the flow must outlive the Settings sheet and a lock while a picker is open. */
@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backups: BackupRepository,
    private val files: BackupFiles,
    private val restoreBackup: RestoreBackupUseCase,
    private val journal: RestoreJournal,
    private val clock: Clock
) : ViewModel() {

    private val _state = MutableStateFlow(BackupState())
    val state = _state.asStateFlow()

    private val _effects = Channel<BackupEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    /** Password of the export waiting for its target; null when there is none, empty means no encryption. */
    private var exportPassword: String? = null
    private var restoreBytes: ByteArray? = null
    private var opened: OpenedBackup? = null

    init {
        journal.hasPrevious
            .onEach { available -> _state.update { it.copy(canUndoRestore = available) } }
            .launchIn(viewModelScope)
    }

    fun onIntent(intent: BackupIntent) {
        when (intent) {
            BackupIntent.StartExport -> show(BackupStep.ChoosePassword)
            is BackupIntent.PasswordChosen -> {
                exportPassword = intent.password
                show(null)
                _effects.trySend(BackupEffect.PickExportTarget("FlowTa-copia-${LocalDate.now(clock)}.json"))
            }
            is BackupIntent.ExportTargetPicked -> export(intent.uri)
            BackupIntent.StartRestore -> _effects.trySend(BackupEffect.PickRestoreSource)
            is BackupIntent.RestoreSourcePicked -> intent.uri?.let { uri -> load { files.read(uri) } }
            BackupIntent.StartUndoRestore -> load {
                runCatching { checkNotNull(journal.previous()) { "There is nothing to undo" } }
            }
            is BackupIntent.PasswordEntered -> open(intent.password)
            BackupIntent.ConfirmRestore -> restore()
            BackupIntent.Dismiss -> dismiss()
        }
    }

    private fun export(uri: String?) {
        val password = exportPassword
        exportPassword = null
        if (uri == null) return
        show(BackupStep.Working("Guardando la copia…"))
        viewModelScope.launch {
            // Android killed the app behind the picker and the password is gone: writing now could
            // silently save an unencrypted copy of data the user wanted protected.
            if (password == null) {
                files.discardIfEmpty(uri)
                show(exportFinished(WriteResult.Failed))
                return@launch
            }
            val result = backups.export(password.ifEmpty { null }).fold(
                onSuccess = { files.write(uri, it) },
                onFailure = {
                    Log.w(TAG, "Could not create the backup", it)
                    files.discardIfEmpty(uri)
                    WriteResult.Failed
                }
            )
            show(exportFinished(result))
        }
    }

    private fun exportFinished(result: WriteResult) = when (result) {
        WriteResult.Saved ->
            BackupStep.Finished("Copia guardada", "Comprobamos el archivo y tus datos quedaron completos.")
        WriteResult.SavedUnverified -> BackupStep.Finished(
            "Copia guardada sin comprobar",
            "El archivo se guardó, pero esa ubicación no dejó leerlo para comprobarlo. Ábrelo desde " +
                "Restaurar copia de seguridad para confirmar que está completo; puedes cancelar antes de reemplazar tus datos."
        )
        WriteResult.TargetNotEmpty -> BackupStep.Finished(
            "Ese archivo ya existe",
            "Para no arriesgar una copia anterior, FlowTa no reemplaza archivos. Guarda la copia con otro nombre."
        )
        WriteResult.Failed -> BackupStep.Finished(
            "No se pudo guardar la copia",
            "Si quedó un archivo con ese nombre, no lo uses. Inténtalo de nuevo o elige otra ubicación."
        )
    }

    private fun load(source: suspend () -> Result<ByteArray>) {
        show(BackupStep.Working(READING))
        viewModelScope.launch {
            source()
                .onSuccess { bytes ->
                    restoreBytes = bytes
                    openBytes(bytes, password = null)
                }
                .onFailure(::showReadError)
        }
    }

    private fun open(password: String) {
        val bytes = restoreBytes ?: return
        show(BackupStep.Working(READING))
        viewModelScope.launch { openBytes(bytes, password) }
    }

    private suspend fun openBytes(bytes: ByteArray, password: String?) {
        backups.open(bytes, password)
            .onSuccess {
                opened = it
                show(BackupStep.ConfirmRestore(it.summary))
            }
            .onFailure { error ->
                when (error) {
                    is BackupError.PasswordRequired -> show(BackupStep.EnterPassword(wasWrong = false))
                    is BackupError.WrongPassword -> show(BackupStep.EnterPassword(wasWrong = true))
                    else -> showReadError(error)
                }
            }
    }

    private fun restore() {
        val backup = opened ?: return
        forgetRestore()
        show(BackupStep.Working("Restaurando tus datos…"))
        viewModelScope.launch {
            show(
                if (restoreBackup(backup).isSuccess) {
                    BackupStep.Finished("Copia restaurada", "Comprobamos que tus datos son los de la copia. Si te equivocaste de archivo, puedes volver a los " +
                            "anteriores desde Ajustes, en Deshacer la última restauración.")
                } else {
                    BackupStep.Finished("No se pudo restaurar la copia", "Tus datos actuales no cambiaron.")
                }
            )
        }
    }

    private fun showReadError(error: Throwable) {
        Log.w(TAG, "Could not open the backup", error)
        forgetRestore()
        show(
            BackupStep.Finished(
                "No se pudo abrir la copia",
                when (error) {
                    is BackupError.InvalidFile -> "El archivo no es una copia de FlowTa o está dañado."
                    is BackupError.NewerVersion ->
                        "La copia se hizo con una versión más nueva de FlowTa. Actualiza la app e inténtalo de nuevo."
                    else -> "No se pudo leer el archivo. Revisa que siga disponible e inténtalo de nuevo."
                }
            )
        )
    }

    private fun dismiss() {
        if (_state.value.step is BackupStep.Working) return
        forgetRestore()
        show(null)
    }

    private fun forgetRestore() {
        restoreBytes = null
        opened = null
    }

    private fun show(step: BackupStep?) {
        _state.update { it.copy(step = step) }
    }

    private companion object {
        const val TAG = "Backup"
        const val READING = "Leyendo la copia…"
    }
}
