package com.mebudget.app.widget

import com.mebudget.app.data.local.TransactionEntity
import com.mebudget.app.domain.entry.SaveEntryResult
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickLogSubmitterTest {

    @Test
    fun concurrentDoubleTapSavesOnlyOnce() = runBlocking {
        val calls = AtomicInteger(0)
        val submitter = QuickLogSubmitter { input ->
            calls.incrementAndGet()
            delay(40L)
            SaveEntryResult.Saved.Transaction(
                TransactionEntity(
                    id = 1,
                    type = "EXPENSE",
                    amount = 450.0,
                    currencyCode = "PKR",
                    categoryId = 1,
                    rawText = input,
                    note = input,
                    timestamp = 1L
                )
            )
        }

        val results = listOf(
            async { submitter.submit("450 lunch") },
            async { submitter.submit("450 lunch") },
            async { submitter.submit("450 lunch") }
        ).awaitAll()

        assertEquals(1, calls.get())
        assertEquals(1, results.count { it is SaveEntryResult.Saved })
        assertEquals(2, results.count { it == null })
        assertNull(submitter.submit("450 lunch"))
        assertEquals(1, calls.get())
    }

    @Test
    fun allowsRetryAfterNoAmount() = runBlocking {
        val calls = AtomicInteger(0)
        val submitter = QuickLogSubmitter { input ->
            val count = calls.incrementAndGet()
            if (count == 1) {
                SaveEntryResult.NoAmount
            } else {
                SaveEntryResult.Saved.Transaction(
                    TransactionEntity(
                        id = 2,
                        type = "EXPENSE",
                        amount = 300.0,
                        currencyCode = "PKR",
                        categoryId = null,
                        rawText = input,
                        note = input,
                        timestamp = 2L
                    )
                )
            }
        }

        assertEquals(SaveEntryResult.NoAmount, submitter.submit("lunch"))
        assertTrue(submitter.submit("300 lunch") is SaveEntryResult.Saved.Transaction)
        assertEquals(2, calls.get())
    }
}
