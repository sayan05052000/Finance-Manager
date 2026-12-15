package com.samiy.financemanager.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.put
import java.security.MessageDigest
import java.time.Instant
import java.util.UUID

@Serializable
data class SyncTombstone(
    val entityType: SafeString = "transaction",
    val syncId: SafeString = "",
    val id: SafeLong = 0L,
    val name: SafeString = "",
    val date: SafeString = "",
    val subCategory: SafeString = "",
    val taggedCreditCard: SafeString = "",
    val credit: SafeDouble = 0.0,
    val debitWithoutSign: SafeDouble = 0.0,
    val debit: SafeDouble = 0.0,
    val net: SafeDouble = 0.0,
    val isEffectingUnbilled: SafeBool = true,
    val ccOffsetTarget: SafeString = "",
    val mutationId: SafeString = ""
)

@Serializable
data class PendingSyncState(
    val dirtyTransactions: MutableList<SafeString> = mutableListOf(),
    val tombstones: MutableList<SyncTombstone> = mutableListOf(),
    val rawActions: MutableList<SafeString> = mutableListOf()
) {
    fun totalPendingCount(): Int = dirtyTransactions.size + tombstones.size + rawActions.size
    fun isEmpty(): Boolean = totalPendingCount() == 0
}

@Serializable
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
    const val DESTINATION_SYNC_ID_PREFIX = "destination:"

    @JvmStatic
    fun newSyncId(): String = UUID.randomUUID().toString()

    @JvmStatic
    fun destinationSyncId(sourceSyncId: String): String = "$DESTINATION_SYNC_ID_PREFIX$sourceSyncId"

    @JvmStatic
    fun isDestinationSyncId(syncId: String): Boolean =
        syncId.startsWith(DESTINATION_SYNC_ID_PREFIX, ignoreCase = true)

    @JvmStatic
    fun sourceSyncIdForDestination(syncId: String): String? =
        syncId.takeIf(::isDestinationSyncId)?.substring(DESTINATION_SYNC_ID_PREFIX.length)

    @JvmStatic
    fun nowIsoUtc(): String = Instant.now().toString()

    @JvmStatic
    fun transactionItemId(rawJson: String): String {
        val obj = FinanceCoreJson.parseObjectOrNull(rawJson)
        val sid = FinanceCoreJson.str(obj, "syncId").trim()
        return if (isValidSyncId(sid)) "tx:$sid" else "txh:${sha256Hex(rawJson)}"
    }

    @JvmStatic
    fun tombstoneItemId(t: SyncTombstone): String =
        if (isValidSyncId(t.syncId)) "tomb:${t.entityType}:${t.syncId.trim()}"
        else "tomb:${t.entityType}:${t.id}:${t.name.trim()}"

    @JvmStatic
    fun rawActionItemId(rawJson: String): String {
        val obj = FinanceCoreJson.parseObjectOrNull(rawJson)
        val innerTx = FinanceCoreJson.obj(obj, "transaction")
        val sid = FinanceCoreJson.str(innerTx, "syncId").trim()
            .ifBlank { FinanceCoreJson.str(obj, "syncId").trim() }
        val act = FinanceCoreJson.str(obj, "action").trim()
        return if (isValidSyncId(sid)) "act:$act:$sid" else "acth:${sha256Hex(rawJson)}"
    }

    @JvmStatic
    fun ensureMutationId(rawJson: String): String {
        val obj = FinanceCoreJson.parseObjectOrNull(rawJson) ?: return rawJson
        if (FinanceCoreJson.str(obj, "mutationId").trim().isNotEmpty()) return rawJson
        val stamped = buildJsonObject {
            obj.forEach { (k, v) -> put(k, v) }
            put("mutationId", newSyncId())
        }
        return stamped.toString()
    }

    @JvmStatic
    fun txFlushToken(rawJson: String): String {
        val obj = FinanceCoreJson.parseObjectOrNull(rawJson)
        val mid = FinanceCoreJson.str(obj, "mutationId").trim()
        return if (mid.isNotEmpty()) "mut:$mid" else transactionItemId(rawJson)
    }

    @JvmStatic
    fun tombstoneFlushToken(t: SyncTombstone): String {
        val mid = t.mutationId.trim()
        return if (mid.isNotEmpty()) "mut:$mid" else tombstoneItemId(t)
    }

    @JvmStatic
    fun rawActionFlushToken(rawJson: String): String {
        val obj = FinanceCoreJson.parseObjectOrNull(rawJson)
        val mid = FinanceCoreJson.str(obj, "mutationId").trim()
        return if (mid.isNotEmpty()) "mut:$mid" else rawActionItemId(rawJson)
    }

    @JvmStatic
    fun collectPendingIds(state: PendingSyncState): Set<String> = buildSet {
        state.dirtyTransactions.forEach { add(transactionItemId(it)) }
        state.tombstones.forEach { add(tombstoneItemId(it)) }
        state.rawActions.forEach { add(rawActionItemId(it)) }
    }

    @JvmStatic
    fun collectFlushTokens(state: PendingSyncState): Set<String> = buildSet {
        state.dirtyTransactions.forEach { add(txFlushToken(it)) }
        state.tombstones.forEach { add(tombstoneFlushToken(it)) }
        state.rawActions.forEach { add(rawActionFlushToken(it)) }
    }

    @JvmStatic
    fun removeSentItems(currentState: PendingSyncState, sentState: PendingSyncState): PendingSyncState {
        if (currentState.isEmpty() || sentState.isEmpty()) return currentState
        val sentTxTokens = sentState.dirtyTransactions.mapTo(HashSet()) { txFlushToken(it) }
        val sentTombTokens = sentState.tombstones.mapTo(HashSet()) { tombstoneFlushToken(it) }
        val sentActTokens = sentState.rawActions.mapTo(HashSet()) { rawActionFlushToken(it) }
        return PendingSyncState(
            dirtyTransactions = currentState.dirtyTransactions
                .filterNot { txFlushToken(it) in sentTxTokens }
                .toMutableList(),
            tombstones = currentState.tombstones
                .filterNot { tombstoneFlushToken(it) in sentTombTokens }
                .toMutableList(),
            rawActions = currentState.rawActions
                .filterNot { rawActionFlushToken(it) in sentActTokens }
                .toMutableList()
        )
    }

    fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.take(12).joinToString("") { "%02x".format(it) }
    }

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
        val root = buildJsonObject {
            put("action", "batchPushAndPull")
            put("force", force)
            if (sinceYear > 1900) {
                put("sinceYear", sinceYear)
            }
            if (!ifRevision.isNullOrBlank()) {
                put("ifRevision", ifRevision.trim())
            }
            put("dirtyTransactions", buildJsonArray {
                for (raw in dirtyTxJsonList) {
                    FinanceCoreJson.parseElementOrNull(raw)?.let { add(it) }
                }
            })
            put("tombstones", buildJsonArray {
                for (t in tombstones) {
                    add(FinanceCoreJson.LENIENT_JSON.encodeToJsonElement(t))
                }
            })
            put("rawActions", buildJsonArray {
                for (raw in rawActionsJsonList) {
                    FinanceCoreJson.parseElementOrNull(raw)?.let { add(it) }
                }
            })
        }
        return root.toString()
    }

    @JvmStatic
    fun describePendingState(state: PendingSyncState): List<QueuedMutationItem> {
        val out = mutableListOf<QueuedMutationItem>()
        state.dirtyTransactions.forEachIndexed { idx, raw ->
            val o: JsonObject? = FinanceCoreJson.parseObjectOrNull(raw)
            if (o != null) {
                val op = FinanceCoreJson.str(o, "op", "TX").ifBlank { "TX" }.uppercase()
                val type = FinanceCoreJson.str(o, "type", "Expense").ifBlank { "Expense" }
                val sub = FinanceCoreJson.str(o, "subCategory", "Transaction").ifBlank { "Transaction" }
                val date = FinanceCoreJson.str(o, "date")
                val src = FinanceCoreJson.str(o, "account").ifBlank {
                    FinanceCoreJson.str(o, "loans")
                }
                val credit = FinanceCoreJson.num(o, "credit")
                val debit = FinanceCoreJson.num(o, "debitWithoutSign")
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
            } else {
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
            val o: JsonObject? = FinanceCoreJson.parseObjectOrNull(raw)
            if (o != null) {
                val act = FinanceCoreJson.str(o, "action", "action").ifBlank { "action" }
                val label = when (act) {
                    "addMutualFundTransaction", "deleteMutualFundTransaction" -> {
                        val tx = FinanceCoreJson.obj(o, "transaction")
                        val scheme = FinanceCoreJson.str(tx, "schemeName").ifBlank {
                            FinanceCoreJson.str(o, "schemeName", "MF Tx").ifBlank { "MF Tx" }
                        }
                        val units = tx?.let { FinanceCoreJson.num(it, "units") } ?: FinanceCoreJson.num(o, "units")
                        val kind = if (act.startsWith("delete")) "DELETE MF" else if (units < 0) "REDEEM MF" else "BUY MF"
                        "$kind • $scheme (${FinanceCoreMath.formatUnitsCompact(kotlin.math.abs(units)).ifEmpty { "0u" }})"
                    }
                    "addGoal", "updateGoal", "deleteGoal" -> {
                        val g = FinanceCoreJson.obj(o, "goal")
                        val gName = FinanceCoreJson.str(g, "name").ifBlank { FinanceCoreJson.str(o, "name", "Goal").ifBlank { "Goal" } }
                        "$act • $gName"
                    }
                    "addCreditCard", "updateCreditCard", "markCreditCardPaid", "markCreditCardBillGenerated" -> {
                        val c = FinanceCoreJson.obj(o, "card")
                        val cName = FinanceCoreJson.str(c, "cardName").ifBlank { FinanceCoreJson.str(o, "cardName", "Card").ifBlank { "Card" } }
                        "$act • $cName"
                    }
                    "addSip", "updateSip", "updateSipStatus", "deleteSip" -> {
                        val s = FinanceCoreJson.obj(o, "sip")
                        val fName = FinanceCoreJson.str(s, "fundName").ifBlank { FinanceCoreJson.str(o, "fundName", "SIP").ifBlank { "SIP" } }
                        "$act • $fName"
                    }
                    "addPolicy", "updatePolicy" -> {
                        val p = FinanceCoreJson.obj(o, "policy")
                        val pNum = FinanceCoreJson.str(p, "policyNumber").ifBlank { FinanceCoreJson.str(o, "policyNumber", "Policy").ifBlank { "Policy" } }
                        "$act • $pNum"
                    }
                    else -> act
                }
                out += QueuedMutationItem("raw", idx, label, "Queued action ($act)")
            } else {
                out += QueuedMutationItem("raw", idx, "Queued Action #${idx + 1}", raw.take(60))
            }
        }
        return out
    }

    @JvmStatic
    fun removeQueuedItemWithId(state: PendingSyncState, category: String, index: Int): String? {
        return when (category) {
            "tx" -> if (index in state.dirtyTransactions.indices) {
                txFlushToken(state.dirtyTransactions.removeAt(index))
            } else null
            "tombstone" -> if (index in state.tombstones.indices) {
                tombstoneFlushToken(state.tombstones.removeAt(index))
            } else null
            "raw" -> if (index in state.rawActions.indices) {
                rawActionFlushToken(state.rawActions.removeAt(index))
            } else null
            else -> null
        }
    }

    @JvmStatic
    fun removeQueuedItem(state: PendingSyncState, category: String, index: Int): Boolean =
        removeQueuedItemWithId(state, category, index) != null

    data class CompactedPendingState(
        val retainedPendingState: PendingSyncState,
        val compactedIds: List<String>,
        val didCompact: Boolean
    )

    /**
     * Bounds replication delta growth for non-Sheet (Drive/LAN-only) accounts once their
     * consolidated [databaseJson] snapshot is synced to Drive: keeps the newest
     * [retainNewestCount] total items across buckets and moves older compacted item IDs into
     * `compactedIds` (stored in `flushedSyncIds`) so PeerSync / Drive sync stays fast without
     * re-playing years of historical mutations.
     */
    @JvmStatic
    @JvmOverloads
    fun compactSyncedPendingState(
        state: PendingSyncState,
        maxTotalPending: Int = 60,
        retainNewestCount: Int = 20
    ): CompactedPendingState {
        val total = state.totalPendingCount()
        if (total <= maxTotalPending || retainNewestCount < 0) {
            return CompactedPendingState(state, emptyList(), didCompact = false)
        }
        val keepLimit = retainNewestCount.coerceAtLeast(0)
        // Allocate retained slots across dirtyTransactions, tombstones, rawActions proportionally
        // while redistributing any unused quota from empty buckets so total retained equals min(total, keepLimit).
        var txKeep = minOf(state.dirtyTransactions.size, (keepLimit * 6) / 10)
        var tombKeep = minOf(state.tombstones.size, (keepLimit * 2) / 10)
        var rawKeep = minOf(state.rawActions.size, keepLimit - txKeep - tombKeep)
        var leftover = keepLimit - (txKeep + tombKeep + rawKeep)
        if (leftover > 0) {
            val addTx = minOf(leftover, state.dirtyTransactions.size - txKeep)
            txKeep += addTx
            leftover -= addTx
        }
        if (leftover > 0) {
            val addTomb = minOf(leftover, state.tombstones.size - tombKeep)
            tombKeep += addTomb
            leftover -= addTomb
        }
        if (leftover > 0) {
            val addRaw = minOf(leftover, state.rawActions.size - rawKeep)
            rawKeep += addRaw
        }

        val dropTxCount = (state.dirtyTransactions.size - txKeep).coerceAtLeast(0)
        val dropTombCount = (state.tombstones.size - tombKeep).coerceAtLeast(0)
        val dropRawCount = (state.rawActions.size - rawKeep).coerceAtLeast(0)

        if (dropTxCount + dropTombCount + dropRawCount == 0) {
            return CompactedPendingState(state, emptyList(), didCompact = false)
        }

        val compactedIds = buildList {
            state.dirtyTransactions.take(dropTxCount).forEach { add(txFlushToken(it)) }
            state.tombstones.take(dropTombCount).forEach { add(tombstoneFlushToken(it)) }
            state.rawActions.take(dropRawCount).forEach { add(rawActionFlushToken(it)) }
        }
        val retained = PendingSyncState(
            dirtyTransactions = state.dirtyTransactions.drop(dropTxCount).toMutableList(),
            tombstones = state.tombstones.drop(dropTombCount).toMutableList(),
            rawActions = state.rawActions.drop(dropRawCount).toMutableList()
        )
        return CompactedPendingState(retained, compactedIds.distinct(), didCompact = true)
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
