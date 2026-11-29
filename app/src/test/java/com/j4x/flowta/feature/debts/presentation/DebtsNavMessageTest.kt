package com.j4x.flowta.feature.debts.presentation

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DebtsNavMessageTest {

    @Test
    fun pendingMessages_emitsEachMessageOnceAndClearsIt() = runTest {
        val handle = SavedStateHandle()
        handle[DEBTS_MESSAGE_KEY] = "Deuda eliminada"

        handle.pendingMessages().test {
            assertEquals("Deuda eliminada", awaitItem())
            assertNull(handle.get<String>(DEBTS_MESSAGE_KEY))

            handle[DEBTS_MESSAGE_KEY] = "Deuda guardada"
            assertEquals("Deuda guardada", awaitItem())
            expectNoEvents()
        }
    }
}
