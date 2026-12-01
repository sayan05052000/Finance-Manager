package com.samiy.financemanager.data.local

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.samiy.financemanager.core.PendingSyncState
import com.samiy.financemanager.core.SyncProtocol
import com.samiy.financemanager.core.SyncTombstone
import com.samiy.financemanager.data.model.Transaction
import java.io.IOException

/**
 * Bridges FinanceRepository (Java) with Room SQLite storage (Kotlin),
 * local transaction mirroring, and the Local-First Batch Push/Pull staging queue.
 */
object OfflineSyncBridge {
    private const val TAG = "OfflineSyncBridge"
    private val gson = Gson()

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
        val raw = EncryptedCacheHelper.readPendingSyncJson(context)
        if (raw.isNullOrBlank()) return PendingSyncState()
        return try {
            gson.fromJson(raw, PendingSyncState::class.java) ?: PendingSyncState()
        } catch (_: Exception) {
            PendingSyncState()
        }
    }

    @Synchronized
    private fun savePendingState(context: Context, state: PendingSyncState) {
        EncryptedCacheHelper.writePendingSyncJson(context, gson.toJson(state))
    }

    @JvmStatic
    fun stageAddTransaction(context: Context, txObjJson: String, syncId: String) {
        val state = loadPendingState(context)
        state.dirtyTransactions.add(txObjJson)
        savePendingState(context, state)
        Log.d(TAG, "Staged local addTransaction syncId=$syncId (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    fun stageEditTransaction(context: Context, txObjJson: String, syncId: String) {
        val state = loadPendingState(context)
        if (SyncProtocol.isValidSyncId(syncId)) {
            state.dirtyTransactions.removeAll { raw ->
                try {
                    JsonParser.parseString(raw).asJsonObject.get("syncId")?.asString == syncId
                } catch (_: Exception) {
                    false
                }
            }
        }
        state.dirtyTransactions.add(txObjJson)
        savePendingState(context, state)
        Log.d(TAG, "Staged local editTransaction syncId=$syncId (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    fun stageDeleteTransaction(context: Context, tx: Transaction) {
        val state = loadPendingState(context)
        val hasValidSyncId = SyncProtocol.isValidSyncId(tx.syncId)
        val canceledLocalAdd = hasValidSyncId && state.dirtyTransactions.removeAll { raw ->
            try {
                val obj = JsonParser.parseString(raw).asJsonObject
                obj.get("syncId")?.asString == tx.syncId &&
                    "add".equals(obj.get("op")?.asString, ignoreCase = true)
            } catch (_: Exception) {
                false
            }
        }
        if (!canceledLocalAdd || tx.id > 0L) {
            if (hasValidSyncId) {
                state.dirtyTransactions.removeAll { raw ->
                    try {
                        JsonParser.parseString(raw).asJsonObject.get("syncId")?.asString == tx.syncId
                    } catch (_: Exception) {
                        false
                    }
                }
            }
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
                    isEffectingUnbilled = tx.isOffsetUnbilled(),
                    ccOffsetTarget = tx.ccOffsetTarget ?: ""
                )
            )
        }
        savePendingState(context, state)
        Log.d(TAG, "Staged deleteTransaction syncId=${tx.syncId} id=${tx.id} (pending=${state.totalPendingCount()})")
    }

    @JvmStatic
    @Synchronized
    fun stageRawAction(context: Context, actionJson: String) {
        val state = loadPendingState(context)
        state.rawActions.add(actionJson)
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
                try {
                    val obj = JsonParser.parseString(raw).asJsonObject
                    if ("addMutualFundTransaction".equals(obj.get("action")?.asString, ignoreCase = true)) {
                        val txObj = obj.getAsJsonObject("transaction")
                        val stagedSyncId = txObj?.get("syncId")?.asString?.trim()
                            ?: obj.get("syncId")?.asString?.trim()
                        if (cleanSyncId == stagedSyncId) {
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
            state.rawActions.add(fallbackActionJson)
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
            FinMngrRoomDatabase.getInstance(context).pendingMutationDao().countSync()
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
        val removed = SyncProtocol.removeQueuedItem(state, category, index)
        if (removed) {
            savePendingState(context, state)
            Log.d(TAG, "Discarded queued item category=$category index=$index (pending=${state.totalPendingCount()})")
        }
        return removed
    }

    @JvmStatic
    @Synchronized
    fun clearAllQueued(context: Context) {
        savePendingState(context, PendingSyncState())
        try {
            val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
            for (item in dao.getAllSync()) {
                dao.deleteById(item.localId)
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
        sinceYear: Int = 0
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
        val resp = executor.execute(batchPayload)
        if (resp.contains("Unsupported POST action", ignoreCase = true)) {
            // Backwards-compatible fallback when older androidscript.gs is deployed
            for (t in state.tombstones) {
                val delObj = JsonObject().apply {
                    addProperty("action", if (t.entityType == "goal") "deleteGoal" else "deleteTransaction")
                    addProperty("id", t.id)
                    if (t.name.isNotBlank()) addProperty("name", t.name)
                }
                executor.execute(gson.toJson(delObj))
            }
            for (rawTx in state.dirtyTransactions) {
                val txObj = JsonParser.parseString(rawTx).asJsonObject
                val isEdit = "edit".equals(txObj.get("op")?.asString, ignoreCase = true) &&
                    (txObj.get("id")?.asLong ?: 0L) > 1L
                val wrap = JsonObject().apply {
                    addProperty("action", if (isEdit) "editTransaction" else "addTransaction")
                    if (isEdit) addProperty("id", txObj.get("id").asLong)
                    add("transaction", txObj)
                }
                executor.execute(gson.toJson(wrap))
            }
            for (rawAct in state.rawActions) {
                executor.execute(rawAct)
            }
            savePendingState(context, PendingSyncState())
            return null
        }
        savePendingState(context, PendingSyncState())
        return resp
    }

    @JvmStatic
    fun mirrorTransactionsToRoom(context: Context, transactions: List<Transaction>?) {
        if (transactions == null) return
        try {
            val dao = FinMngrRoomDatabase.getInstance(context).transactionDao()
            val entities = transactions.map { TransactionEntity.fromModel(it) }
            dao.replaceAll(entities)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to mirror transactions to Room: ${e.message}")
        }
    }

    @JvmStatic
    fun loadTransactionsFromRoom(context: Context): List<Transaction> {
        return try {
            FinMngrRoomDatabase.getInstance(context).transactionDao()
                .getAllSync()
                .map { it.toModel() }
        } catch (e: Exception) {
            Log.w(TAG, "Failed reading fallback transactions from Room: ${e.message}")
            emptyList()
        }
    }

    @JvmStatic
    fun queueOfflineMutation(context: Context, action: String, payloadJson: String) {
        try {
            val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
            dao.insert(PendingMutationEntity(action = action, payloadJson = payloadJson))
            Log.d(TAG, "Queued offline mutation for action=$action")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to queue offline mutation: ${e.message}")
        }
    }

    @JvmStatic
    fun flushPendingMutations(context: Context, executor: PostExecutor): Int {
        var flushed = 0
        try {
            val dao = FinMngrRoomDatabase.getInstance(context).pendingMutationDao()
            val pending = dao.getAllSync()
            for (item in pending) {
                try {
                    executor.execute(item.payloadJson)
                    dao.deleteById(item.localId)
                    flushed++
                } catch (io: IOException) {
                    Log.w(TAG, "Still offline while flushing mutation ${item.localId}: ${io.message}")
                    break
                } catch (e: Exception) {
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
