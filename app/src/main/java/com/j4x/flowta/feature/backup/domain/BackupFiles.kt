package com.j4x.flowta.feature.backup.domain

/** The document the user picked, wherever it lives (phone, Drive or any other provider). */
interface BackupFiles {
    suspend fun read(uri: String): Result<ByteArray>
    suspend fun write(uri: String, bytes: ByteArray): Result<Unit>

    /** Deletes the document only when it is empty: the picker creates it before anything is written. */
    suspend fun discardIfEmpty(uri: String)
}
