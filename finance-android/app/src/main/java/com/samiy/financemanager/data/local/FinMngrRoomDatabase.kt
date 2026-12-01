package com.samiy.financemanager.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class, PendingMutationEntity::class],
    version = 2,
    exportSchema = false
)
abstract class FinMngrRoomDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun pendingMutationDao(): PendingMutationDao

    companion object {
        @Volatile
        private var INSTANCE: FinMngrRoomDatabase? = null

        @JvmStatic
        fun getInstance(context: Context): FinMngrRoomDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FinMngrRoomDatabase::class.java,
                    "finmngr_room.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
