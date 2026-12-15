package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncProtocolTest {

    @Test
    fun `pendingSyncState roundTrips cleanly via FinanceCoreJson`() {
        val state = PendingSyncState(
            dirtyTransactions = mutableListOf(
                """{"op":"add","syncId":"sync-123456","type":"Expense","subCategory":"Coffee","debitWithoutSign":120.0,"account":"PNB","date":"07/12/2026"}"""
            ),
            tombstones = mutableListOf(
                SyncTombstone(
                    entityType = "transaction",
                    syncId = "sync-999999",
                    id = 42L,
                    subCategory = "Cab",
                    date = "06/12/2026"
                )
            ),
            rawActions = mutableListOf(
                """{"action":"addGoal","goal":{"name":"Emergency","targetAmount":100000}}"""
            )
        )

        val encoded = FinanceCoreJson.encode(state)
        val decoded = FinanceCoreJson.decodeOrNull<PendingSyncState>(encoded)
        assertNotNull(decoded)
        assertEquals(3, decoded!!.totalPendingCount())
        assertEquals("sync-999999", decoded.tombstones[0].syncId)
        assertEquals(42L, decoded.tombstones[0].id)

        val items = SyncProtocol.describePendingState(decoded)
        assertEquals(3, items.size)
        assertTrue(items[0].summary.contains("ADD Expense"))
        assertTrue(items[1].summary.contains("DELETE Row #42"))
        assertTrue(items[2].summary.contains("Emergency"))

        val payloadJson = SyncProtocol.buildBatchPushAndPullPayload(
            dirtyTxJsonList = decoded.dirtyTransactions,
            tombstones = decoded.tombstones,
            rawActionsJsonList = decoded.rawActions,
            ifRevision = "rev-99",
            force = false,
            sinceYear = 2025
        )
        val parsed = FinanceCoreJson.parseObjectOrNull(payloadJson)!!
        assertEquals("batchPushAndPull", FinanceCoreJson.str(parsed, "action"))
        assertEquals("rev-99", FinanceCoreJson.str(parsed, "ifRevision"))
        assertFalse(FinanceCoreJson.bool(parsed, "force", true))
        assertEquals(1, FinanceCoreJson.arr(parsed, "dirtyTransactions")?.size)
        assertEquals(1, FinanceCoreJson.arr(parsed, "tombstones")?.size)
        assertEquals(1, FinanceCoreJson.arr(parsed, "rawActions")?.size)
    }

    @Test
    fun `encodeMap converts nested kotlin maps cleanly without Gson`() {
        val raw = FinanceCoreJson.encodeMap(
            mapOf(
                "action" to "addMutualFundTransaction",
                "units" to 12.5,
                "nested" to mapOf("schemeName" to "Parag Parikh", "isRedeem" to false)
            )
        )
        val obj = FinanceCoreJson.parseObjectOrNull(raw)!!
        assertEquals("addMutualFundTransaction", FinanceCoreJson.str(obj, "action"))
        assertEquals(12.5, FinanceCoreJson.num(obj, "units"), 0.001)
        val nested = FinanceCoreJson.obj(obj, "nested")!!
        assertEquals("Parag Parikh", FinanceCoreJson.str(nested, "schemeName"))
        assertFalse(FinanceCoreJson.bool(nested, "isRedeem", true))
    }

    @Test
    fun `removeQueuedItemWithId deletes pending tx, tombstone, and raw action and prevents peer resurrection`() {
        val state = PendingSyncState(
            dirtyTransactions = mutableListOf(
                """{"op":"edit","syncId":"sync-edit-100","type":"Expense","subCategory":"Food","debitWithoutSign":250.0}"""
            ),
            tombstones = mutableListOf(
                SyncTombstone(entityType = "transaction", syncId = "sync-del-200", id = 77L, subCategory = "Fuel")
            ),
            rawActions = mutableListOf(
                """{"action":"addGoal","syncId":"sync-goal-300","goal":{"name":"Trip"}}"""
            )
        )

        val remoteCopy = PeerSyncBundle(
            deviceId = "peer-remote",
            pendingState = PendingSyncState(
                dirtyTransactions = state.dirtyTransactions.toMutableList(),
                tombstones = state.tombstones.toMutableList(),
                rawActions = state.rawActions.toMutableList()
            ),
            databaseJson = "{}"
        )

        val removedTxId = SyncProtocol.removeQueuedItemWithId(state, "tx", 0)
        val removedTombId = SyncProtocol.removeQueuedItemWithId(state, "tombstone", 0)
        val removedRawId = SyncProtocol.removeQueuedItemWithId(state, "raw", 0)

        assertEquals("tx:sync-edit-100", removedTxId)
        assertEquals("tomb:transaction:sync-del-200", removedTombId)
        assertEquals("act:addGoal:sync-goal-300", removedRawId)
        assertTrue(state.isEmpty())

        val localBundle = PeerSyncBundle(
            deviceId = "local-dev",
            flushedSyncIds = listOfNotNull(removedTxId, removedTombId, removedRawId),
            pendingState = state,
            databaseJson = "{}"
        )
        val merged = PeerSyncProtocol.mergeBundles(localBundle, remoteCopy)
        assertTrue(merged.mergedPendingState.isEmpty())
    }

    @Test
    fun `re-edited tx and repeated rawActions with mutationId survive peer merge despite prior flush`() {
        val rawEdit1 = SyncProtocol.ensureMutationId(
            """{"op":"edit","syncId":"sync-reedit-1","type":"Expense","subCategory":"Food","debitWithoutSign":100.0,"syncUpdatedAt":"2026-12-10T10:00:00Z"}"""
        )
        val rawAct1 = SyncProtocol.ensureMutationId(
            """{"action":"updateSipStatus","fundName":"Nifty 50","targetMonth":"current","status":"Paid"}"""
        )
        val firstFlushed = SyncProtocol.collectFlushTokens(
            PendingSyncState(
                dirtyTransactions = mutableListOf(rawEdit1),
                rawActions = mutableListOf(rawAct1)
            )
        ).toList() + "tx:sync-reedit-1" // even legacy tx token from initial add

        // User edits the same synced transaction again and runs the same action in next cycle
        val rawEdit2 = SyncProtocol.ensureMutationId(
            """{"op":"edit","syncId":"sync-reedit-1","type":"Expense","subCategory":"Food","debitWithoutSign":250.0,"syncUpdatedAt":"2026-12-15T10:00:00Z"}"""
        )
        val rawAct2 = SyncProtocol.ensureMutationId(
            """{"action":"updateSipStatus","fundName":"Nifty 50","targetMonth":"current","status":"Paid"}"""
        )
        val localBundle = PeerSyncBundle(
            deviceId = "local-dev",
            flushedSyncIds = firstFlushed,
            pendingState = PendingSyncState(
                dirtyTransactions = mutableListOf(rawEdit2),
                rawActions = mutableListOf(rawAct2)
            ),
            databaseJson = "{}"
        )
        val remoteStale = PeerSyncBundle(
            deviceId = "remote-peer",
            flushedSyncIds = firstFlushed,
            pendingState = PendingSyncState(),
            databaseJson = "{}"
        )

        val merged = PeerSyncProtocol.mergeBundles(localBundle, remoteStale)
        assertEquals(1, merged.mergedPendingState.dirtyTransactions.size)
        assertEquals(1, merged.mergedPendingState.rawActions.size)
    }

    @Test
    fun `removeSentItems clears flushed items while preserving mid-flight staged mutations`() {
        val txSent = SyncProtocol.ensureMutationId("""{"op":"add","syncId":"sync-sent-1"}""")
        val txMidFlight = SyncProtocol.ensureMutationId("""{"op":"add","syncId":"sync-inflight-2"}""")
        val actMidFlight = SyncProtocol.ensureMutationId("""{"action":"markCreditCardPaid","cardName":"Amex"}""")

        val sentSnapshot = PendingSyncState(dirtyTransactions = mutableListOf(txSent))
        val currentLive = PendingSyncState(
            dirtyTransactions = mutableListOf(txSent, txMidFlight),
            rawActions = mutableListOf(actMidFlight)
        )

        val remaining = SyncProtocol.removeSentItems(currentLive, sentSnapshot)
        assertEquals(1, remaining.dirtyTransactions.size)
        assertEquals("sync-inflight-2", FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(remaining.dirtyTransactions[0]), "syncId"))
        assertEquals(1, remaining.rawActions.size)
    }
}
