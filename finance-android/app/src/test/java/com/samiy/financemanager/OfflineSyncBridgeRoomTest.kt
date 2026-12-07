package com.samiy.financemanager

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.samiy.financemanager.auth.GoogleAuthManager
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.PendingSyncState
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
}
