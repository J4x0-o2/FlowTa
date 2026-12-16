package com.j4x.flowta.feature.backup.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupFiles
import com.j4x.flowta.feature.backup.domain.BackupRepository
import com.j4x.flowta.feature.backup.domain.OpenedBackup
import com.j4x.flowta.feature.backup.domain.RestoreBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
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
            is BackupIntent.RestoreSourcePicked -> intent.uri?.let(::read)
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
            val result = if (password == null) {
                Result.failure(IllegalStateException("The export was interrupted"))
            } else {
                backups.export(password.ifEmpty { null }).mapCatching { files.write(uri, it).getOrThrow() }
            }
            if (result.isFailure) files.discardIfEmpty(uri)
            show(
                if (result.isSuccess) {
                    BackupStep.Finished("Copia guardada", "Tus datos quedaron guardados en el archivo que elegiste.")
                } else {
                    BackupStep.Finished("No se pudo guardar la copia", "Inténtalo de nuevo o elige otra ubicación.")
                }
            )
        }
    }

    private fun read(uri: String) {
        show(BackupStep.Working(READING))
        viewModelScope.launch {
            files.read(uri)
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
                    BackupStep.Finished("Copia restaurada", "Tus datos ahora son los de la copia.")
                } else {
                    BackupStep.Finished("No se pudo restaurar la copia", "Tus datos actuales no cambiaron.")
                }
            )
        }
    }

    private fun showReadError(error: Throwable) {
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
        _state.value = BackupState(step)
    }

    private companion object {
        const val READING = "Leyendo la copia…"
    }
}
