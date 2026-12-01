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

data class QueuedMutationItem(
    val category: String,
    val index: Int,
    val summary: String,
    val detail: String
)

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
    @JvmOverloads
    fun buildBatchPushAndPullPayload(
        dirtyTxJsonList: List<String>,
        tombstones: List<SyncTombstone>,
        rawActionsJsonList: List<String>,
        ifRevision: String?,
        force: Boolean,
        sinceYear: Int = 0
    ): String {
        val root = JsonObject()
        root.addProperty("action", "batchPushAndPull")
        root.addProperty("force", force)
        if (sinceYear > 1900) {
            root.addProperty("sinceYear", sinceYear)
        }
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

    @JvmStatic
    fun describePendingState(state: PendingSyncState): List<QueuedMutationItem> {
        val out = mutableListOf<QueuedMutationItem>()
        state.dirtyTransactions.forEachIndexed { idx, raw ->
            try {
                val o = JsonParser.parseString(raw).asJsonObject
                val op = o.get("op")?.asString?.uppercase() ?: "TX"
                val type = o.get("type")?.asString ?: "Expense"
                val sub = o.get("subCategory")?.asString?.ifBlank { "Transaction" } ?: "Transaction"
                val date = o.get("date")?.asString ?: ""
                val src = o.get("account")?.asString?.ifBlank { null }
                    ?: o.get("loans")?.asString?.ifBlank { null } ?: ""
                val credit = o.get("credit")?.asDouble ?: 0.0
                val debit = o.get("debitWithoutSign")?.asDouble ?: 0.0
                val amtStr = if (credit > 0 && debit > 0) {
                    "+${FinanceCoreMath.formatInrCompact(credit)} / -${FinanceCoreMath.formatInrCompact(debit)}"
                } else if (credit > 0) {
                    "+${FinanceCoreMath.formatInrCompact(credit)}"
                } else {
                    "-${FinanceCoreMath.formatInrCompact(debit)}"
                }
                out += QueuedMutationItem(
                    category = "tx",
                    index = idx,
                    summary = "$op $type • $sub ($amtStr)",
                    detail = listOf(date, src).filter { it.isNotBlank() }.joinToString(" • ")
                )
            } catch (_: Exception) {
                out += QueuedMutationItem("tx", idx, "Queued Transaction #${idx + 1}", raw.take(60))
            }
        }
        state.tombstones.forEachIndexed { idx, t ->
            val summary = if (t.entityType.equals("goal", true)) {
                "DELETE Goal • ${t.name}"
            } else {
                "DELETE Row #${t.id} • ${t.subCategory.ifBlank { "Transaction" }}"
            }
            val detail = listOf(t.date, t.taggedCreditCard).filter { it.isNotBlank() }.joinToString(" • ")
            out += QueuedMutationItem("tombstone", idx, summary, detail)
        }
        state.rawActions.forEachIndexed { idx, raw ->
            try {
                val o = JsonParser.parseString(raw).asJsonObject
                val act = o.get("action")?.asString ?: "action"
                val label = when (act) {
                    "addMutualFundTransaction", "deleteMutualFundTransaction" -> {
                        val tx = o.getAsJsonObject("transaction")
                        val scheme = tx?.get("schemeName")?.asString ?: o.get("schemeName")?.asString ?: "MF Tx"
                        val units = tx?.get("units")?.asDouble ?: o.get("units")?.asDouble ?: 0.0
                        val kind = if (act.startsWith("delete")) "DELETE MF" else if (units < 0) "REDEEM MF" else "BUY MF"
                        "$kind • $scheme (${FinanceCoreMath.formatUnitsCompact(kotlin.math.abs(units)).ifEmpty { "0u" }})"
                    }
                    "addGoal", "updateGoal", "deleteGoal" -> {
                        val g = o.getAsJsonObject("goal")
                        "$act • ${g?.get("name")?.asString ?: o.get("name")?.asString ?: "Goal"}"
                    }
                    "addCreditCard", "updateCreditCard", "markCreditCardPaid", "markCreditCardBillGenerated" -> {
                        val c = o.getAsJsonObject("card")
                        "$act • ${c?.get("cardName")?.asString ?: o.get("cardName")?.asString ?: "Card"}"
                    }
                    "addSip", "updateSip", "updateSipStatus", "deleteSip" -> {
                        val s = o.getAsJsonObject("sip")
                        "$act • ${s?.get("fundName")?.asString ?: o.get("fundName")?.asString ?: "SIP"}"
                    }
                    "addPolicy", "updatePolicy" -> {
                        val p = o.getAsJsonObject("policy")
                        "$act • ${p?.get("policyNumber")?.asString ?: o.get("policyNumber")?.asString ?: "Policy"}"
                    }
                    else -> act
                }
                out += QueuedMutationItem("raw", idx, label, "Queued action ($act)")
            } catch (_: Exception) {
                out += QueuedMutationItem("raw", idx, "Queued Action #${idx + 1}", raw.take(60))
            }
        }
        return out
    }

    @JvmStatic
    fun removeQueuedItem(state: PendingSyncState, category: String, index: Int): Boolean {
        return when (category) {
            "tx" -> if (index in state.dirtyTransactions.indices) { state.dirtyTransactions.removeAt(index); true } else false
            "tombstone" -> if (index in state.tombstones.indices) { state.tombstones.removeAt(index); true } else false
            "raw" -> if (index in state.rawActions.indices) { state.rawActions.removeAt(index); true } else false
            else -> false
        }
    }

    /**
     * Computes `sinceYear` parameter (> 0) for fast partial transaction sync when the local cache
     * already contains older archival years, returning 0 on forced/cold syncs.
     */
    @JvmStatic
    fun computeIncrementalSinceYear(
        force: Boolean,
        hasCachedArchiveBeforeCutoff: Boolean,
        currentYear: Int = FinanceCoreMath.currentIstDate().year
    ): Int {
        if (force || !hasCachedArchiveBeforeCutoff) return 0
        return (currentYear - 1).coerceAtLeast(2000)
    }

    /**
     * Merges archived cached transactions (< sinceYear) with freshly pulled transactions (>= sinceYear).
     */
    @JvmStatic
    fun <T> mergeSinceYearTransactions(
        cachedOlder: List<T>,
        freshRecent: List<T>,
        sinceYear: Int,
        yearExtractor: (T) -> Int
    ): MutableList<T> {
        if (sinceYear <= 1900 || cachedOlder.isEmpty()) return freshRecent.toMutableList()
        val archived = cachedOlder.filter {
            val y = yearExtractor(it)
            y in 1901 until sinceYear
        }
        val merged = ArrayList<T>(archived.size + freshRecent.size)
        merged.addAll(freshRecent)
        merged.addAll(archived)
        return merged
    }
}
