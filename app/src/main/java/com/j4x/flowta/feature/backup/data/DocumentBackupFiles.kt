package com.j4x.flowta.feature.backup.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.j4x.flowta.feature.backup.domain.BackupError
import com.j4x.flowta.feature.backup.domain.BackupFiles
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import javax.inject.Inject

class DocumentBackupFiles @Inject constructor(
    @ApplicationContext private val context: Context
) : BackupFiles {

    override suspend fun read(uri: String): Result<ByteArray> = inBackground {
        openInput(uri).use { it.readAtMost(MAX_BYTES) }
    }

    override suspend fun write(uri: String, bytes: ByteArray): Result<Unit> = inBackground {
        // "t" truncates: picking an existing, longer file must not leave its tail behind.
        val output = context.contentResolver.openOutputStream(Uri.parse(uri), "wt")
            ?: throw IOException("The provider returned no output stream")
        output.use { it.write(bytes) }
    }

    override suspend fun discardIfEmpty(uri: String) {
        inBackground {
            val isEmpty = openInput(uri).use { it.read() == -1 }
            if (isEmpty) DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(uri))
        }.onFailure { Log.w("BackupFiles", "Could not discard the empty document", it) }
    }

    private fun openInput(uri: String): InputStream =
        context.contentResolver.openInputStream(Uri.parse(uri))
            ?: throw IOException("The provider returned no input stream")

    private fun InputStream.readAtMost(limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val count = read(buffer)
            if (count == -1) return output.toByteArray()
            output.write(buffer, 0, count)
            if (output.size() > limit) throw BackupError.InvalidFile()
        }
    }

    private suspend fun <T> inBackground(block: () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private companion object {
        /** Far above any real backup; picking a video by mistake must not exhaust the memory. */
        const val MAX_BYTES = 50 * 1024 * 1024
    }
}
