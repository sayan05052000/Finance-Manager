package com.samiy.financemanager.desktop

import com.samiy.financemanager.core.AmfiNavEngine
import com.samiy.financemanager.core.DriveSyncOutcome
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.FinanceCoreMath
import com.samiy.financemanager.core.GoogleDriveSyncClient
import com.samiy.financemanager.core.OptimisticActionParser
import com.samiy.financemanager.core.PeerSyncBundle
import com.samiy.financemanager.core.PeerSyncMergeResult
import com.samiy.financemanager.core.PeerSyncProtocol
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.SafeLong
import com.samiy.financemanager.core.SafeString
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.core.SyncTombstone
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.InetAddress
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
            com.samiy.financemanager.core.AppDefaults.DEFAULT_GAS_URL
        ),
    private val apiSecret: String = System.getenv("FINMNGR_API_SECRET")?.takeIf { it.isNotBlank() }
        ?: DesktopSecurity.readConfigProperty("apiSecret", "")
) {
    private val client = OkHttpClient.Builder()
        .connectionPool(
            ConnectionPool(
                com.samiy.financemanager.core.HttpDefaults.POOL_MAX_IDLE_CONNECTIONS,
                com.samiy.financemanager.core.HttpDefaults.POOL_KEEP_ALIVE_MINUTES,
                TimeUnit.MINUTES
            )
        )
        .followRedirects(true)
        .followSslRedirects(true)
        .connectTimeout(com.samiy.financemanager.core.HttpDefaults.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(com.samiy.financemanager.core.HttpDefaults.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(com.samiy.financemanager.core.HttpDefaults.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    private val postClient = client.newBuilder()
        .retryOnConnectionFailure(false)
        .readTimeout(com.samiy.financemanager.core.HttpDefaults.POST_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    fun loadCache(): DesktopDatabase {
        return try {
            val activeEmail = DesktopSecurity.readGoogleSession()?.email
            val json = DesktopRoomStorage.loadSnapshotJson(activeEmail)
            if (!json.isNullOrBlank()) {
                val parsed = FinanceCoreJson.decodeOrNull<DesktopDatabase>(json) ?: DesktopDatabase()
                sanitizeContaminatedPreV68IfNeeded(parsed, activeEmail)
            } else {
                DesktopDatabase()
            }
        } catch (_: Exception) {
            DesktopDatabase()
        }
    }

    internal fun sanitizeContaminatedPreV68IfNeeded(db: DesktopDatabase, email: String?): DesktopDatabase {
        val clean = email?.trim()?.takeIf { it.isNotEmpty() } ?: return db
        if (DesktopSecurity.isSheetSyncAllowed(clean)) return db
        if (db.accounts.isNotEmpty() || db.transactions.isNotEmpty() || db.holdings.isNotEmpty() || db.creditCards.isNotEmpty()) {
            return db
        }
        val legacyPolicyIds = setOf("438739536", "2856101499307900", "C321850816", "403779399", "403779398")
        val hasLegacy = db.insurance.any { it.policyNumber.trim() in legacyPolicyIds } ||
            db.goals.any { it.name.equals("Health And Life Insurance", true) && kotlin.math.abs(it.targetAmount - 60000.0) < 0.01 }
        if (!hasLegacy) return db
        val cleaned = db.copy(goals = emptyList(), insurance = emptyList())
        val prevReset = DesktopSecurity.readWorkspaceResetAtMs(clean)
        DesktopSecurity.writeWorkspaceResetAtMs(clean, maxOf(System.currentTimeMillis(), prevReset + 1L))
        DesktopRoomStorage.saveSnapshot(clean, cleaned)
        return cleaned
    }

    fun saveCache(db: DesktopDatabase) {
        val activeEmail = DesktopSecurity.readGoogleSession()?.email
        DesktopRoomStorage.saveSnapshot(activeEmail, db)
    }

    internal fun serializeQueue(items: List<DesktopPendingMutation>): String = FinanceCoreJson.encode(items)

    internal fun parseQueue(raw: String?): MutableList<DesktopPendingMutation> {
        if (raw.isNullOrBlank()) return mutableListOf()
        return FinanceCoreJson.decodeOrNull<List<DesktopPendingMutation>>(raw)?.toMutableList() ?: mutableListOf()
    }

    private val pendingQueueLock = Any()

    internal fun loadPendingState(): PendingSyncState = synchronized(pendingQueueLock) {
        val activeEmail = DesktopSecurity.readGoogleSession()?.email
        val raw = DesktopRoomStorage.loadPendingJson(activeEmail)
        if (raw.isNullOrBlank()) return@synchronized PendingSyncState()
        return@synchronized try {
            val el = FinanceCoreJson.parseElementOrNull(raw)
            when (el) {
                is JsonObject -> FinanceCoreJson.decodeOrNull<PendingSyncState>(raw) ?: PendingSyncState()
                is JsonArray -> {
                    // Migrate legacy raw mutation array cleanly into rawActions
                    val migrated = PendingSyncState()
                    el.forEach { item ->
                        val payload = FinanceCoreJson.str(item as? JsonObject, "payloadJson")
                        if (payload.isNotBlank()) migrated.rawActions.add(payload)
                    }
                    migrated
                }
                else -> PendingSyncState()
            }
        } catch (_: Exception) {
            PendingSyncState()
        }
    }

    internal fun savePendingState(state: PendingSyncState) = synchronized(pendingQueueLock) {
        val activeEmail = DesktopSecurity.readGoogleSession()?.email
        DesktopRoomStorage.savePendingJson(activeEmail, FinanceCoreJson.encode(state))
    }

    fun pendingMutationCount(): Int = loadPendingState().totalPendingCount()

    fun getQueuedItems() = SyncProtocol.describePendingState(loadPendingState())

    fun discardQueuedItem(category: String, index: Int): Boolean = synchronized(pendingQueueLock) {
        val state = loadPendingState()
        val removedId = SyncProtocol.removeQueuedItemWithId(state, category, index) ?: return@synchronized false
        savePendingState(state)
        DesktopSecurity.appendFlushedSyncIds(listOf(removedId))
        true
    }

    fun clearAllQueued() = synchronized(pendingQueueLock) {
        val prevIds = SyncProtocol.collectFlushTokens(loadPendingState())
        savePendingState(PendingSyncState())
        if (prevIds.isNotEmpty()) {
            DesktopSecurity.appendFlushedSyncIds(prevIds)
        }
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
            put("mutationId", SyncProtocol.newSyncId())
        }

        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            state.dirtyTransactions.add(FinanceCoreJson.encodeMap(fullMap))
            savePendingState(state)
        }

        val dateStr = txInput["date"]?.toString() ?: FinanceCoreMath.todayIstString()
        val parsed = FinanceCoreMath.parseFlexibleDate(dateStr) ?: FinanceCoreMath.currentIstDate()
        val (cycY, cycM) = FinanceCoreMath.cycleForDate(parsed, FinanceCoreMath.sanitizeCycleStartDay(currentDb.cycleStartDay))
        val creditVal = (txInput["credit"] as? Number)?.toDouble() ?: 0.0
        val dwsVal = (txInput["debitWithoutSign"] as? Number)?.toDouble() ?: 0.0
        val debitVal = (txInput["debit"] as? Number)?.toDouble() ?: -dwsVal
        val netVal = (txInput["net"] as? Number)?.toDouble() ?: (creditVal - dwsVal)

        val accVal = txInput["account"]?.toString() ?: ""
        val loanVal = txInput["loans"]?.toString() ?: ""
        val optimisticRem = computeOptimisticRemainder(currentDb, accVal, loanVal, netVal)

        val localTx = DesktopTransaction(
            id = currentDb.transactions
                .map { it.id }
                .filter { it < 0L }
                .minOrNull()
                ?.minus(1L)
                ?: -System.currentTimeMillis(),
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
            put("op", if (existing.id > 1L) "edit" else "add")
            put("mutationId", SyncProtocol.newSyncId())
        }

        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            // Replace previous staged entry with the same syncId so we send only the latest edit
            state.dirtyTransactions.removeAll { raw ->
                FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == syncId
            }
            state.dirtyTransactions.add(FinanceCoreJson.encodeMap(fullMap))
            savePendingState(state)
        }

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
        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            val hasValidSyncId = SyncProtocol.isValidSyncId(existing.syncId)
            val isRemoteSheetRow = existing.id > 1L
            val canceledIds = if (hasValidSyncId) {
                state.dirtyTransactions
                    .filter { raw -> FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == existing.syncId }
                    .flatMap { listOf(SyncProtocol.txFlushToken(it), SyncProtocol.transactionItemId(it)) }
                    .distinct()
            } else {
                emptyList()
            }
            if (hasValidSyncId) {
                state.dirtyTransactions.removeAll { raw ->
                    FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == existing.syncId
                }
            }

            if (isRemoteSheetRow) {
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
                        ccOffsetTarget = existing.ccOffsetTarget,
                        mutationId = SyncProtocol.newSyncId()
                    )
                )
            } else if (canceledIds.isNotEmpty()) {
                DesktopSecurity.appendFlushedSyncIds(canceledIds)
            }
            savePendingState(state)
        }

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
        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            state.rawActions.add(FinanceCoreJson.encodeMap(enrichedPayload))
            savePendingState(state)
        }

        val updated = optimisticTransform(currentDb)
        saveCache(updated)
        return updated
    }

    fun stageAddMfTransaction(currentDb: DesktopDatabase, rawTx: Map<String, Any?>): DesktopDatabase {
        val enrichedPayload = enrichPayloadWithSyncId(mapOf("action" to "addMutualFundTransaction", "transaction" to rawTx))
        val txMap = enrichedPayload["transaction"] as? Map<*, *> ?: rawTx
        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            state.rawActions.add(FinanceCoreJson.encodeMap(enrichedPayload))
            savePendingState(state)
        }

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
        val cleanSyncId = mfTx.syncId.trim()
        synchronized(pendingQueueLock) {
            val state = loadPendingState()
            var cancelledLocalAdd = false
            if (SyncProtocol.isValidSyncId(cleanSyncId)) {
                val it = state.rawActions.iterator()
                while (it.hasNext()) {
                    val raw = it.next()
                    val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
                    if (FinanceCoreJson.str(obj, "action").equals("addMutualFundTransaction", ignoreCase = true)) {
                        val txObj = FinanceCoreJson.obj(obj, "transaction")
                        val stagedSyncId = FinanceCoreJson.str(txObj, "syncId").trim().ifBlank {
                            FinanceCoreJson.str(obj, "syncId").trim()
                        }
                        if (stagedSyncId == cleanSyncId) {
                            it.remove()
                            cancelledLocalAdd = true
                            break
                        }
                    }
                }
            }
            if (!cancelledLocalAdd) {
                val payload = linkedMapOf<String, Any?>(
                    "action" to "deleteMutualFundTransaction",
                    "id" to mfTx.id,
                    "mutationId" to SyncProtocol.newSyncId(),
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
                state.rawActions.add(FinanceCoreJson.encodeMap(payload))
            }
            savePendingState(state)
        }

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
        val targetPlatform = mfTx.platform.trim()
        val sameScheme = db.holdings.withIndex().filter {
            it.value.schemeName.trim().equals(targetName, ignoreCase = true)
        }
        val bucketMatches: (DesktopHolding) -> Boolean = { holding ->
            targetSavings.isBlank() || holding.savingsType.isBlank() ||
                holding.savingsType.trim().equals(targetSavings, ignoreCase = true)
        }
        val platformMatches: (DesktopHolding) -> Boolean = { holding ->
            targetPlatform.isBlank() || holding.source.isBlank() ||
                holding.source.trim().equals(targetPlatform, ignoreCase = true)
        }
        val matchIdx = sameScheme.firstOrNull { bucketMatches(it.value) && platformMatches(it.value) }?.index
            ?: sameScheme.firstOrNull { bucketMatches(it.value) }?.index
            ?: sameScheme.firstOrNull()?.index
            ?: -1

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
                            schemeCode = mfTx.schemeCode.ifBlank { h.schemeCode },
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
                schemeCode = mfTx.schemeCode,
                category = mfTx.fundCategory.ifBlank { "Equity" },
                subCategory = mfTx.fundCategory.ifBlank { "Mutual Fund" },
                savingsType = mfTx.subCategory.ifBlank { "Mutual Fund" },
                units = delta.units,
                avgBuyingNav = delta.avgBuyingNav,
                investedValue = delta.investedValue,
                nav = mfTx.nav,
                navDate = mfTx.formattedDate(),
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
        if (copy["mutationId"]?.toString().isNullOrBlank()) {
            copy["mutationId"] = SyncProtocol.newSyncId()
        }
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

    fun refreshHoldingsNav(db: DesktopDatabase): Pair<DesktopDatabase, Int> {
        if (!DesktopSecurity.isSheetSyncAllowed()) return db to 0
        if (db.holdings.isEmpty()) return db to 0
        val httpGet: (String) -> String? = { url ->
            val req = Request.Builder()
                .url(url)
                .apply { com.samiy.financemanager.core.HttpDefaults.NO_CACHE_HEADERS.forEach { (k, v) -> header(k, v) } }
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body.string() else null
            }
        }
        val amfiQuotes = AmfiNavEngine.fetchLiveQuotes(httpGet)
        val nameIndex = AmfiNavEngine.buildNameIndex(amfiQuotes)
        val codeBySchemeName = db.mutualFundTransactions
            .filter { it.schemeCode.isNotBlank() }
            .associate { it.schemeName.trim().lowercase() to it.schemeCode.trim() }

        var updatedCount = 0
        val nextHoldings = db.holdings.map { h ->
            val knownCode = h.schemeCode.trim().ifBlank {
                codeBySchemeName[h.schemeName.trim().lowercase()].orEmpty()
            }
            val quote = AmfiNavEngine.findQuote(amfiQuotes, nameIndex, knownCode, h.schemeName)
                ?: AmfiNavEngine.fetchMfApiFallbackQuote(knownCode, h.schemeName, httpGet)
            if (quote == null || quote.nav <= 0.0) {
                if (knownCode.isNotBlank() && h.schemeCode.isBlank()) h.copy(schemeCode = knownCode) else h
            } else {
                val valUpd = AmfiNavEngine.recomputeValuation(
                    units = h.units,
                    oldNav = h.nav,
                    newNav = quote.nav,
                    newNavDate = quote.date.ifBlank { h.navDate },
                    investedValue = h.investedValue,
                    existingPreviousValue = h.previousValue,
                    resolvedSchemeCode = quote.schemeCode.ifBlank { knownCode }
                )
                updatedCount += 1
                h.copy(
                    schemeCode = valUpd.resolvedSchemeCode,
                    nav = valUpd.newNav,
                    navDate = valUpd.newNavDate,
                    previousValue = valUpd.previousValue,
                    currentValue = valUpd.currentValue,
                    returns = valUpd.returns,
                    absReturn = valUpd.absReturn,
                    oneDayChange = valUpd.oneDayChange,
                    oneDayChangePercent = valUpd.oneDayChangePercent
                )
            }
        }
        if (updatedCount == 0) return db to 0
        val nextDb = db.copy(holdings = nextHoldings)
        saveCache(nextDb)
        return nextDb to updatedCount
    }

    // -------------------- PUSH & PULL SYNC --------------------

    private fun executePostRaw(payloadJson: String): String {
        val bodyToSend = if (apiSecret.isNotBlank()) {
            val obj = FinanceCoreJson.parseObjectOrNull(payloadJson)
            if (obj != null && !obj.containsKey("apiSecret")) {
                buildJsonObject {
                    obj.forEach { (k, v) -> put(k, v) }
                    put("apiSecret", apiSecret)
                }.toString()
            } else {
                payloadJson
            }
        } else {
            payloadJson
        }
        val req = Request.Builder()
            .url(gasUrl)
            .apply {
                com.samiy.financemanager.core.HttpDefaults.NO_CACHE_HEADERS.forEach { (k, v) -> header(k, v) }
                if (apiSecret.isNotBlank()) header(com.samiy.financemanager.core.HttpDefaults.HEADER_API_SECRET, apiSecret)
            }
            .post(bodyToSend.toRequestBody(com.samiy.financemanager.core.HttpDefaults.JSON_CONTENT_TYPE.toMediaType()))
            .build()
        postClient.newCall(req).execute().use { resp ->
            val body = resp.body.string()
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}: ${resp.message}")
            if (body.isNotBlank()) {
                val root = FinanceCoreJson.parseObjectOrNull(body)
                if (FinanceCoreJson.str(root, "status").equals("error", true)) {
                    throw IllegalStateException(FinanceCoreJson.str(root, "message", "Request failed").ifBlank { "Request failed" })
                }
            }
            return body
        }
    }

    fun syncAll(force: Boolean = false): DesktopDatabase {
        if (!DesktopSecurity.isSheetSyncAllowed()) {
            throw IllegalStateException("Google Sheet sync is enabled only for the sheet owner (${com.samiy.financemanager.core.AppDefaults.DEFAULT_OWNER_EMAIL}) — use Google Drive or LAN Sync")
        }
        val state = synchronized(pendingQueueLock) { loadPendingState() }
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
                val flushedTokens = SyncProtocol.collectFlushTokens(state)
                val respBody = executePostRaw(batchPayload)
                val remainingAfterFlush = synchronized(pendingQueueLock) {
                    val next = SyncProtocol.removeSentItems(loadPendingState(), state)
                    savePendingState(next)
                    next
                }
                DesktopSecurity.appendFlushedSyncIds(flushedTokens)
                DesktopSecurity.writeLastSheetSyncAtMs(System.currentTimeMillis())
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
                val latestPending = synchronized(pendingQueueLock) { loadPendingState() }.let { cur ->
                    if (cur.isEmpty()) remainingAfterFlush else cur
                }
                if (!latestPending.isEmpty()) {
                    fresh = applyPendingDeltaToDatabase(fresh, latestPending)
                }
                saveCache(fresh)
                fresh
            } catch (ex: IllegalStateException) {
                // Graceful fallback if remote Apps Script hasn't been re-deployed with batchPushAndPull yet
                if (ex.message?.contains("Unsupported POST action", ignoreCase = true) == true) {
                    val flushedTokens = SyncProtocol.collectFlushTokens(state)
                    replayLegacyIndividually(state)
                    synchronized(pendingQueueLock) {
                        savePendingState(SyncProtocol.removeSentItems(loadPendingState(), state))
                    }
                    DesktopSecurity.appendFlushedSyncIds(flushedTokens)
                    DesktopSecurity.writeLastSheetSyncAtMs(System.currentTimeMillis())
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
            executePostRaw(FinanceCoreJson.encodeMap(map))
        }
        for (rawTx in state.dirtyTransactions) {
            val txObj = FinanceCoreJson.parseObjectOrNull(rawTx) ?: continue
            val txId = FinanceCoreJson.longVal(txObj, "id", 0L)
            val action = if (FinanceCoreJson.str(txObj, "op") == "edit" && txId > 1L) {
                "editTransaction"
            } else {
                "addTransaction"
            }
            val wrap = buildJsonObject {
                put("action", action)
                if (action == "editTransaction") put("id", txId)
                put("transaction", txObj)
            }
            executePostRaw(wrap.toString())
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
            .apply { com.samiy.financemanager.core.HttpDefaults.NO_CACHE_HEADERS.forEach { (k, v) -> header(k, v) } }
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body.string().ifEmpty { throw IllegalStateException("Empty response") }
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
            val latestPending = synchronized(pendingQueueLock) { loadPendingState() }
            if (!latestPending.isEmpty()) {
                fresh = applyPendingDeltaToDatabase(fresh, latestPending)
            }
            saveCache(fresh)
            DesktopSecurity.writeLastSheetSyncAtMs(System.currentTimeMillis())
            return fresh
        }
    }

    fun sortByDateASC(): DesktopDatabase {
        if (!DesktopSecurity.isSheetSyncAllowed()) {
            val cached = loadCache()
            val sorted = cached.copy(
                transactions = cached.transactions.sortedByDescending { it.epochDay() }
            )
            saveCache(sorted)
            return sorted
        }
        return postAndSyncImmediate(mapOf("action" to "sortByDateASC"))
    }

    private fun postAndSyncImmediate(payload: Map<String, Any?>): DesktopDatabase {
        executePostRaw(FinanceCoreJson.encodeMap(payload))
        return syncAll(force = true)
    }

    // -------------------- LAN PEER-TO-PEER SYNC (NO SHEET WRITE) --------------------

    fun buildPeerBundle(db: DesktopDatabase): PeerSyncBundle {
        val hostName = runCatching { InetAddress.getLocalHost().hostName }.getOrDefault("PC")
        val email = DesktopSecurity.readGoogleSession()?.email.orEmpty().trim()
        return PeerSyncBundle(
            deviceId = DesktopSecurity.getOrCreateDeviceId(),
            deviceName = "Windows ($hostName)",
            googleAccountEmail = email,
            pinCredential = DesktopSecurity.readPinCredential(email),
            lastSheetSyncAtMs = DesktopSecurity.readLastSheetSyncAtMs(),
            dbRevision = DesktopSecurity.readDbRevision().orEmpty(),
            workspaceResetAtMs = DesktopSecurity.readWorkspaceResetAtMs(email),
            lastCompactedAtMs = DesktopSecurity.readLastCompactedAtMs(email),
            flushedSyncIds = DesktopSecurity.readFlushedSyncIds(),
            pendingState = loadPendingState(),
            databaseJson = FinanceCoreJson.encode(db)
        )
    }

    private val driveSyncMutex = java.util.concurrent.locks.ReentrantLock()

    fun syncWithGoogleDrive(
        currentDb: DesktopDatabase,
        accessToken: String,
        expectedEmail: String,
        forceUpload: Boolean = true,
        overwriteRemote: Boolean = false
    ): Pair<DesktopDatabase, DriveSyncOutcome> {
        driveSyncMutex.lock()
        try {
            var workingDb = currentDb
            val (knownModTime, knownDigest) = DesktopSecurity.readLastDriveSyncMeta(expectedEmail)
            val outcome = GoogleDriveSyncClient.syncWithGoogleDrive(
                accessToken = accessToken,
                expectedLocalEmail = expectedEmail,
                buildLocalBundle = { buildPeerBundle(workingDb) },
                applyRemoteAndRebuildLocal = { remote ->
                    if (remote != null) {
                        val (merged, _) = applyPeerBundle(workingDb, remote)
                        workingDb = merged
                    }
                    buildPeerBundle(workingDb)
                },
                forceUpload = forceUpload,
                overwriteRemote = overwriteRemote,
                lastKnownRemoteModifiedTime = knownModTime,
                lastKnownBundleDigest = knownDigest,
                onPrepareUploadBundle = { bundle ->
                    if (DesktopSecurity.isSheetSyncAllowed(expectedEmail)) {
                        bundle
                    } else {
                        val (retained, compactedIds, didCompact) = synchronized(pendingQueueLock) {
                            val live = loadPendingState()
                            val res = SyncProtocol.compactSyncedPendingState(live)
                            if (res.didCompact) {
                                savePendingState(res.retainedPendingState)
                                DesktopSecurity.appendFlushedSyncIds(res.compactedIds)
                            }
                            Triple(res.retainedPendingState, res.compactedIds, res.didCompact)
                        }
                        if (!didCompact) {
                            bundle
                        } else {
                            val prevCompacted = DesktopSecurity.readLastCompactedAtMs(expectedEmail)
                            val nextCompacted = maxOf(System.currentTimeMillis(), prevCompacted + 1L)
                            DesktopSecurity.writeLastCompactedAtMs(nextCompacted, expectedEmail)
                            bundle.copy(
                                pendingState = retained,
                                flushedSyncIds = DesktopSecurity.readFlushedSyncIds(expectedEmail),
                                lastCompactedAtMs = nextCompacted
                            )
                        }
                    }
                }
            )
            if (outcome.remoteModifiedTime.isNotBlank() && outcome.resultingBundleDigest.isNotBlank()) {
                DesktopSecurity.writeLastDriveSyncMeta(outcome.remoteModifiedTime, outcome.resultingBundleDigest, expectedEmail)
            }
            return workingDb to outcome
        } finally {
            driveSyncMutex.unlock()
        }
    }

    @Synchronized
    fun applyPeerBundle(
        currentDb: DesktopDatabase,
        remote: PeerSyncBundle
    ): Pair<DesktopDatabase, PeerSyncMergeResult> {
        val merge = synchronized(pendingQueueLock) {
            val localBundle = buildPeerBundle(currentDb)
            val m = PeerSyncProtocol.mergeBundles(localBundle, remote)
            savePendingState(m.mergedPendingState)
            DesktopSecurity.writeFlushedSyncIds(m.mergedFlushedIds)
            m
        }
        val activeEmail = DesktopSecurity.readGoogleSession()?.email.orEmpty().trim()
        if (activeEmail.isNotEmpty()) {
            merge.resolvedPin?.let { DesktopSecurity.writePinCredential(activeEmail, it) }
        }
        if (merge.resolvedLastSheetSyncAtMs > 0L) {
            DesktopSecurity.writeLastSheetSyncAtMs(merge.resolvedLastSheetSyncAtMs)
        }
        if (merge.resolvedDbRevision.isNotBlank()) {
            DesktopSecurity.writeDbRevision(merge.resolvedDbRevision)
        }
        if (activeEmail.isNotEmpty() && merge.resolvedWorkspaceResetAtMs > 0L) {
            DesktopSecurity.writeWorkspaceResetAtMs(activeEmail, merge.resolvedWorkspaceResetAtMs)
        }
        if (activeEmail.isNotEmpty() && merge.resolvedLastCompactedAtMs > 0L) {
            DesktopSecurity.writeLastCompactedAtMs(merge.resolvedLastCompactedAtMs, activeEmail)
        }

        val nextDb = if (merge.shouldAdoptPeerBaseDb) {
            val peerBase = FinanceCoreJson.decodeOrNull<DesktopDatabase>(remote.databaseJson) ?: DesktopDatabase()
            applyPendingDeltaToDatabase(peerBase, merge.localOnlyPendingState)
        } else {
            applyPendingDeltaToDatabase(currentDb, merge.incomingNewPendingState)
        }
        val cleanedDb = sanitizeContaminatedPreV68IfNeeded(nextDb, activeEmail)
        saveCache(cleanedDb)
        return cleanedDb to merge
    }

    internal fun applyPendingDeltaToDatabase(baseDb: DesktopDatabase, delta: PendingSyncState): DesktopDatabase {
        if (delta.isEmpty()) return baseDb
        var db = baseDb

        // 1. Tombstones
        for (tomb in delta.tombstones) {
            if (tomb.entityType.equals("goal", true)) {
                db = db.copy(goals = db.goals.filterNot { it.name.equals(tomb.name, true) })
            } else {
                val target = db.transactions.firstOrNull {
                    (SyncProtocol.isValidSyncId(tomb.syncId) && it.syncId == tomb.syncId) ||
                        (tomb.id != 0L && it.id == tomb.id)
                }
                if (target != null) {
                    db = applyBalanceDelta(db, target, sign = -1).copy(
                        transactions = db.transactions.filterNot { it === target }
                    )
                }
            }
        }

        // 2. Dirty transactions (add or edit)
        val cycleDay = FinanceCoreMath.sanitizeCycleStartDay(db.cycleStartDay)
        for (raw in delta.dirtyTransactions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val syncId = FinanceCoreJson.str(obj, "syncId").trim()
            val txId = FinanceCoreJson.longVal(obj, "id", 0L)
            val dateStr = FinanceCoreJson.str(obj, "date", FinanceCoreMath.todayIstString())
            val parsed = FinanceCoreMath.parseFlexibleDate(dateStr) ?: FinanceCoreMath.currentIstDate()
            val (cycY, cycM) = FinanceCoreMath.cycleForDate(parsed, cycleDay)
            val creditVal = FinanceCoreJson.num(obj, "credit")
            val dwsVal = FinanceCoreJson.num(obj, "debitWithoutSign")
            val debitVal = if (obj.containsKey("debit")) FinanceCoreJson.num(obj, "debit") else -dwsVal
            val netVal = if (obj.containsKey("net")) FinanceCoreJson.num(obj, "net") else (creditVal - dwsVal)
            val accVal = FinanceCoreJson.str(obj, "account")
            val loanVal = FinanceCoreJson.str(obj, "loans")
            val taggedCard = FinanceCoreJson.str(obj, "taggedCreditCard")
            val effUnbilled = (obj["isEffectingUnbilled"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.toBooleanStrictOrNull() ?: true

            val existing = db.transactions.firstOrNull {
                (SyncProtocol.isValidSyncId(syncId) && it.syncId == syncId) || (txId != 0L && it.id == txId)
            }
            if (existing != null) {
                val afterReverse = applyBalanceDelta(db, existing, sign = -1)
                val edited = existing.copy(
                    date = dateStr,
                    credit = creditVal,
                    debit = debitVal,
                    net = netVal,
                    remainder = computeOptimisticRemainder(afterReverse, accVal, loanVal, netVal),
                    subCategory = FinanceCoreJson.str(obj, "subCategory", existing.subCategory),
                    type = FinanceCoreJson.str(obj, "type", existing.type),
                    loans = loanVal,
                    account = accVal,
                    year = cycY,
                    month = cycM,
                    debitWithoutSign = dwsVal,
                    description = FinanceCoreJson.str(obj, "description"),
                    taggedCreditCard = taggedCard,
                    isEffectingUnbilled = effUnbilled,
                    ccOffsetTarget = FinanceCoreJson.str(obj, "ccOffsetTarget"),
                    syncId = syncId.ifBlank { existing.syncId },
                    syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc()),
                    syncState = SyncProtocol.SYNC_STATE_DIRTY
                )
                val afterApply = applyBalanceDelta(afterReverse, edited, sign = +1)
                db = afterApply.copy(
                    transactions = afterApply.transactions.map { if (it === existing) edited else it }
                )
            } else {
                val localTx = DesktopTransaction(
                    id = if (txId != 0L) txId else -System.currentTimeMillis(),
                    date = dateStr,
                    credit = creditVal,
                    debit = debitVal,
                    net = netVal,
                    remainder = computeOptimisticRemainder(db, accVal, loanVal, netVal),
                    subCategory = FinanceCoreJson.str(obj, "subCategory"),
                    type = FinanceCoreJson.str(obj, "type", "Expense"),
                    loans = loanVal,
                    account = accVal,
                    year = cycY,
                    month = cycM,
                    debitWithoutSign = dwsVal,
                    description = FinanceCoreJson.str(obj, "description"),
                    taggedCreditCard = taggedCard,
                    isEffectingUnbilled = effUnbilled,
                    ccOffsetTarget = FinanceCoreJson.str(obj, "ccOffsetTarget"),
                    syncId = syncId,
                    syncUpdatedAt = FinanceCoreJson.str(obj, "syncUpdatedAt", SyncProtocol.nowIsoUtc()),
                    syncState = SyncProtocol.SYNC_STATE_DIRTY
                )
                db = applyBalanceDelta(db, localTx, sign = +1).copy(
                    transactions = listOf(localTx) + db.transactions
                )
            }
        }

        // 3. Raw actions (MF, SIP, Card, Goal, Policy)
        for (raw in delta.rawActions) {
            val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
            val act = FinanceCoreJson.str(obj, "action")
            db = applyRawActionToDatabase(db, act, obj)
        }
        return db
    }

    private fun applyRawActionToDatabase(db: DesktopDatabase, action: String, obj: JsonObject): DesktopDatabase {
        return when (action) {
            "addMutualFundTransaction" -> {
                val parsed = OptimisticActionParser.parseMfTransaction(obj) ?: return db
                if (SyncProtocol.isValidSyncId(parsed.syncId) && db.mutualFundTransactions.any { it.syncId.equals(parsed.syncId, true) }) {
                    return db
                }
                val mfTx = DesktopMfTransaction(
                    schemeName = parsed.schemeName,
                    schemeId = parsed.schemeId,
                    schemeCode = parsed.schemeCode,
                    date = parsed.date,
                    fundCategory = parsed.fundCategory,
                    platform = parsed.platform,
                    subCategory = parsed.subCategory,
                    folioNumber = parsed.folioNumber,
                    amount = parsed.amount,
                    actualInvested = parsed.actualInvested,
                    units = parsed.units,
                    nav = parsed.nav,
                    currentNav = parsed.nav,
                    syncId = parsed.syncId,
                    syncUpdatedAt = parsed.syncUpdatedAt
                )
                applyMfTxHoldingDelta(db, mfTx, reverse = false).copy(
                    mutualFundTransactions = listOf(mfTx) + db.mutualFundTransactions
                )
            }
            "deleteMutualFundTransaction" -> {
                val txObj = FinanceCoreJson.obj(obj, "transaction")
                val sid = FinanceCoreJson.str(txObj, "syncId").ifBlank { FinanceCoreJson.str(obj, "syncId") }.trim()
                val match = db.mutualFundTransactions.firstOrNull {
                    (SyncProtocol.isValidSyncId(sid) && it.syncId.equals(sid, true))
                } ?: return db
                applyMfTxHoldingDelta(db, match, reverse = true).copy(
                    mutualFundTransactions = db.mutualFundTransactions.filterNot { it === match }
                )
            }
            "addSip", "updateSip" -> {
                val s = FinanceCoreJson.obj(obj, "sip") ?: obj
                val name = FinanceCoreJson.str(s, "fundName")
                if (name.isBlank()) return db
                val sip = DesktopSip(
                    fundName = name,
                    role = FinanceCoreJson.str(s, "role", "Core"),
                    currentSip = FinanceCoreJson.num(s, "currentSip"),
                    currentMonth = FinanceCoreJson.str(s, "currentMonth"),
                    currentStatus = FinanceCoreJson.str(s, "currentStatus", "Not Paid"),
                    nextSip = FinanceCoreJson.num(s, "nextSip"),
                    nextMonth = FinanceCoreJson.str(s, "nextMonth"),
                    nextStatus = FinanceCoreJson.str(s, "nextStatus", "Not Paid"),
                    bankAccount = FinanceCoreJson.str(s, "bankAccount"),
                    platform = FinanceCoreJson.str(s, "platform", "Groww")
                )
                val exists = db.sips.any { it.fundName.equals(name, true) }
                db.copy(sips = if (exists) db.sips.map { if (it.fundName.equals(name, true)) sip else it } else db.sips + sip)
            }
            "updateSipStatus" -> {
                val name = FinanceCoreJson.str(obj, "fundName")
                val targetMonth = FinanceCoreJson.str(obj, "targetMonth")
                val status = FinanceCoreJson.str(obj, "status")
                val cur = FinanceCoreJson.str(obj, "currentStatus")
                val nxt = FinanceCoreJson.str(obj, "nextStatus")
                db.copy(sips = db.sips.map {
                    if (it.fundName.equals(name, true)) {
                        if (status.isNotBlank()) {
                            if ("next".equals(targetMonth, true)) it.copy(nextStatus = status)
                            else it.copy(currentStatus = status)
                        } else {
                            it.copy(
                                currentStatus = cur.ifBlank { it.currentStatus },
                                nextStatus = nxt.ifBlank { it.nextStatus }
                            )
                        }
                    } else it
                })
            }
            "deleteSip" -> {
                val name = FinanceCoreJson.str(obj, "fundName")
                db.copy(sips = db.sips.filterNot { it.fundName.equals(name, true) })
            }
            "addCreditCard", "updateCreditCard" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName")
                if (name.isBlank()) return db
                val billed = FinanceCoreJson.num(c, "billedAmount")
                val unbilled = FinanceCoreJson.num(c, "unbilledAmount")
                val due = FinanceCoreJson.str(c, "dueDate")
                val st = FinanceCoreJson.str(c, "status", if (billed <= 0) "Paid" else "Unpaid")
                val exists = db.creditCards.any { it.cardName.equals(name, true) }
                if (exists) {
                    db.copy(creditCards = db.creditCards.map {
                        if (it.cardName.equals(name, true)) it.copy(billedAmount = billed, dueDate = due.ifBlank { it.dueDate }, status = st)
                        else it
                    })
                } else {
                    db.copy(creditCards = db.creditCards + DesktopCreditCard(0, name, billed, unbilled, due, "", st))
                }
            }
            "markCreditCardBillGenerated" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName")
                db.copy(creditCards = db.creditCards.map {
                    if (it.cardName.equals(name, true)) {
                        val nextBilled = it.billedAmount + it.unbilledAmount
                        it.copy(billedAmount = nextBilled, unbilledAmount = 0.0, status = if (nextBilled <= 0.01) "Paid" else "Unpaid")
                    } else it
                })
            }
            "markCreditCardPaid" -> {
                val c = FinanceCoreJson.obj(obj, "card") ?: obj
                val name = FinanceCoreJson.str(c, "cardName")
                val nextDue = FinanceCoreJson.str(c, "nextDueDate").ifBlank { FinanceCoreJson.str(obj, "nextDueDate") }
                db.copy(creditCards = db.creditCards.map {
                    if (it.cardName.equals(name, true)) {
                        it.copy(billedAmount = 0.0, dueDate = nextDue.ifBlank { it.dueDate }, status = "Paid")
                    } else it
                })
            }
            "addGoal", "updateGoal" -> {
                val parsed = OptimisticActionParser.parseGoal(obj) ?: return db
                val oldName = FinanceCoreJson.str(obj, "oldName").ifBlank { parsed.name }
                val goal = DesktopGoal(
                    name = parsed.name,
                    targetAmount = parsed.targetAmount,
                    currentAmount = parsed.currentAmount,
                    contributionJson = parsed.contributionJson
                )
                val exists = db.goals.any { it.name.equals(oldName, true) || it.name.equals(parsed.name, true) }
                db.copy(goals = if (exists) db.goals.map { if (it.name.equals(oldName, true) || it.name.equals(parsed.name, true)) goal else it } else db.goals + goal)
            }
            "deleteGoal" -> {
                val name = FinanceCoreJson.str(obj, "name")
                db.copy(goals = db.goals.filterNot { it.name.equals(name, true) })
            }
            "addPolicy", "updatePolicy" -> {
                val parsed = OptimisticActionParser.parsePolicy(obj) ?: return db
                val pol = DesktopInsurance(
                    policyNumber = parsed.policyNumber,
                    birthDate = parsed.birthDate,
                    premiumAmount = parsed.premiumAmount,
                    lastPaid = parsed.lastPaid,
                    dueDate = parsed.dueDate,
                    lastDate = parsed.lastDate,
                    installmentsRemaining = parsed.installmentsRemaining,
                    subCategory = parsed.subCategory,
                    category = parsed.category,
                    sumAssured = parsed.sumAssured,
                    notes = parsed.notes
                )
                val exists = db.insurance.any { it.policyNumber.equals(parsed.policyNumber, true) }
                db.copy(insurance = if (exists) db.insurance.map { if (it.policyNumber.equals(parsed.policyNumber, true)) pol else it } else db.insurance + pol)
            }
            "addCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return db
                val existing = db.categories.firstOrNull { it.name.trim().equals(parsed.categoryName, true) }
                if (existing != null) {
                    if (existing.subCategories.any { it.trim().equals(parsed.subCategory, true) }) db
                    else db.copy(categories = db.categories.map {
                        if (it === existing) it.copy(subCategories = it.subCategories + parsed.subCategory) else it
                    })
                } else {
                    db.copy(categories = db.categories + DesktopCategory(name = parsed.categoryName, subCategories = listOf(parsed.subCategory)))
                }
            }
            "deleteCategory" -> {
                val parsed = OptimisticActionParser.parseCategory(obj) ?: return db
                db.copy(categories = db.categories.mapNotNull { g ->
                    if (!g.name.trim().equals(parsed.categoryName, true)) g
                    else {
                        val rem = g.subCategories.filterNot { it.trim().equals(parsed.subCategory, true) }
                        if (rem.isEmpty()) null else g.copy(subCategories = rem)
                    }
                })
            }
            "addAccount", "updateAccount" -> {
                val parsed = OptimisticActionParser.parseAccount(obj) ?: return db
                val exists = db.accounts.any { it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true) }
                db.copy(accounts = if (exists) {
                    db.accounts.map {
                        if (it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)) {
                            it.copy(name = parsed.name, currentBalance = parsed.balance)
                        } else it
                    }
                } else {
                    db.accounts + DesktopAccount(name = parsed.name, currentBalance = parsed.balance)
                })
            }
            "deleteAccount" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.copy(accounts = db.accounts.filterNot { it.name.trim().equals(name, true) })
            }
            "addLoan", "updateLoan" -> {
                val parsed = OptimisticActionParser.parseLoan(obj) ?: return db
                val exists = db.loans.any { it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true) }
                db.copy(loans = if (exists) {
                    db.loans.map {
                        if (it.name.trim().equals(parsed.oldName, true) || it.name.trim().equals(parsed.name, true)) {
                            it.copy(name = parsed.name, outstanding = parsed.balance, interestRate = parsed.interestRate, isDebt = parsed.isDebt)
                        } else it
                    }
                } else {
                    db.loans + DesktopLoan(name = parsed.name, outstanding = parsed.balance, interestRate = parsed.interestRate, isDebt = parsed.isDebt)
                })
            }
            "deleteLoan" -> {
                val name = FinanceCoreJson.str(obj, "name").trim()
                db.copy(loans = db.loans.filterNot { it.name.trim().equals(name, true) })
            }
            "upsertBudget", "setCycleBudget" -> {
                val parsed = OptimisticActionParser.parseBudget(obj) ?: return db
                val nextCycleDay = OptimisticActionParser.parseCycleStartDay(obj) ?: db.cycleStartDay
                val exists = db.budget.any { it.year == parsed.year && it.monthNumber == parsed.monthNumber }
                db.copy(
                    cycleStartDay = nextCycleDay,
                    budget = if (exists) {
                        db.budget.map { b ->
                            if (b.year == parsed.year && b.monthNumber == parsed.monthNumber) {
                                b.copy(month = parsed.monthName.ifBlank { b.month }, budget = parsed.budget)
                            } else b
                        }
                    } else {
                        db.budget + DesktopBudget(year = parsed.year, month = parsed.monthName, monthNumber = parsed.monthNumber, budget = parsed.budget)
                    }
                )
            }
            else -> db
        }
    }
}
