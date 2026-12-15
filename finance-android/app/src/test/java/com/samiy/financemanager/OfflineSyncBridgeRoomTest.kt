package com.samiy.financemanager

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.core.SyncTombstone
import com.samiy.financemanager.data.local.EncryptedCacheHelper
import com.samiy.financemanager.data.local.OfflineSyncBridge
import com.samiy.financemanager.data.model.Transaction
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class OfflineSyncBridgeRoomTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        OfflineSyncBridge.clearAllQueued(context)
        EncryptedCacheHelper.writePendingSyncJson(context, "")
    }

    @After
    fun tearDown() {
        OfflineSyncBridge.clearAllQueued(context)
        EncryptedCacheHelper.writePendingSyncJson(context, "")
    }

    @Test
    fun `legacy SharedPreferences queue migrates automatically into Room BatchSyncStateDao`() {
        val legacyState = PendingSyncState(
            dirtyTransactions = mutableListOf(
                """{"op":"add","syncId":"legacy-sync-100","type":"Expense","subCategory":"Metro","debitWithoutSign":45.0,"account":"SBI","date":"07/12/2026"}"""
            )
        )
        EncryptedCacheHelper.writePendingSyncJson(context, FinanceCoreJson.encode(legacyState))

        assertTrue(OfflineSyncBridge.hasBatchPending(context))
        assertEquals(1, OfflineSyncBridge.getPendingCount(context))

        val roomJson = OfflineSyncBridge.readBatchStateJsonRaw(context)
        assertFalse(roomJson.isNullOrBlank())
        assertTrue(roomJson!!.contains("legacy-sync-100"))
        assertTrue(EncryptedCacheHelper.readPendingSyncJson(context).isNullOrEmpty())

        val queuedItems = OfflineSyncBridge.getQueuedItems(context)
        assertEquals(1, queuedItems.size)
        assertTrue(queuedItems[0].summary.contains("Metro"))

        val deleteTx = Transaction().apply {
            id = -10L
            syncId = "legacy-sync-100"
        }
        OfflineSyncBridge.stageDeleteTransaction(context, deleteTx)
        assertFalse(OfflineSyncBridge.hasBatchPending(context))
    }

    @Test
    fun `googleAuthManager credentialManager flag tracks GOOGLE_WEB_CLIENT_ID config`() {
        val mgr = GoogleAuthManager.getInstance(context)
        assertEquals(BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank(), mgr.isCredentialManagerConfigured())
    }

    @Test
    fun `batch response from previous account does not clear pending state`() {
        OfflineSyncBridge.stageAddTransaction(
            context,
            """{"op":"add","syncId":"account-switch-1","type":"Expense","subCategory":"Coffee","debitWithoutSign":12.0,"account":"SBI","date":"07/12/2026"}""",
            "account-switch-1"
        )
        var accountChecks = 0
        var requestCount = 0

        val result = OfflineSyncBridge.flushBatchSync(
            context = context,
            ifRevision = null,
            force = false,
            executor = {
                requestCount += 1
                """{"status":"ok"}"""
            },
            isCurrentAccount = {
                accountChecks += 1
                accountChecks == 1
            }
        )

        assertEquals(1, requestCount)
        assertEquals(null, result)
        assertTrue(OfflineSyncBridge.hasBatchPending(context))
    }

    @Test
    fun `batch flush preserves mutations staged while request is in flight`() {
        OfflineSyncBridge.stageAddTransaction(
            context,
            """{"op":"add","syncId":"in-flight-1","type":"Expense","subCategory":"Coffee","debitWithoutSign":12.0,"account":"SBI","date":"07/12/2026"}""",
            "in-flight-1"
        )

        OfflineSyncBridge.flushBatchSync(
            context = context,
            ifRevision = null,
            force = false,
            executor = {
                OfflineSyncBridge.stageAddTransaction(
                    context,
                    """{"op":"add","syncId":"in-flight-2","type":"Expense","subCategory":"Taxi","debitWithoutSign":40.0,"account":"SBI","date":"07/12/2026"}""",
                    "in-flight-2"
                )
                """{"status":"ok"}"""
            },
            isCurrentAccount = { true }
        )

        val remaining = OfflineSyncBridge.getPendingStateSnapshot(context).dirtyTransactions
        assertEquals(1, remaining.size)
        assertEquals("in-flight-2", FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(remaining[0]), "syncId"))
    }

    @Test
    fun `discarding pending edit, tombstone, or raw action removes from queue and records flushedSyncIds`() {
        val tomb = SyncTombstone(entityType = "transaction", syncId = "sync-del-1", id = 88L, subCategory = "Fuel")
        OfflineSyncBridge.replacePendingState(
            context,
            PendingSyncState(
                dirtyTransactions = mutableListOf("""{"op":"edit","syncId":"sync-upd-1","type":"Expense","subCategory":"Food"}"""),
                tombstones = mutableListOf(tomb),
                rawActions = mutableListOf("""{"action":"addGoal","syncId":"sync-raw-1","goal":{"name":"Test"}}""")
            )
        )
        assertEquals(3, OfflineSyncBridge.getQueuedItems(context).size)

        assertTrue(OfflineSyncBridge.discardQueuedItem(context, "tx", 0))
        assertTrue(OfflineSyncBridge.discardQueuedItem(context, "tombstone", 0))
        assertTrue(OfflineSyncBridge.discardQueuedItem(context, "raw", 0))
        assertEquals(0, OfflineSyncBridge.getPendingCount(context))

        val flushed = EncryptedCacheHelper.readFlushedSyncIds(context)
        assertTrue(flushed.contains("tx:sync-upd-1"))
        assertTrue(flushed.contains("tomb:transaction:sync-del-1"))
        assertTrue(flushed.contains("act:addGoal:sync-raw-1"))
    }

    @Test
    fun `deleting unsynced local edited transaction clears queue without leaving negative tombstone`() {
        OfflineSyncBridge.stageEditTransaction(
            context,
            """{"op":"add","syncId":"sync-local-edited","type":"Expense","subCategory":"Snacks","id":-5}""",
            "sync-local-edited"
        )
        assertEquals(1, OfflineSyncBridge.getPendingCount(context))

        val deletedLocal = Transaction().apply {
            id = -5L
            syncId = "sync-local-edited"
        }
        OfflineSyncBridge.stageDeleteTransaction(context, deletedLocal)
        assertEquals(0, OfflineSyncBridge.getPendingCount(context))
        assertTrue(OfflineSyncBridge.getPendingStateSnapshot(context).isEmpty())
        assertTrue(EncryptedCacheHelper.readFlushedSyncIds(context).contains("tx:sync-local-edited"))
    }
}
