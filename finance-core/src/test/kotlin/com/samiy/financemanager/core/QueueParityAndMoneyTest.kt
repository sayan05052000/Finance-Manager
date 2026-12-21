package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueParityAndMoneyTest {

    @Test
    fun moneyValueClass_eliminatesFloatingPointDriftAcrossSums() {
        var total = Money.ZERO
        repeat(10) {
            total += Money.fromRupees(0.1)
        }
        assertEquals(100L, total.paise)
        assertEquals(1.0, total.toRupees(), 0.0)

        val diff = Money.fromRupees(1250.75) - Money.fromRupees(500.75)
        assertEquals(75000L, diff.paise)
        assertEquals(750.0, diff.toRupees(), 0.0)
        assertTrue((-diff).isNegative)
        assertFalse(Money.ZERO.isPositive)
    }

    @Test
    fun syncProtocol_deduplicatesAndPreservesPairedDestinationSyncIds() {
        val srcId = SyncProtocol.newSyncId()
        val dstId = SyncProtocol.destinationSyncId(srcId)
        assertTrue(SyncProtocol.isDestinationSyncId(dstId))
        assertEquals(srcId, SyncProtocol.sourceSyncIdForDestination(dstId))

        val raw1 = SyncProtocol.ensureMutationId("""{"syncId":"$srcId","debit":100}""")
        val raw2 = SyncProtocol.ensureMutationId(raw1)
        assertEquals(raw1, raw2)
        assertEquals(SyncProtocol.txFlushToken(raw1), SyncProtocol.txFlushToken(raw2))
        assertEquals("tx:$srcId", SyncProtocol.transactionItemId(raw1))
    }

    @Test
    fun httpDefaults_defineSafeNoCacheHeadersAndPostReadTimeout() {
        assertTrue(HttpDefaults.POST_READ_TIMEOUT_SECONDS >= HttpDefaults.READ_TIMEOUT_SECONDS)
        assertTrue(HttpDefaults.NO_CACHE_HEADERS.containsKey("Cache-Control"))
        assertEquals("X-Api-Secret", HttpDefaults.HEADER_API_SECRET)
        assertTrue(HttpDefaults.JSON_CONTENT_TYPE.contains("application/json"))
    }
}
