package com.j4x.flowta.feature.backup.domain

/** What a backup holds, shown to the user before replacing their data. */
data class BackupSummary(
    val createdAt: Long,
    val accounts: Int,
    val transactions: Int,
    val transfers: Int,
    val goals: Int,
    val debts: Int
)

/** The preferences a backup carries. The app lock is left out: it belongs to the device. */
data class BackupPreferences(
    val theme: String,
    val currencyCode: String,
    val language: String,
    val includeGoalsInCapital: Boolean
)

/** A backup already read, decrypted and validated. */
interface OpenedBackup {
    val summary: BackupSummary
    val preferences: BackupPreferences
}

sealed class BackupError : Exception() {
    /** Not a FlowTa backup, or damaged. */
    class InvalidFile : BackupError()

    /** Written by a later version of FlowTa. */
    class NewerVersion : BackupError()

    class PasswordRequired : BackupError()

    /** Wrong password, or an encrypted file that was altered: they cannot be told apart. */
    class WrongPassword : BackupError()
}

/** Something was recorded after copying the data, for example an income from a connected app. */
class DataChangedException : Exception()

interface BackupRepository {
    /** Serializes all data; encrypted when [password] is not null. Fails unless the result reads back identical. */
    suspend fun export(password: String?): Result<ByteArray>

    /** Reads a backup without touching current data. Fails with a [BackupError]. */
    suspend fun open(bytes: ByteArray, password: String?): Result<OpenedBackup>

    /** Serializes an opened backup again, without a password. */
    suspend fun encode(backup: OpenedBackup): Result<ByteArray>

    /**
     * Atomically replaces every row with the ones in [backup], and checks that they were all stored
     * before making it permanent. All or nothing. Fails with [DataChangedException], changing nothing,
     * when current data is no longer the one in [previous]: replacing it would lose the difference.
     */
    suspend fun replaceData(backup: OpenedBackup, previous: OpenedBackup): Result<Unit>

    /** Whether the stored data is exactly the one in [backup]. */
    suspend fun currentDataMatches(backup: OpenedBackup): Boolean
}
