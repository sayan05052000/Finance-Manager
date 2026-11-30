package com.samiy.financemanager.data.local

import android.content.Context
import android.util.Log
import com.samiy.financemanager.data.model.Transaction
import java.io.IOException

/**
 * Bridges FinanceRepository (Java) with Room SQLite storage (Kotlin)
 * for local transaction mirroring and offline mutation queuing.
 */
object OfflineSyncBridge {
    private const val TAG = "OfflineSyncBridge"

    fun interface PostExecutor {
        @Throws(Exception::class)
        fun execute(payloadJson: String)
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
                    // Non-network server error: drop malformed/rejected item so queue doesn't block
                    Log.w(TAG, "Dropping failed mutation ${item.localId}: ${e.message}")
                    dao.deleteById(item.localId)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error flushing pending mutations: ${e.message}")
        }
        return flushed
    }

    @JvmStatic
    fun getPendingCount(context: Context): Int {
        return try {
            FinMngrRoomDatabase.getInstance(context).pendingMutationDao().countSync()
        } catch (e: Exception) {
            0
        }
    }
}
