package com.samiy.financemanager.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceCoreMathTest {

    @Test
    fun cycleSixthToFifth_matchesRules() {
        assertTrue(FinanceCoreMath.isTransactionInCycle(0, 0, "04/01/2026", 2025, 12))
        assertFalse(FinanceCoreMath.isTransactionInCycle(0, 0, "04/01/2026", 2026, 1))
        assertTrue(FinanceCoreMath.isTransactionInCycle(0, 0, "06/01/2026", 2026, 1))
    }

    @Test
    fun calculateGoalBalance_computesAccountAndMfWeightedSum() {
        val json = """{"accounts":{"Slice":0.5},"mutual_funds":[{"column":"catgory","value":"Emergency","percentage":0.25}]}"""
        val total = FinanceCoreMath.calculateGoalBalance(
            json,
            mapOf("Slice" to 2000.0),
            mapOf("Emergency" to 12000.0),
            0.0
        )
        assertEquals(4000.0, total, 0.01)
    }

    @Test
    fun suggestSubCategory_matchesHistoryAndKeywords() {
        val options = listOf("Food", "Groceries", "Transit", "Utilities")
        val byHistory = FinanceCoreMath.suggestSubCategory(
            "Uber airport",
            options,
            mapOf("Uber office" to "Transit")
        )
        assertEquals("Transit", byHistory)

        val byKeyword = FinanceCoreMath.suggestSubCategory("Swiggy lunch", options)
        assertEquals("Food", byKeyword)

        assertNull(FinanceCoreMath.suggestSubCategory("x", options))
    }

    @Test
    fun syncProtocol_buildsValidBatchPayloadAndValidatesIds() {
        val sid = SyncProtocol.newSyncId()
        assertTrue(SyncProtocol.isValidSyncId(sid))
        assertFalse(SyncProtocol.isValidSyncId("Done"))
        assertFalse(SyncProtocol.isValidSyncId(""))

        val payload = SyncProtocol.buildBatchPushAndPullPayload(
            dirtyTxJsonList = listOf("""{"syncId":"$sid","type":"Expense","debitWithoutSign":150}"""),
            tombstones = listOf(SyncTombstone(entityType = "transaction", syncId = "deadbeef-1234")),
            rawActionsJsonList = listOf("""{"action":"updateSipStatus","fundName":"Axis"}"""),
            ifRevision = "12345",
            force = false
        )
        assertTrue(payload.contains("batchPushAndPull"))
        assertTrue(payload.contains(sid))
        assertTrue(payload.contains("deadbeef-1234"))
        assertTrue(payload.contains("updateSipStatus"))
    }
}
