package com.j4x.flowta.feature.backup.presentation

import com.j4x.flowta.feature.backup.domain.BackupSummary

/** The dialog on screen; null while idle or while the system file picker is open. */
sealed interface BackupStep {
    data object ChoosePassword : BackupStep
    data class Working(val message: String) : BackupStep
    data class EnterPassword(val wasWrong: Boolean) : BackupStep
    data class ConfirmRestore(val summary: BackupSummary) : BackupStep
    data class Finished(val title: String, val message: String) : BackupStep
}

data class BackupState(
    val step: BackupStep? = null,
    /** The data replaced by the last restore is still available. */
    val canUndoRestore: Boolean = false
)

sealed interface BackupIntent {
    data object StartExport : BackupIntent

    /** An empty [password] exports without encryption. */
    data class PasswordChosen(val password: String) : BackupIntent

    /** [uri] is null when the user closed the picker. */
    data class ExportTargetPicked(val uri: String?) : BackupIntent
    data object StartRestore : BackupIntent
    data object StartUndoRestore : BackupIntent
    data class RestoreSourcePicked(val uri: String?) : BackupIntent
    data class PasswordEntered(val password: String) : BackupIntent
    data object ConfirmRestore : BackupIntent
    data object Dismiss : BackupIntent
}

sealed interface BackupEffect {
    data class PickExportTarget(val fileName: String) : BackupEffect
    data object PickRestoreSource : BackupEffect
}
