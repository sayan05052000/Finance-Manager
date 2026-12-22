package com.samiy.financemanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, PendingMutationEntity::class, BatchSyncStateEntity::class],
    version = 3,
    exportSchema = true
)
abstract class FinMngrRoomDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun pendingMutationDao(): PendingMutationDao
    abstract fun batchSyncStateDao(): BatchSyncStateDao

    companion object {
        @Volatile
        private var INSTANCE: FinMngrRoomDatabase? = null

        @Volatile
        private var instanceAppContext: Context? = null

        @JvmStatic
        fun getInstance(context: Context): FinMngrRoomDatabase {
            val appCtx = context.applicationContext
            val existing = INSTANCE
            if (existing != null && instanceAppContext === appCtx) {
                return existing
            }
            return synchronized(this) {
                val locked = INSTANCE
                if (locked != null && instanceAppContext === appCtx) {
                    locked
                } else {
                    try { locked?.close() } catch (_: Exception) {}
                    Room.databaseBuilder(
                        appCtx,
                        FinMngrRoomDatabase::class.java,
                        "finmngr_room.db"
                    ).fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2).build().also {
                        INSTANCE = it
                        instanceAppContext = appCtx
                    }
                }
            }
        }
    }
}
