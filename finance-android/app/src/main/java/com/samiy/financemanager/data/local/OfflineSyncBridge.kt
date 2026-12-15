package com.samiy.financemanager.data.local

import android.content.Context
import android.util.Log
import com.samiy.financemanager.core.FinanceCoreJson
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.core.SyncTombstone
import com.samiy.financemanager.data.model.Transaction
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.io.IOException
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/**
 * Bridges FinanceRepository with Room SQLite storage (`FinMngrRoomDatabase`),
 * local transaction mirroring, and the Local-First Batch Push/Pull staging queue.
 */
object OfflineSyncBridge {
    private const val TAG = "OfflineSyncBridge"
    private val isOnRoomThread = ThreadLocal.withInitial { false }
    private val roomExecutor = Executors.newSingleThreadExecutor { r ->
        Thread({
            isOnRoomThread.set(true)
            try {
                r.run()
            } finally {
                isOnRoomThread.set(false)
            }
        }, "FinMngr-Room-IO").apply { isDaemon = true }
    }

    private fun <T> runOnRoomThread(block: () -> T): T {
        return if (isOnRoomThread.get() == true) {
            block()
        } else {
            roomExecutor.submit(Callable(block)).get()
        }
    }

    internal fun readBatchStateJsonRaw(context: Context): String? =
        runOnRoomThread {
            FinMngrRoomDatabase.getInstance(context).batchSyncStateDao().getStateJsonSync()
        }

    fun interface PostExecutor {
        @Throws(Exception::class)
        fun execute(payloadJson: String)
    }

    fun interface PostResponseExecutor {
        @Throws(Exception::class)
        fun execute(payloadJson: String): String
    }

    @Synchronized
    private fun loadPendingState(context: Context): PendingSyncState {
        return try {
            runOnRoomThread {
                val dao = FinMngrRoomDatabase.getInstance(context).batchSyncStateDao()
                val roomJson = dao.getStateJsonSync()
                if (!roomJson.isNullOrBlank()) {
                    return@runOnRoomThread FinanceCoreJson.decodeOrNull<PendingSyncState>(roomJson) ?: PendingSyncState()
                }
                // One-time automatic migration from legacy SharedPreferences JSON -> Room
                val legacyRaw = EncryptedCacheHelper.readPendingSyncJson(context)
                if (!legacyRaw.isNullOrBlank()) {
                    val migrated = FinanceCoreJson.decodeOrNull<PendingSyncState>(legacyRaw) ?: PendingSyncState()
                    if (!migrated.isEmpty()) {
                        dao.upsertSync(
                            BatchSyncStateEntity(
                                id = BatchSyncStateEntity.SINGLETON_ID,
                                stateJson = FinanceCoreJson.encode(migrated),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                    EncryptedCacheHelper.writePendingSyncJson(context, "")
                    return@runOnRoomThread migrated
                }
                PendingSyncState()
            }
        } catch (e: Exception) {
            Log.w(TAG, "Room batch queue read fell back to cache", e)
            val raw = EncryptedCacheHelper.readPendingSyncJson(context)
            FinanceCoreJson.decodeOrNull<PendingSyncState>(raw) ?: PendingSyncState()
        }
    }

    @Synchronized
    private fun savePendingState(context: Context, state: PendingSyncState) {
        try {
            runOnRoomThread {
                val dao = FinMngrRoomDatabase.getInstance(context).batchSyncStateDao()
                if (state.isEmpty()) {
                    dao.clearSync()
                    EncryptedCacheHelper.writePendingSyncJson(context, "")
                } else {
                    dao.upsertSync(
                        BatchSyncStateEntity(
                            id = BatchSyncStateEntity.SINGLETON_ID,
                            stateJson = FinanceCoreJson.encode(state),
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Room batch queue save fell back to cache", e)
            val json = if (state.isEmpty()) "" else FinanceCoreJson.encode(state)
            EncryptedCacheHelper.writePendingSyncJson(context, json)
        }
    }

    @JvmStatic
    @Synchronized
    fun stageAddTransaction(context: Context, txObjJson: String, syncId: String) {
        val state = loadPendingState(context)
        state.dirtyTransactions.add(SyncProtocol.ensureMutationId(txObjJson))
        savePendingState(context, state)
        Log.d(TAG, "Staged local addTransaction syncId=$syncId (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    @Synchronized
    fun stageEditTransaction(context: Context, txObjJson: String, syncId: String) {
        val state = loadPendingState(context)
        if (SyncProtocol.isValidSyncId(syncId)) {
            state.dirtyTransactions.removeAll { raw ->
                FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == syncId
            }
        }
        state.dirtyTransactions.add(SyncProtocol.ensureMutationId(txObjJson))
        savePendingState(context, state)
        Log.d(TAG, "Staged local editTransaction syncId=$syncId (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    @Synchronized
    fun stageDeleteTransaction(context: Context, tx: Transaction) {
        val state = loadPendingState(context)
        val hasValidSyncId = SyncProtocol.isValidSyncId(tx.syncId)
        val isRemoteSheetRow = tx.id > 1L
        val canceledIds = if (hasValidSyncId) {
            state.dirtyTransactions
                .filter { raw ->
                    FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == tx.syncId
                }
                .flatMap { listOf(SyncProtocol.txFlushToken(it), SyncProtocol.transactionItemId(it)) }
                .distinct()
        } else {
            emptyList()
        }
        if (hasValidSyncId) {
            state.dirtyTransactions.removeAll { raw ->
                FinanceCoreJson.str(FinanceCoreJson.parseObjectOrNull(raw), "syncId") == tx.syncId
            }
        }
        if (isRemoteSheetRow) {
            state.tombstones.add(
                SyncTombstone(
                    entityType = "transaction",
                    syncId = tx.syncId ?: "",
                    id = tx.id,
                    date = tx.date ?: "",
                    subCategory = tx.subCategory ?: "",
                    taggedCreditCard = tx.taggedCreditCard ?: "",
                    credit = tx.credit,
                    debitWithoutSign = tx.debitWithoutSign,
                    debit = tx.debit,
                    net = tx.net,
                    isEffectingUnbilled = tx.isOffsetUnbilled,
                    ccOffsetTarget = tx.ccOffsetTarget ?: "",
                    mutationId = SyncProtocol.newSyncId()
                )
            )
        } else if (canceledIds.isNotEmpty()) {
            // Unsynced local row was deleted before reaching Sheet: suppress its pending add/edit across peers
            EncryptedCacheHelper.appendFlushedSyncIds(context, canceledIds)
        }
        savePendingState(context, state)
        Log.d(TAG, "Staged deleteTransaction syncId=${tx.syncId} id=${tx.id} remote=$isRemoteSheetRow (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    @Synchronized
    fun stageRawAction(context: Context, actionJson: String) {
        val state = loadPendingState(context)
        state.rawActions.add(SyncProtocol.ensureMutationId(actionJson))
        savePendingState(context, state)
        Log.d(TAG, "Staged rawAction (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    @Synchronized
    fun stageDeleteMfTransaction(context: Context, syncId: String?, fallbackActionJson: String) {
        val state = loadPendingState(context)
        val cleanSyncId = syncId?.trim().orEmpty()
        var cancelledLocalAdd = false
        if (SyncProtocol.isValidSyncId(cleanSyncId)) {
            val it = state.rawActions.iterator()
            while (it.hasNext()) {
                val raw = it.next()
                val obj = FinanceCoreJson.parseObjectOrNull(raw) ?: continue
                if ("addMutualFundTransaction".equals(FinanceCoreJson.str(obj, "action"), ignoreCase = true)) {
                    val txObj = FinanceCoreJson.obj(obj, "transaction")
                    val stagedSyncId = FinanceCoreJson.str(txObj, "syncId").trim()
                        .ifBlank { FinanceCoreJson.str(obj, "syncId").trim() }
                    if (cleanSyncId == stagedSyncId) {
                        it.remove()
                        cancelledLocalAdd = true
                        break
                    }
                }
            }
        }
        if (!cancelledLocalAdd) {
            state.rawActions.add(SyncProtocol.ensureMutationId(fallbackActionJson))
        }
        savePendingState(context, state)
        Log.d(
            TAG,
            "Staged deleteMutualFundTransaction cancelledLocalAdd=$cancelledLocalAdd syncId=$cleanSyncId (pending=${state.totalPendingCount()})"
        )
    }

    @JvmStatic
    fun hasBatchPending(context: Context): Boolean = !loadPendingState(context).isEmpty()

    @JvmStatic
    fun getPendingCount(context: Context): Int {
        val roomCount = try {
            runOnRoomThread {
                FinMngrRoomDatabase.getInstance(context).pendingMutationDao().countSync()
            }
        } catch (_: Exception) {
            0
        }
        return roomCount + loadPendingState(context).totalPendingCount()
    }

    @JvmStatic
    fun getQueuedItems(context: Context): List<com.samiy.financemanager.core.QueuedMutationItem> {
        return SyncProtocol.describePendingState(loadPendingState(context))
    }

    @JvmStatic
    @Synchronized
    fun discardQueuedItem(context: Context, category: String, index: Int): Boolean {
        val state = loadPendingState(context)
        val removedId = SyncProtocol.removeQueuedItemWithId(state, category, index) ?: return false
        savePendingState(context, state)
        EncryptedCacheHelper.appendFlushedSyncIds(context, listOf(removedId))
        Log.d(TAG, "Discarded queued item category=$category index=$index id=$removedId (pending=${state.totalPendingCount()})")
        return true
    }

    @JvmStatic
    @Synchronized
    fun getPendingStateSnapshot(context: Context): PendingSyncState = loadPendingState(context)

    @JvmStatic
    @Synchronized
    fun replacePendingState(context: Context, state: PendingSyncState) {
        savePendingState(context, state)
    }

    @JvmStatic
    @Synchronized
    fun clearAllQueued(context: Context) {
        val prevIds = SyncProtocol.collectFlushTokens(loadPendingState(context))
        savePendingState(context, PendingSyncState())
        if (prevIds.isNotEmpty()) {
            EncryptedCacheHelper.appendFlushedSyncIds(context, prevIds)
        }
        try {
            runOnRoomThread {
                val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
                for (item in dao.getAllSync()) {
                    dao.deleteById(item.localId)
                }
            }
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @JvmOverloads
    @Throws(Exception::class)
    fun flushBatchSync(
        context: Context,
        ifRevision: String?,
        force: Boolean,
        executor: PostResponseExecutor,
        sinceYear: Int = 0,
        isCurrentAccount: () -> Boolean = { true }
    ): String? {
        val state = loadPendingState(context)
        if (state.isEmpty()) return null

        val batchPayload = SyncProtocol.buildBatchPushAndPullPayload(
            dirtyTxJsonList = state.dirtyTransactions,
            tombstones = state.tombstones,
            rawActionsJsonList = state.rawActions,
            ifRevision = ifRevision,
            force = force,
            sinceYear = sinceYear
        )
        if (!isCurrentAccount()) return null
        val resp = executor.execute(batchPayload)
        if (resp.contains("Unsupported POST action", ignoreCase = true)) {
            // Backwards-compatible fallback when older androidscript.gs is deployed
            for (t in state.tombstones) {
                if (!isCurrentAccount()) return null
                val delObj = buildJsonObject {
                    put("action", if (t.entityType == "goal") "deleteGoal" else "deleteTransaction")
                    put("id", t.id)
                    if (t.name.isNotBlank()) put("name", t.name)
                }
                executor.execute(delObj.toString())
            }
            for (rawTx in state.dirtyTransactions) {
                if (!isCurrentAccount()) return null
                val txObj = FinanceCoreJson.parseObjectOrNull(rawTx) ?: continue
                val txId = FinanceCoreJson.longVal(txObj, "id", 0L)
                val isEdit = "edit".equals(FinanceCoreJson.str(txObj, "op"), ignoreCase = true) && txId > 1L
                val wrap = buildJsonObject {
                    put("action", if (isEdit) "editTransaction" else "addTransaction")
                    if (isEdit) put("id", txId)
                    put("transaction", txObj)
                }
                executor.execute(wrap.toString())
            }
            for (rawAct in state.rawActions) {
                if (!isCurrentAccount()) return null
                executor.execute(rawAct)
            }
            if (!commitFlushedState(context, state, isCurrentAccount)) return null
            return null
        }
        if (!commitFlushedState(context, state, isCurrentAccount)) return null
        return resp
    }

    private fun commitFlushedState(
        context: Context,
        state: PendingSyncState,
        isCurrentAccount: () -> Boolean
    ): Boolean = synchronized(this) {
        if (!isCurrentAccount()) return@synchronized false
        val currentState = loadPendingState(context)
        val remaining = SyncProtocol.removeSentItems(currentState, state)
        savePendingState(context, remaining)
        EncryptedCacheHelper.appendFlushedSyncIds(context, SyncProtocol.collectFlushTokens(state))
        true
    }

    @JvmStatic
    @Synchronized
    fun clearAllAccountData(context: Context) {
        clearAllQueued(context)
        try {
            runOnRoomThread {
                FinMngrRoomDatabase.getInstance(context).transactionDao().replaceAll(emptyList())
            }
        } catch (_: Exception) {
        }
    }

    @JvmStatic
    @JvmOverloads
    @Synchronized
    fun mirrorTransactionsToRoom(
        context: Context,
        transactions: List<Transaction>?,
        isCurrentAccount: () -> Boolean = { true }
    ) {
        if (transactions == null) return
        try {
            if (!isCurrentAccount()) return
            runOnRoomThread {
                if (!isCurrentAccount()) return@runOnRoomThread
                val dao = FinMngrRoomDatabase.getInstance(context).transactionDao()
                val entities = transactions.map { TransactionEntity.fromModel(it) }
                dao.replaceAll(entities)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to mirror transactions to Room: ${e.message}")
        }
    }

    @JvmStatic
    fun loadTransactionsFromRoom(context: Context): List<Transaction> {
        return try {
            runOnRoomThread {
                FinMngrRoomDatabase.getInstance(context).transactionDao()
                    .getAllSync()
                    .map { it.toModel() }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading fallback transactions from Room: ${e.message}")
            emptyList()
        }
    }

    @JvmStatic
    @Synchronized
    fun queueOfflineMutation(
        context: Context,
        action: String,
        payloadJson: String,
        isCurrentAccount: () -> Boolean = { true }
    ) {
        try {
            if (!isCurrentAccount()) return
            runOnRoomThread {
                if (!isCurrentAccount()) return@runOnRoomThread
                val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
                dao.insert(PendingMutationEntity(action = action, payloadJson = payloadJson))
                Log.d(TAG, "Queued offline mutation for action=$action")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to queue offline mutation: ${e.message}")
        }
    }

    @JvmStatic
    fun flushPendingMutations(
        context: Context,
        executor: PostExecutor,
        isCurrentAccount: () -> Boolean = { true }
    ): Int {
        var flushed = 0
        try {
            val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
            val pending = dao.getAllSync()
            for (item in pending) {
                if (!isCurrentAccount()) return flushed
                try {
                    executor.execute(item.payloadJson)
                    val removed = synchronized(this) {
                        if (!isCurrentAccount()) false
                        else {
                            val stillPending = dao.getAllSync().firstOrNull { it.localId == item.localId }
                            if (stillPending?.payloadJson != item.payloadJson) false
                            else {
                                dao.deleteById(item.localId)
                                true
                            }
                        }
                    }
                    if (!removed) return flushed
                    flushed++
                } catch (io: IOException) {
                    Log.w(TAG, "Still offline while flushing mutation ${item.localId}: ${io.message}")
                    break
                } catch (e: Exception) {
                    if (!isCurrentAccount()) return flushed
                    Log.w(TAG, "Dropping failed mutation ${item.localId}: ${e.message}")
                    dao.deleteById(item.localId)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error flushing pending mutations: ${e.message}")
        }
        return flushed
    }
}
