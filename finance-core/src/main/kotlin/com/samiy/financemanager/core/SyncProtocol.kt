package com.samiy.financemanager.core

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.time.Instant
import java.util.UUID

data class SyncTombstone(
    val entityType: String = "transaction",
    val syncId: String = "",
    val id: Long = 0L,
    val name: String = "",
    val date: String = "",
    val subCategory: String = "",
    val taggedCreditCard: String = "",
    val credit: Double = 0.0,
    val debitWithoutSign: Double = 0.0,
    val debit: Double = 0.0,
    val net: Double = 0.0,
    val isEffectingUnbilled: Boolean = true,
    val ccOffsetTarget: String = ""
)

data class PendingSyncState(
    val dirtyTransactions: MutableList<String> = mutableListOf(),
    val tombstones: MutableList<SyncTombstone> = mutableListOf(),
    val rawActions: MutableList<String> = mutableListOf()
) {
    fun totalPendingCount(): Int = dirtyTransactions.size + tombstones.size + rawActions.size
    fun isEmpty(): Boolean = totalPendingCount() == 0
}

/**
 * Shared local-first batch sync protocol helpers used by both Android and Windows clients
 * when communicating with Google Apps Script's `batchPushAndPull` endpoint.
 */
object SyncProtocol {
    const val SYNC_STATE_CLEAN = "CLEAN"
    const val SYNC_STATE_DIRTY = "DIRTY"

    private val gson = Gson()

    @JvmStatic
    fun newSyncId(): String = UUID.randomUUID().toString()

    @JvmStatic
    fun nowIsoUtc(): String = Instant.now().toString()

    @JvmStatic
    fun isValidSyncId(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val s = raw.trim()
        return s.length >= 8 && !s.equals("done", ignoreCase = true)
    }

    @JvmStatic
    fun buildBatchPushAndPullPayload(
        dirtyTxJsonList: List<String>,
        tombstones: List<SyncTombstone>,
        rawActionsJsonList: List<String>,
        ifRevision: String?,
        force: Boolean
    ): String {
        val root = JsonObject()
        root.addProperty("action", "batchPushAndPull")
        root.addProperty("force", force)
        if (!ifRevision.isNullOrBlank()) {
            root.addProperty("ifRevision", ifRevision.trim())
        }

        val dirtyArr = JsonArray()
        for (raw in dirtyTxJsonList) {
            try {
                dirtyArr.add(JsonParser.parseString(raw))
            } catch (_: Exception) {}
        }
        root.add("dirtyTransactions", dirtyArr)

        val tombArr = JsonArray()
        for (t in tombstones) {
            tombArr.add(JsonParser.parseString(gson.toJson(t)))
        }
        root.add("tombstones", tombArr)

        val rawArr = JsonArray()
        for (raw in rawActionsJsonList) {
            try {
                rawArr.add(JsonParser.parseString(raw))
            } catch (_: Exception) {}
        }
        root.add("rawActions", rawArr)

        return gson.toJson(root)
    }
}
