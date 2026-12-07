package com.samiy.financemanager.desktop

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.core.SyncTombstone
import kotlinx.serialization.Serializable
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.round

class OfflineQueuedException(message: String) : RuntimeException(message)

@Serializable
data class DesktopPendingMutation(
    val id: SafeString = UUID.randomUUID().toString(),
    val createdAt: SafeLong = System.currentTimeMillis(),
    val payloadJson: SafeString
)

class DesktopRepository(
    private val gasUrl: String = System.getenv("FINMNGR_GAS_URL")?.takeIf { it.isNotBlank() }
        ?: DesktopSecurity.readConfigProperty(
            "gasUrl",
            "https://script.google.com/macros/s/AKfycbxf7IJ4H37TBhZBl4Jids7zZnZ-lJYW2gfu1fRH4nwgTdHvamO2uKklCbw75dzaMXQq/exec"
        ),
    private val apiSecret: String = System.getenv("FINMNGR_API_SECRET")?.takeIf { it.isNotBlank() }
        ?: DesktopSecurity.readConfigProperty("apiSecret", "")
) {
    private val client = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(5, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val postClient = client.newBuilder()
        .retryOnConnectionFailure(false)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val safeDouble = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble() else 0.0
        } catch (_: Exception) { 0.0 }
    }
    private val safeInt = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble().toInt() else 0
        } catch (_: Exception) { 0 }
    }
    private val safeLong = JsonDeserializer { el, _, _ ->
        try {
            if (el.isJsonPrimitive) el.asString.trim().replace(",", "").ifEmpty { "0" }.toDouble().toLong() else 0L
        } catch (_: Exception) { 0L }
    }

    private val gson: Gson = GsonBuilder()
        .setLenient()
        .registerTypeAdapter(Double::class.java, safeDouble)
        .registerTypeAdapter(java.lang.Double::class.java, safeDouble)
        .registerTypeAdapter(Int::class.java, safeInt)
        .registerTypeAdapter(java.lang.Integer::class.java, safeInt)
        .registerTypeAdapter(Long::class.java, safeLong)
        .registerTypeAdapter(java.lang.Long::class.java, safeLong)
        .create()

    private val legacyQueueType = object : TypeToken<List<DesktopPendingMutation>>() {}.type

    fun loadCache(): DesktopDatabase {
        return try {
            val json = DesktopSecurity.readEncryptedCache()
            if (!json.isNullOrBlank()) {
                FinanceCoreJson.decodeOrNull<DesktopDatabase>(json) ?: DesktopDatabase()
            } else {
                DesktopDatabase()
            }
        } catch (_: Exception) {
            DesktopDatabase()
        }
    }

    fun saveCache(db: DesktopDatabase) {
        DesktopSecurity.writeEncryptedCache(FinanceCoreJson.encode(db))
    }

    internal fun serializeQueue(items: List<DesktopPendingMutation>): String = FinanceCoreJson.encode(items)

    internal fun parseQueue(raw: String?): MutableList<DesktopPendingMutation> {
        if (raw.isNullOrBlank()) return mutableListOf()
        return FinanceCoreJson.decodeOrNull<List<DesktopPendingMutation>>(raw)?.toMutableList() ?: mutableListOf()
    }

    internal fun loadPendingState(): PendingSyncState {
        val raw = DesktopSecurity.readPendingMutations()
        if (raw.isNullOrBlank()) return PendingSyncState()
        return try {
            val el = JsonParser.parseString(raw)
            if (el.isJsonObject) {
                gson.fromJson(el, PendingSyncState::class.java) ?: PendingSyncState()
            } else if (el.isJsonArray) {
                // Migrate legacy raw mutation array cleanly into rawActions
                val migrated = PendingSyncState()
                el.asJsonArray.forEach { item ->
                    val payload = item.asJsonObject?.get("payloadJson")?.asString
                    if (!payload.isNullOrBlank()) migrated.rawActions.add(payload)
                }
                migrated
            } else {
                PendingSyncState()
            }
        } catch (_: Exception) {
            PendingSyncState()
        }
    }

    internal fun savePendingState(state: PendingSyncState) {
        DesktopSecurity.writePendingMutations(gson.toJson(state))
    }

    fun pendingMutationCount(): Int = loadPendingState().totalPendingCount()

    fun getQueuedItems() = SyncProtocol.describePendingState(loadPendingState())

    fun discardQueuedItem(category: String, index: Int): Boolean {
        val state = loadPendingState()
        val removed = SyncProtocol.removeQueuedItem(state, category, index)
        if (removed) savePendingState(state)
        return removed
    }

    fun clearAllQueued() {
        savePendingState(PendingSyncState())
    }

    // -------------------- INSTANT LOCAL-FIRST MUTATIONS (< 5 ms) --------------------

    fun stageAddTransaction(currentDb: DesktopDatabase, txInput: Map<String, Any?>): DesktopDatabase {
        val syncId = (txInput["syncId"]?.toString()?.takeIf { SyncProtocol.isValidSyncId(it) })
            ?: SyncProtocol.newSyncId()
        val nowIso = SyncProtocol.nowIsoUtc()
        val fullMap = LinkedHashMap(txInput).apply {
            put("syncId", syncId)
            put("syncUpdatedAt", nowIso)
            put("op", "add")
        }

        val state = loadPendingState()
        state.dirtyTransactions.add(gson.toJson(fullMap))
        savePendingState(state)

        val dateStr = txInput["date"]?.toString() ?: FinanceCoreMath.todayIstString()
        val parsed = FinanceCoreMath.parseFlexibleDate(dateStr) ?: FinanceCoreMath.currentIstDate()
        val (cycY, cycM) = FinanceCoreMath.cycleForDate(parsed)
        val creditVal = (txInput["credit"] as? Number)?.toDouble() ?: 0.0
        val dwsVal = (txInput["debitWithoutSign"] as? Number)?.toDouble() ?: 0.0
        val debitVal = (txInput["debit"] as? Number)?.toDouble() ?: -dwsVal
        val netVal = (txInput["net"] as? Number)?.toDouble() ?: (creditVal - dwsVal)

        val accVal = txInput["account"]?.toString() ?: ""
        val loanVal = txInput["loans"]?.toString() ?: ""
        val optimisticRem = computeOptimisticRemainder(currentDb, accVal, loanVal, netVal)

        val localTx = DesktopTransaction(
            id = -System.currentTimeMillis(),
            date = dateStr,
            credit = creditVal,
            debit = debitVal,
            net = netVal,
            remainder = optimisticRem,
            subCategory = txInput["subCategory"]?.toString() ?: "",
            type = txInput["type"]?.toString() ?: "Expense",
            loans = loanVal,
            account = accVal,
            year = cycY,
            month = cycM,
            debitWithoutSign = dwsVal,
            description = txInput["description"]?.toString() ?: "",
            taggedCreditCard = txInput["taggedCreditCard"]?.toString() ?: "",
            isEffectingUnbilled = (txInput["isEffectingUnbilled"] as? Boolean) ?: true,
            ccOffsetTarget = txInput["ccOffsetTarget"]?.toString() ?: "",
            syncId = syncId,
            syncUpdatedAt = nowIso,
            syncState = SyncProtocol.SYNC_STATE_DIRTY
        )

        val updated = applyBalanceDelta(currentDb, localTx, sign = +1).copy(
            transactions = listOf(localTx) + currentDb.transactions
        )
        saveCache(updated)
        return updated
    }

    fun stageEditTransaction(currentDb: DesktopDatabase, existing: DesktopTransaction, txInput: Map<String, Any?>): DesktopDatabase {
        val syncId = if (SyncProtocol.isValidSyncId(existing.syncId)) existing.syncId else SyncProtocol.newSyncId()
        val nowIso = SyncProtocol.nowIsoUtc()
        val fullMap = LinkedHashMap(txInput).apply {
            put("id", existing.id)
            put("syncId", syncId)
            put("syncUpdatedAt", nowIso)
            put("op", "edit")
        }

        val state = loadPendingState()
        // Replace previous staged entry with the same syncId so we send only the latest edit
        state.dirtyTransactions.removeAll { raw ->
            try {
                JsonParser.parseString(raw).asJsonObject.get("syncId")?.asString == syncId
            } catch (_: Exception) { false }
        }
        state.dirtyTransactions.add(gson.toJson(fullMap))
        savePendingState(state)

        val creditVal = (txInput["credit"] as? Number)?.toDouble() ?: 0.0
        val dwsVal = (txInput["debitWithoutSign"] as? Number)?.toDouble() ?: 0.0
        val debitVal = (txInput["debit"] as? Number)?.toDouble() ?: -dwsVal
        val netVal = (txInput["net"] as? Number)?.toDouble() ?: (creditVal - dwsVal)

        val newAcc = txInput["account"]?.toString() ?: ""
        val newLoan = txInput["loans"]?.toString() ?: ""
        val afterReverse = applyBalanceDelta(currentDb, existing, sign = -1)
        val oldEntity = existing.account.trim().ifBlank { existing.loans.trim() }
        val newEntity = newAcc.trim().ifBlank { newLoan.trim() }
        val editedRem = if (oldEntity.isNotBlank() && oldEntity.equals(newEntity, ignoreCase = true)) {
            round((existing.remainder + (netVal - existing.effectiveAmount())) * 100.0) / 100.0
        } else {
            computeOptimisticRemainder(afterReverse, newAcc, newLoan, netVal)
        }

        val editedTx = existing.copy(
            date = txInput["date"]?.toString() ?: existing.date,
            credit = creditVal,
            debit = debitVal,
            net = netVal,
            remainder = editedRem,
            subCategory = txInput["subCategory"]?.toString() ?: existing.subCategory,
            type = txInput["type"]?.toString() ?: existing.type,
            loans = newLoan,
            account = newAcc,
            debitWithoutSign = dwsVal,
            description = txInput["description"]?.toString() ?: "",
            taggedCreditCard = txInput["taggedCreditCard"]?.toString() ?: "",
            isEffectingUnbilled = (txInput["isEffectingUnbilled"] as? Boolean) ?: existing.isEffectingUnbilled,
            ccOffsetTarget = txInput["ccOffsetTarget"]?.toString() ?: existing.ccOffsetTarget,
            syncId = syncId,
            syncUpdatedAt = nowIso,
            syncState = SyncProtocol.SYNC_STATE_DIRTY
        )

        val afterApply = applyBalanceDelta(afterReverse, editedTx, sign = +1)
        val updated = afterApply.copy(
            transactions = afterApply.transactions.map {
                if ((SyncProtocol.isValidSyncId(syncId) && it.syncId == syncId) || (existing.id != 0L && it.id == existing.id)) editedTx else it
            }
        )
        saveCache(updated)
        return updated
    }

    fun stageDeleteTransaction(currentDb: DesktopDatabase, existing: DesktopTransaction): DesktopDatabase {
        val state = loadPendingState()
        val hadLocalUnsyncedAdd = SyncProtocol.isValidSyncId(existing.syncId) && state.dirtyTransactions.removeAll { raw ->
            try {
                val obj = JsonParser.parseString(raw).asJsonObject
                obj.get("syncId")?.asString == existing.syncId && obj.get("op")?.asString == "add"
            } catch (_: Exception) { false }
        }

        if (!hadLocalUnsyncedAdd || existing.id > 0) {
            state.dirtyTransactions.removeAll { raw ->
                try {
                    JsonParser.parseString(raw).asJsonObject.get("syncId")?.asString == existing.syncId
                } catch (_: Exception) { false }
            }
            state.tombstones.add(
                SyncTombstone(
                    entityType = "transaction",
                    syncId = existing.syncId,
                    id = existing.id,
                    date = existing.formattedDate(),
                    subCategory = existing.subCategory,
                    taggedCreditCard = existing.taggedCreditCard,
                    credit = existing.credit,
                    debitWithoutSign = existing.debitWithoutSign,
                    debit = existing.debit,
                    net = existing.net,
                    isEffectingUnbilled = existing.isEffectingUnbilled,
                    ccOffsetTarget = existing.ccOffsetTarget
                )
            )
        }
        savePendingState(state)

        val afterReverse = applyBalanceDelta(currentDb, existing, sign = -1)
        val updated = afterReverse.copy(
            transactions = afterReverse.transactions.filterNot {
                (SyncProtocol.isValidSyncId(existing.syncId) && it.syncId == existing.syncId) || (existing.id != 0L && it.id == existing.id)
            }
        )
        saveCache(updated)
        return updated
    }

    fun stageRawAction(
        currentDb: DesktopDatabase,
        actionPayload: Map<String, Any?>,
        optimisticTransform: (DesktopDatabase) -> DesktopDatabase = { it }
    ): DesktopDatabase {
        val enrichedPayload = enrichPayloadWithSyncId(actionPayload)
        val state = loadPendingState()
        state.rawActions.add(gson.toJson(enrichedPayload))
        savePendingState(state)

        val updated = optimisticTransform(currentDb)
        saveCache(updated)
        return updated
    }

    fun stageAddMfTransaction(currentDb: DesktopDatabase, rawTx: Map<String, Any?>): DesktopDatabase {
        val enrichedPayload = enrichPayloadWithSyncId(mapOf("action" to "addMutualFundTransaction", "transaction" to rawTx))
        val txMap = enrichedPayload["transaction"] as? Map<*, *> ?: rawTx
        val state = loadPendingState()
        state.rawActions.add(gson.toJson(enrichedPayload))
        savePendingState(state)

        val units = (txMap["units"] as? Number)?.toDouble() ?: 0.0
        val nav = (txMap["nav"] as? Number)?.toDouble() ?: 0.0
        val rawAmt = (txMap["amount"] as? Number)?.toDouble() ?: 0.0
        val rawActual = (txMap["actualInvested"] as? Number)?.toDouble() ?: rawAmt
        val mfTx = DesktopMfTransaction(
            schemeName = txMap["schemeName"]?.toString() ?: "",
            schemeId = txMap["schemeId"]?.toString() ?: "",
            schemeCode = txMap["schemeCode"]?.toString() ?: "",
            date = txMap["date"]?.toString() ?: "",
            fundCategory = txMap["fundCategory"]?.toString() ?: "Equity",
            platform = txMap["platform"]?.toString() ?: "Groww",
            subCategory = txMap["subCategory"]?.toString() ?: "Mutual Fund",
            folioNumber = txMap["folioNumber"]?.toString() ?: "",
            amount = if (units < 0) -kotlin.math.abs(if (rawAmt != 0.0) rawAmt else units * nav) else rawAmt,
            actualInvested = if (units < 0) 0.0 else rawActual,
            units = units,
            nav = nav,
            currentNav = nav,
            syncId = txMap["syncId"]?.toString() ?: "",
            syncUpdatedAt = txMap["syncUpdatedAt"]?.toString() ?: ""
        )
        val afterHoldings = applyMfTxHoldingDelta(currentDb, mfTx, reverse = false)
        val updated = afterHoldings.copy(mutualFundTransactions = listOf(mfTx) + afterHoldings.mutualFundTransactions)
        saveCache(updated)
        return updated
    }

    fun stageDeleteMfTransaction(currentDb: DesktopDatabase, mfTx: DesktopMfTransaction): DesktopDatabase {
        val state = loadPendingState()
        val cleanSyncId = mfTx.syncId.trim()
        var cancelledLocalAdd = false
        if (SyncProtocol.isValidSyncId(cleanSyncId)) {
            val it = state.rawActions.iterator()
            while (it.hasNext()) {
                val raw = it.next()
                try {
                    val obj = JsonParser.parseString(raw).asJsonObject
                    if (obj.get("action")?.asString.equals("addMutualFundTransaction", ignoreCase = true)) {
                        val txObj = obj.getAsJsonObject("transaction")
                        val stagedSyncId = txObj?.get("syncId")?.asString?.trim()
                            ?: obj.get("syncId")?.asString?.trim()
                        if (stagedSyncId == cleanSyncId) {
                            it.remove()
                            cancelledLocalAdd = true
                            break
                        }
                    }
                } catch (_: Exception) {
                }
            }
        }
        if (!cancelledLocalAdd) {
            val payload = linkedMapOf<String, Any?>(
                "action" to "deleteMutualFundTransaction",
                "id" to mfTx.id,
                "transaction" to mapOf(
                    "id" to mfTx.id,
                    "syncId" to cleanSyncId,
                    "schemeName" to mfTx.schemeName,
                    "schemeId" to mfTx.schemeId,
                    "schemeCode" to mfTx.schemeCode,
                    "date" to mfTx.formattedDate(),
                    "folioNumber" to mfTx.folioNumber,
                    "units" to mfTx.units,
                    "nav" to mfTx.nav,
                    "amount" to mfTx.amount,
                    "actualInvested" to mfTx.actualInvested
                )
            )
            if (cleanSyncId.isNotBlank()) payload["syncId"] = cleanSyncId
            state.rawActions.add(gson.toJson(payload))
        }
        savePendingState(state)

        var removed = false
        val remainingTx = currentDb.mutualFundTransactions.filterNot { cur ->
            if (removed) false
            else if (SyncProtocol.isValidSyncId(cleanSyncId) && cur.syncId.trim().equals(cleanSyncId, ignoreCase = true)) {
                removed = true
                true
            } else if (!SyncProtocol.isValidSyncId(cleanSyncId) &&
                cur.id == mfTx.id &&
                cur.schemeName.equals(mfTx.schemeName, ignoreCase = true) &&
                kotlin.math.abs(cur.units - mfTx.units) <= 0.001 &&
                cur.formattedDate() == mfTx.formattedDate()
            ) {
                removed = true
                true
            } else false
        }
        val afterHoldings = if (removed) applyMfTxHoldingDelta(currentDb, mfTx, reverse = true) else currentDb
        val updated = afterHoldings.copy(mutualFundTransactions = remainingTx)
        saveCache(updated)
        return updated
    }

    internal fun applyMfTxHoldingDelta(db: DesktopDatabase, mfTx: DesktopMfTransaction, reverse: Boolean): DesktopDatabase {
        val deltaUnits = if (reverse) -mfTx.units else mfTx.units
        if (kotlin.math.abs(deltaUnits) <= 0.00001) return db

        val txCost = when {
            mfTx.actualInvested > 0 -> mfTx.actualInvested
            mfTx.amount != 0.0 -> kotlin.math.abs(mfTx.amount)
            else -> kotlin.math.abs(mfTx.units) * mfTx.nav
        }
        val targetName = mfTx.schemeName.trim()
        val targetSavings = mfTx.subCategory.trim()
        val matchIdx = db.holdings.indexOfFirst { h ->
            h.schemeName.trim().equals(targetName, ignoreCase = true) &&
                (targetSavings.isBlank() || h.savingsType.isBlank() || h.savingsType.trim().equals(targetSavings, ignoreCase = true))
        }.let { exact ->
            if (exact >= 0) exact else db.holdings.indexOfFirst { it.schemeName.trim().equals(targetName, ignoreCase = true) }
        }

        val nextHoldings = if (matchIdx >= 0) {
            db.holdings.mapIndexedNotNull { idx, h ->
                if (idx != matchIdx) h
                else {
                    val delta = FinanceCoreMath.computeMfHoldingDelta(
                        prevUnits = h.units,
                        prevInvested = h.investedValue,
                        holdingNav = h.nav,
                        holdingAvgNav = h.avgBuyingNav,
                        holdingCurrentValue = h.currentValue,
                        deltaUnits = deltaUnits,
                        txCost = txCost,
                        txNav = mfTx.nav,
                        reverse = reverse
                    )
                    if (delta.removeHolding) {
                        null
                    } else {
                        h.copy(
                            units = delta.units,
                            investedValue = delta.investedValue,
                            avgBuyingNav = delta.avgBuyingNav,
                            currentValue = delta.currentValue,
                            returns = delta.returns,
                            absReturn = delta.absReturn
                        )
                    }
                }
            }
        } else if (deltaUnits > 0.0001) {
            val delta = FinanceCoreMath.computeMfHoldingDelta(
                prevUnits = 0.0,
                prevInvested = 0.0,
                holdingNav = mfTx.nav,
                holdingAvgNav = 0.0,
                holdingCurrentValue = 0.0,
                deltaUnits = deltaUnits,
                txCost = txCost,
                txNav = mfTx.nav,
                reverse = reverse
            )
            db.holdings + DesktopHolding(
                schemeName = mfTx.schemeName,
                category = mfTx.fundCategory.ifBlank { "Equity" },
                subCategory = mfTx.fundCategory.ifBlank { "Mutual Fund" },
                savingsType = mfTx.subCategory.ifBlank { "Mutual Fund" },
                units = delta.units,
                avgBuyingNav = delta.avgBuyingNav,
                investedValue = delta.investedValue,
                nav = mfTx.nav,
                currentValue = delta.currentValue,
                returns = delta.returns,
                absReturn = delta.absReturn
            )
        } else {
            db.holdings
        }
        return db.copy(holdings = nextHoldings)
    }

    @Suppress("UNCHECKED_CAST")
    private fun enrichPayloadWithSyncId(actionPayload: Map<String, Any?>): Map<String, Any?> {
        val copy = LinkedHashMap<String, Any?>(actionPayload)
        val nestedKeys = listOf("transaction", "policy", "sip", "card", "goal")
        val syncId = SyncProtocol.newSyncId()
        val nowIso = SyncProtocol.nowIsoUtc()
        for (key in nestedKeys) {
            val nested = copy[key]
            if (nested is Map<*, *>) {
                val nestedCopy = LinkedHashMap<Any?, Any?>(nested)
                if (nestedCopy["syncId"]?.toString().isNullOrBlank()) {
                    nestedCopy["syncId"] = syncId
                }
                if (nestedCopy["syncUpdatedAt"]?.toString().isNullOrBlank()) {
                    nestedCopy["syncUpdatedAt"] = nowIso
                }
                copy[key] = nestedCopy
            }
        }
        return copy
    }

    private fun computeOptimisticRemainder(
        db: DesktopDatabase,
        account: String,
        loans: String,
        netDelta: Double
    ): Double {
        val entity = account.trim().ifBlank { loans.trim() }
        if (entity.isBlank()) return 0.0
        val prevTx = db.transactions.firstOrNull {
            it.account.trim().ifBlank { it.loans.trim() }.equals(entity, ignoreCase = true)
        }
        val prevBal = when {
            prevTx != null -> prevTx.remainder
            account.isNotBlank() -> db.accounts.firstOrNull { it.name.trim().equals(entity, ignoreCase = true) }?.currentBalance ?: 0.0
            else -> db.loans.firstOrNull { it.name.trim().equals(entity, ignoreCase = true) }?.outstanding ?: 0.0
        }
        return round((prevBal + netDelta) * 100.0) / 100.0
    }

    private fun applyBalanceDelta(db: DesktopDatabase, tx: DesktopTransaction, sign: Int): DesktopDatabase {
        val netDelta = sign * tx.effectiveAmount()
        val accTarget = tx.account.trim()
        val newAccounts = if (accTarget.isNotEmpty()) {
            db.accounts.map { acc ->
                if (acc.name.trim().equals(accTarget, ignoreCase = true)) {
                    acc.copy(currentBalance = acc.currentBalance + netDelta)
                } else acc
            }
        } else db.accounts

        val loanTarget = tx.loans.trim()
        val newLoans = if (loanTarget.isNotEmpty() && !loanTarget.equals(accTarget, ignoreCase = true)) {
            val loanDelta = if (accTarget.isNotEmpty()) -netDelta else netDelta
            db.loans.map { ln ->
                if (ln.name.trim().equals(loanTarget, ignoreCase = true)) {
                    ln.copy(outstanding = ln.outstanding + loanDelta)
                } else ln
            }
        } else db.loans

        val cardTarget = tx.taggedCreditCard.trim()
        val newCards = if (cardTarget.isNotBlank()) {
            db.creditCards.map { cc ->
                if (cc.cardName.trim().equals(cardTarget, ignoreCase = true)) {
                    if (!tx.isEffectingUnbilled && tx.credit > 0) {
                        val updatedBilled = maxOf(0.0, cc.billedAmount - sign * tx.credit)
                        cc.copy(billedAmount = updatedBilled, status = if (updatedBilled <= 0.01) "Paid" else "Unpaid")
                    } else {
                        val d = (if (tx.debitWithoutSign > 0) tx.debitWithoutSign else if (tx.debit < 0) -tx.debit else 0.0) - tx.credit
                        cc.copy(unbilledAmount = maxOf(0.0, cc.unbilledAmount + sign * d))
                    }
                } else cc
            }
        } else db.creditCards

        return db.copy(accounts = newAccounts, loans = newLoans, creditCards = newCards)
    }

    // -------------------- PUSH & PULL SYNC --------------------

    private fun executePostRaw(payloadJson: String): String {
        val bodyToSend = if (apiSecret.isNotBlank()) {
            try {
                val obj = JsonParser.parseString(payloadJson).asJsonObject
                if (!obj.has("apiSecret")) obj.addProperty("apiSecret", apiSecret)
                obj.toString()
            } catch (_: Exception) {
                payloadJson
            }
        } else {
            payloadJson
        }
        val req = Request.Builder()
            .url(gasUrl)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .post(bodyToSend.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        postClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            if (body.isNotBlank()) {
                val root = JsonParser.parseString(body).asJsonObject
                if (root.has("status") && root.get("status").asString.equals("error", true)) {
                    throw IllegalStateException(root.get("message")?.asString ?: "Request failed")
                }
            }
            return body
        }
    }

    fun syncAll(force: Boolean = false): DesktopDatabase {
        val state = loadPendingState()
        val cached = loadCache()

        if (!state.isEmpty()) {
            val batchSinceYear = computeIncrementalSinceYearFor(force = force, cached = cached)
            val batchPayload = SyncProtocol.buildBatchPushAndPullPayload(
                dirtyTxJsonList = state.dirtyTransactions,
                tombstones = state.tombstones,
                rawActionsJsonList = state.rawActions,
                ifRevision = DesktopSecurity.readDbRevision(),
                force = force,
                sinceYear = batchSinceYear
            )
            return try {
                val respBody = executePostRaw(batchPayload)
                savePendingState(PendingSyncState())
                val rootEl = FinanceCoreJson.LENIENT_JSON.parseToJsonElement(respBody)
                val root = (rootEl as? kotlinx.serialization.json.JsonObject) ?: return fetchGetSync(force = true, cached = cached)
                (root["revision"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it != "null" }?.let {
                    DesktopSecurity.writeDbRevision(it)
                }
                val dataEl = root["data"] as? kotlinx.serialization.json.JsonObject
                    ?: return fetchGetSync(force = true, cached = cached)
                var fresh = FinanceCoreJson.LENIENT_JSON.decodeFromJsonElement(DesktopDatabase.serializer(), dataEl)
                val metaObj = root["meta"] as? kotlinx.serialization.json.JsonObject
                val isPartial = batchSinceYear > 1900 &&
                    (metaObj?.get("partialTransactions") as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
                if (isPartial && cached.transactions.isNotEmpty()) {
                    val mergedTx = SyncProtocol.mergeSinceYearTransactions(cached.transactions, fresh.transactions, batchSinceYear) { tx ->
                        if (tx.year > 0) tx.year else (FinanceCoreMath.parseFlexibleDate(tx.formattedDate())?.year ?: 0)
                    }
                    fresh = fresh.copy(transactions = mergedTx)
                }
                saveCache(fresh)
                fresh
            } catch (ex: IllegalStateException) {
                // Graceful fallback if remote Apps Script hasn't been re-deployed with batchPushAndPull yet
                if (ex.message?.contains("Unsupported POST action", ignoreCase = true) == true) {
                    replayLegacyIndividually(state)
                    savePendingState(PendingSyncState())
                    fetchGetSync(force = true, cached = cached)
                } else {
                    throw ex
                }
            }
        }

        return fetchGetSync(force = force, cached = cached)
    }

    private fun computeIncrementalSinceYearFor(
        force: Boolean,
        cached: DesktopDatabase,
        curYear: Int = FinanceCoreMath.currentIstDate().year
    ): Int {
        if (force || cached.accounts.isEmpty()) return 0
        val hasOlderArchive = cached.transactions.any {
            val y = if (it.year > 0) it.year else (FinanceCoreMath.parseFlexibleDate(it.formattedDate())?.year ?: 0)
            y in 1901..(curYear - 2)
        }
        return SyncProtocol.computeIncrementalSinceYear(false, hasOlderArchive, curYear)
    }

    private fun replayLegacyIndividually(state: PendingSyncState) {
        for (tomb in state.tombstones) {
            val map = linkedMapOf<String, Any?>(
                "action" to if (tomb.entityType == "goal") "deleteGoal" else "deleteTransaction",
                "id" to tomb.id,
                "name" to tomb.name
            )
            executePostRaw(gson.toJson(map))
        }
        for (rawTx in state.dirtyTransactions) {
            val txObj = JsonParser.parseString(rawTx).asJsonObject
            val action = if (txObj.get("op")?.asString == "edit" && (txObj.get("id")?.asLong ?: 0L) > 1L) {
                "editTransaction"
            } else {
                "addTransaction"
            }
            val wrap = JsonObject().apply {
                addProperty("action", action)
                if (action == "editTransaction") addProperty("id", txObj.get("id").asLong)
                add("transaction", txObj)
            }
            executePostRaw(gson.toJson(wrap))
        }
        for (raw in state.rawActions) {
            executePostRaw(raw)
        }
    }

    private fun fetchGetSync(force: Boolean, cached: DesktopDatabase): DesktopDatabase {
        val ts = System.currentTimeMillis()
        val nonce = UUID.randomUUID().toString().substring(0, 8)
        val sep = if (gasUrl.contains("?")) "&" else "?"
        val sb = StringBuilder("$gasUrl${sep}action=all&_t=$ts&_nonce=$nonce")
        val needsMfActualRefresh = cached.mutualFundTransactions.any { !it.isRedeem() && it.amount > 0 } &&
            cached.mutualFundTransactions.all { it.actualInvested == 0.0 }
        val effectiveForce = force || needsMfActualRefresh
        val knownRev = if (!effectiveForce && cached.accounts.isNotEmpty()) DesktopSecurity.readDbRevision() else null
        val curYear = FinanceCoreMath.currentIstDate().year
        val sinceYear = computeIncrementalSinceYearFor(force = effectiveForce, cached = cached, curYear = curYear)
        if (!knownRev.isNullOrBlank()) {
            sb.append("&ifRevision=").append(URLEncoder.encode(knownRev, StandardCharsets.UTF_8.name()))
        }
        if (effectiveForce) sb.append("&force=1")
        if (sinceYear > 1900) sb.append("&sinceYear=").append(sinceYear)
        if (apiSecret.isNotBlank()) {
            sb.append("&apiSecret=").append(URLEncoder.encode(apiSecret, StandardCharsets.UTF_8.name()))
        }

        val req = Request.Builder()
            .url(sb.toString())
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string() ?: throw IllegalStateException("Empty response")
            val rootEl = FinanceCoreJson.LENIENT_JSON.parseToJsonElement(body)
            val root = rootEl as? kotlinx.serialization.json.JsonObject ?: throw IllegalStateException("Invalid response")
            val status = (root["status"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it != "null" } ?: ""
            if (status.equals("not_modified", true) && cached.accounts.isNotEmpty()) {
                (root["revision"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it != "null" }?.let {
                    DesktopSecurity.writeDbRevision(it)
                }
                return cached
            }
            if (status.equals("error", true)) {
                val errMsg = (root["message"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it != "null" }
                    ?: "Sync error"
                throw IllegalStateException(errMsg)
            }
            (root["revision"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf { it != "null" }?.let {
                DesktopSecurity.writeDbRevision(it)
            }
            val dataEl = root["data"] as? kotlinx.serialization.json.JsonObject
                ?: throw IllegalStateException("Missing data")
            var fresh = FinanceCoreJson.LENIENT_JSON.decodeFromJsonElement(DesktopDatabase.serializer(), dataEl)
            val metaObj = root["meta"] as? kotlinx.serialization.json.JsonObject
            val isPartial = sinceYear > 1900 &&
                (metaObj?.get("partialTransactions") as? kotlinx.serialization.json.JsonPrimitive)?.content == "true"
            if (isPartial && cached.transactions.isNotEmpty()) {
                val mergedTx = SyncProtocol.mergeSinceYearTransactions(cached.transactions, fresh.transactions, sinceYear) { tx ->
                    if (tx.year > 0) tx.year else (FinanceCoreMath.parseFlexibleDate(tx.formattedDate())?.year ?: 0)
                }
                fresh = fresh.copy(transactions = mergedTx)
            }
            saveCache(fresh)
            return fresh
        }
    }

    fun sortByDateASC(): DesktopDatabase = postAndSyncImmediate(mapOf("action" to "sortByDateASC"))

    private fun postAndSyncImmediate(payload: Map<String, Any?>): DesktopDatabase {
        executePostRaw(gson.toJson(payload))
        return syncAll(force = true)
    }
}
