package com.j4x.flowta.feature.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.j4x.flowta.feature.backup.data.DocumentBackupFiles
import com.j4x.flowta.feature.backup.domain.WriteResult
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkAll
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.OutputStream

class DocumentBackupFilesTest {

    /** The document behind the uri; null once deleted. */
    private var stored: ByteArray? = ByteArray(0)
    private var failAfter = Int.MAX_VALUE
    private var lostBytes = 0
    private var readable = { true }

    private val uri = mockk<Uri>()
    private val resolver = mockk<ContentResolver> {
        every { openInputStream(uri) } answers {
            if (!readable()) throw IOException("offline")
            ByteArrayInputStream(stored)
        }
        every { openOutputStream(uri, any()) } answers { document() }
    }
    private val files = DocumentBackupFiles(mockk<Context> { every { contentResolver } returns resolver })
    private val backup = ByteArray(100) { it.toByte() }

    private fun document() = object : OutputStream() {
        private val buffer = ByteArrayOutputStream()
        override fun write(b: Int) {
            if (buffer.size() >= failAfter) throw IOException("disk full")
            buffer.write(b)
            stored = buffer.toByteArray()
        }
        override fun close() {
            stored = buffer.toByteArray().let { it.copyOf(it.size - lostBytes) }
        }
    }

    @Before
    fun setUp() {
        mockkStatic(Uri::class, DocumentsContract::class)
        every { Uri.parse(any()) } returns uri
        every { DocumentsContract.deleteDocument(resolver, uri) } answers { stored = null; true }
    }

    @After
    fun tearDown() = unmockkAll()

    @Test
    fun aCompleteCopy_isSaved() = runTest {
        assertEquals(WriteResult.Saved, files.write("uri", backup))
        assertArrayEquals(backup, stored)
    }

    @Test
    fun anExistingFile_isNeverTouched() = runTest {
        stored = byteArrayOf(1, 2, 3)
        assertEquals(WriteResult.TargetNotEmpty, files.write("uri", backup))
        assertArrayEquals(byteArrayOf(1, 2, 3), stored)
    }

    @Test
    fun aWriteThatFailsHalfway_leavesNoIncompleteCopy() = runTest {
        failAfter = 50
        assertEquals(WriteResult.Failed, files.write("uri", backup))
        assertNull(stored)
    }

    @Test
    fun aCopyStoredIncompleteWithoutAnyError_isDetected() = runTest {
        lostBytes = 1
        assertEquals(WriteResult.Failed, files.write("uri", backup))
        assertNull(stored)
    }

    @Test
    fun aCopyThatCannotBeReadBack_isKept_butReportedAsUnverified() = runTest {
        var reads = 0
        readable = { reads++ == 0 } // only the check that the document is empty
        assertEquals(WriteResult.SavedUnverified, files.write("uri", backup))
        assertArrayEquals(backup, stored)
    }

    @Test
    fun aNewDocumentThatTheProviderServesLate_isStillWritten() = runTest {
        var reads = 0
        readable = { reads++ >= 2 }
        assertEquals(WriteResult.Saved, files.write("uri", backup))
        assertArrayEquals(backup, stored)
    }

    @Test
    fun aDocumentOfUnknownContent_isNotWritten() = runTest {
        stored = byteArrayOf(1, 2, 3)
        readable = { false }
        assertEquals(WriteResult.Failed, files.write("uri", backup))
        assertArrayEquals(byteArrayOf(1, 2, 3), stored)
    }
}
